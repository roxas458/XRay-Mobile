#pragma once
#include <array>
#include <mutex>
#include <condition_variable>
#include <cstddef>
#include <cstdint>
#include <algorithm>
#include <chrono>

namespace TaskSchedulingPolicy
{
inline std::size_t WorkerCount(std::size_t reported) { return std::max<std::size_t>(1, reported); }
inline unsigned IdleDelayUs(unsigned misses) { return misses < 16 ? 0u : misses < 64 ? 50u : 200u; }

// One lock protects publication, consumption and slot reuse. No allocation on push/pop.
template <typename T, std::size_t Capacity>
class BoundedQueue
{
    static_assert(Capacity > 0);
    mutable std::mutex mutex;
    std::array<T*, Capacity> slots{};
    std::size_t head{}, tail{}, count{};
public:
    bool push(T* value) {
        if (!value) return false;
        std::lock_guard<std::mutex> guard(mutex);
        if (count == Capacity) return false;
        slots[tail] = value;
        tail = (tail + 1) % Capacity;
        ++count;
        return true;
    }
    T* pop() {
        std::lock_guard<std::mutex> guard(mutex);
        if (!count) return nullptr;
        T* value = slots[head];
        slots[head] = nullptr;
        head = (head + 1) % Capacity;
        --count;
        return value;
    }
    std::size_t size() const {
        std::lock_guard<std::mutex> guard(mutex);
        return count;
    }
    bool empty() const { return size() == 0; }
};

// Generation snapshots are taken before looking for work, so a concurrent push
// cannot be lost between the failed search and sleeping.
class WorkSignal
{
    std::mutex mutex;
    std::condition_variable cv;
    std::uint64_t generation{};
public:
    std::uint64_t snapshot() {
        std::lock_guard<std::mutex> guard(mutex);
        return generation;
    }
    void notify(bool all = false) {
        {
            std::lock_guard<std::mutex> guard(mutex);
            ++generation;
        }
        if (all) cv.notify_all(); else cv.notify_one();
    }
    template<typename Stop>
    void wait(std::uint64_t seen, Stop stop) {
        std::unique_lock<std::mutex> lock(mutex);
        cv.wait(lock, [&]{ return generation != seen || stop(); });
    }
};
}
