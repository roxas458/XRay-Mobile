/*
    Copyright (c) 2014-2021 OpenXRay

    Licensed under the Apache License, Version 2.0 (the "License");
    you may not use this file except in compliance with the License.
    You may obtain a copy of the License at

        http://www.apache.org/licenses/LICENSE-2.0

    Unless required by applicable law or agreed to in writing, software
    distributed under the License is distributed on an "AS IS" BASIS,
    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
    See the License for the specific language governing permissions and
    limitations under the License.
*/
#include "stdafx.h"

#include "Task.hpp"
#include "TaskManager.hpp"

#include "ScopeLock.hpp"

#include <thread>
#include <chrono>
#include <SDL_events.h>

#include "Math/fast_lc16.hpp"

#include <random>

#if defined(XR_ARCHITECTURE_X86) || defined(XR_ARCHITECTURE_X64) || defined(XR_ARCHITECTURE_E2K)
#include <immintrin.h>
#elif defined(XR_ARCHITECTURE_ARM) || defined(XR_ARCHITECTURE_ARM64)
#include "sse2neon/sse2neon.h"
#elif defined(XR_ARCHITECTURE_RISCV)
#include "sse2rvv/sse2rvv.h"
#elif defined(XR_ARCHITECTURE_PPC64)
#include <xmmintrin.h>
#else
#error Add your platform here
#endif

xr_unique_ptr<TaskManager> TaskScheduler;

static constexpr size_t OTHER_THREADS_COUNT = 1; // Primary and Secondary thread

class TaskStorageSize
{
    template <int E, typename Dummy = void> // XXX: remove Dummy workaround when gcc will finally match the standard
    struct PowerOfTwo
    {
        static constexpr size_t value = 2 * PowerOfTwo<E - 1>::value;
    };

    template <typename Dummy>
    struct PowerOfTwo<0, Dummy>
    {
        static constexpr size_t value = 1;
    };

public:
    template <size_t Power>
    static constexpr size_t Get()
    {
        return PowerOfTwo<Power>::value;
    }
};

static constexpr size_t TASK_STORAGE_SIZE = TaskStorageSize::Get<12>(); // 4096 tasks
static constexpr size_t TASK_STORAGE_MASK = TASK_STORAGE_SIZE - 1;

class TaskAllocator
{
    size_t m_allocated{};
    Task   m_storage[TASK_STORAGE_SIZE];

public:
    Task* allocate() noexcept
    {
        Task* task = &m_storage[m_allocated++ & TASK_STORAGE_MASK];
        VERIFY(task->IsFinished());
        return task;
    }
} static thread_local s_tl_allocator;

// The previous ring published its tail before writing a non-atomic slot.
// Serialize slot ownership and publication; keep fixed storage and FIFO behavior.
class TaskQueue
{
    TaskSchedulingPolicy::BoundedQueue<Task, TASK_STORAGE_SIZE> queue;
public:
    void push(Task* task) noexcept
    {
        const bool inserted = queue.push(task);
        R_ASSERT2(inserted, "Task queue overflow");
    }
    Task* pop() noexcept { return queue.pop(); }
    Task* steal() noexcept { return pop(); }
    bool empty() const noexcept { return queue.empty(); }
};

struct TaskWorkerStats
{
    std::atomic_size_t allocatedTasks{};
    std::atomic_size_t pushedTasks{};
    std::atomic_size_t finishedTasks{};
};

class TaskWorker : public TaskQueue, public TaskWorkerStats
{
public:
    fast_lc16        random{ this };
    size_t           id    { size_t(-1) };
} static thread_local s_tl_worker;

TaskManager::TaskManager()
    : workerLimit(TaskSchedulingPolicy::WorkerCount(std::thread::hardware_concurrency()))
{
    ZoneScoped;
    workers.reserve(workerLimit);
    RegisterThisThreadAsWorker();
}

void TaskManager::SpawnThreads()
{
    ZoneScoped;

    const size_t threads = workerLimit > OTHER_THREADS_COUNT ? workerLimit - OTHER_THREADS_COUNT : 0;
    workerThreads.reserve(threads);

    for (size_t i = 0; i < threads; ++i)
    {
        workerThreads.emplace_back(Threading::RunThread("Task Worker", &TaskManager::TaskWorkerStart, this));
    }
}

TaskManager::~TaskManager()
{
    ZoneScoped;
    shutdownExpected = workerThreads.size() + 1; // includes the main worker
    shouldStop.store(true, std::memory_order_release);

    newWorkArrived.notify(true);

    // Finish all pending tasks
    while (Task* t = s_tl_worker.pop())
    {
        ExecuteTask(*t);
    }

    WaitForShutdownDrain();
    UnregisterThisThreadAsWorker();
    while (GetWorkersCount() != 0)
    {
        newWorkArrived.notify(true);
        Sleep(1);
    }
    for (auto& thread : workerThreads)
    {
        if (thread.joinable())
            thread.join();
    }
}

void TaskManager::RegisterThisThreadAsWorker()
{
    ZoneScoped;
    std::lock_guard guard{ workersLock };

    R_ASSERT2(workers.size() < workerLimit,
        "You must change OTHER_THREADS_COUNT if you want to register more custom threads.");

    size_t id = 0;
    while (std::any_of(workers.begin(), workers.end(), [id](const TaskWorker* w){return w->id == id;}))
        ++id;
    s_tl_worker.id = id;
    workers.emplace_back(&s_tl_worker);
}

void TaskManager::UnregisterThisThreadAsWorker()
{
    ZoneScoped;
    std::lock_guard guard{ workersLock };

    // Registry readers hold workersLock while borrowing a queue pointer.
    // Do not wait for active workers while holding the registry lock.
    s_tl_worker.id = size_t(-1);

    const auto it = std::find(workers.begin(), workers.end(), &s_tl_worker);
    if (it != workers.end())
        workers.erase(it);

}

void TaskManager::SetThreadStatus(bool active) noexcept
{
    if (active)
        activeWorkersCount.fetch_add(1, std::memory_order_relaxed);
    else
        activeWorkersCount.fetch_sub(1, std::memory_order_relaxed);
}

void TaskManager::TaskWorkerStart()
{
    RegisterThisThreadAsWorker();
    SetThreadStatus(true);

    while (!shouldStop.load(std::memory_order_acquire))
    {
        const auto generation = newWorkArrived.snapshot();
        if (!shouldPause.load(std::memory_order_acquire) && ExecuteOneTask())
            continue;

        SetThreadStatus(false);
        newWorkArrived.wait(generation, [this] {
            return shouldStop.load(std::memory_order_acquire);
        });
        SetThreadStatus(true);
    }

    SetThreadStatus(false);

    // Finish all pending tasks
    while (Task* t = s_tl_worker.pop())
    {
        ExecuteTask(*t);
    }

    // A stolen task may still live in this thread's local allocator.
    WaitForShutdownDrain();
    UnregisterThisThreadAsWorker();
}

void TaskManager::WaitForShutdownDrain()
{
    shutdownDrained.fetch_add(1, std::memory_order_acq_rel);
    newWorkArrived.notify(true);
    for (;;) {
        const auto generation = newWorkArrived.snapshot();
        if (shutdownDrained.load(std::memory_order_acquire) >= shutdownExpected) return;
        newWorkArrived.wait(generation, [this] {
            return shutdownDrained.load(std::memory_order_acquire) >= shutdownExpected;
        });
    }
}

Task* TaskManager::TryToSteal() const
{
    std::lock_guard guard{ workersLock };
    if (workers.empty()) return nullptr;
    // Prefer the main queue, then visit each other worker once.
    auto take = [](TaskWorker* other) -> Task* {
        if (other == &s_tl_worker) return nullptr;
        auto* task = other->steal();
        if (task && !other->empty()) newWorkArrived.notify();
        return task;
    };
    if (auto* task = take(workers.front())) return task;
    const size_t count = workers.size();
    if (count < 2) return nullptr;
    std::uniform_int_distribution<size_t> dist{1, count - 1};
    const size_t start = dist(s_tl_worker.random);
    for (size_t offset = 0; offset < count - 1; ++offset)
        if (auto* task = take(workers[1 + (start - 1 + offset) % (count - 1)]))
            return task;
    return nullptr;
}

Task* TaskManager::AllocateTask() noexcept
{
    ++s_tl_worker.allocatedTasks;
    return s_tl_allocator.allocate();
}

void TaskManager::PushTask(Task& task) noexcept
{
    s_tl_worker.push(&task);
    newWorkArrived.notify();
    ++s_tl_worker.pushedTasks;
}

void TaskManager::ExecuteTask(Task& task)
{
    task();
    ++s_tl_worker.finishedTasks;
}

void TaskManager::RunTask(Task& task)
{
    ExecuteTask(task);
}

void TaskManager::Wait(const Task& task, bool updateSystemEvents /*= false*/) const
{
    ZoneScoped;
#if defined(XR_PLATFORM_ANDROID)
    unsigned idleMisses = 0;
#endif
    while (!task.IsFinished())
    {
        const bool executed = ExecuteOneTask();
        if (s_tl_worker.id == 0 && (xrDebug::ProcessingFailure() || updateSystemEvents))
            SDL_PumpEvents(); // Necessary to prevent dead locks
#if defined(XR_PLATFORM_ANDROID)
        if (executed) idleMisses = 0;
        else {
            if (idleMisses < 64) ++idleMisses;
            const auto delay = TaskSchedulingPolicy::IdleDelayUs(idleMisses);
            if (delay) std::this_thread::sleep_for(std::chrono::microseconds(delay));
            else std::this_thread::yield();
        }
#else
        (void)executed;
#endif
    }
}

bool TaskManager::ExecuteOneTask() const
{
    Task* task = s_tl_worker.pop();

    if (!task)
        task = TryToSteal();

    if (task)
    {
        ExecuteTask(*task);
        return true;
    }
    return false;
}

size_t TaskManager::GetWorkersCount() const noexcept
{
    std::lock_guard guard{ workersLock };
    return workers.size();
}

size_t TaskManager::GetCurrentWorkerID() noexcept
{
    return s_tl_worker.id;
}

void TaskManager::GetStats(size_t& allocated, size_t& pushed, size_t& finished)
{
    std::lock_guard guard{ workersLock };
    for (const TaskWorker* worker : workers)
    {
        allocated += worker->allocatedTasks.load(std::memory_order_relaxed);
        pushed += worker->pushedTasks.load(std::memory_order_relaxed);
        finished += worker->finishedTasks.load(std::memory_order_relaxed);
    }
}
