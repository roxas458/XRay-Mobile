import unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
def read(p):return (ROOT/p).read_text(encoding="utf-8")
class SchedulerTests(unittest.TestCase):
    def test_queue(self):
        s=read("src/xrCore/Threading/TaskManager.cpp")
        self.assertIn("BoundedQueue<Task, TASK_STORAGE_SIZE>",s)
        self.assertIn("R_ASSERT2(inserted",s)
    def test_workers(self):
        s=read("src/xrCore/Threading/TaskManager.cpp")
        self.assertIn("if (count < 2) return nullptr;",s)
        self.assertIn("std::lock_guard guard{ workersLock };",s)
    def test_wakeup(self):
        s=read("src/xrCore/Threading/TaskManager.cpp")
        self.assertIn("newWorkArrived.wait(generation",s)
        self.assertIn("newWorkArrived.notify(true)",s)
    def test_wait(self):
        self.assertIn("TaskSchedulingPolicy::IdleDelayUs(idleMisses)",read("src/xrCore/Threading/TaskManager.cpp"))
    def test_completion(self):
        s=read("src/xrCore/Threading/Task.hpp")
        self.assertIn("m_data.jobs.load(std::memory_order_acquire)",s)
        self.assertIn("Task* parent = it->m_data.parent;",s)
    def test_timeout(self):
        s=read("src/xrCore/Threading/Event.cpp")
        self.assertIn("millisecondsTimeout / 1000",s)
        self.assertIn("ts.tv_nsec >= 1000000000L",s)
    def test_version(self):
        import re
        m=re.search(r"\bversionCode\s+(\d+)",read("android/app/build.gradle"))
        self.assertIsNotNone(m)
        self.assertGreaterEqual(int(m.group(1)),54)
if __name__=="__main__":unittest.main()
