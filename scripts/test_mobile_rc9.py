import unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
def read(p): return (ROOT/p).read_text(encoding="utf-8")
class RC9Tests(unittest.TestCase):
    def test_watchdog(self):
        self.assertIn("pthread_mutex_trylock(&g_trail_mtx)",read("src/xrEngine/device.cpp"))
    def test_metrics(self):
        for t in ("work.percentile(95)","work.percentile(99)","cadence.percentile(95)"):
            self.assertIn(t,read("src/xrEngine/device.cpp"))
    def test_cadence_rate(self):
        src = read("src/xrEngine/device.cpp")
        self.assertIn("measured_fps=%.2f", src)
        self.assertIn("rate.add(now - last)", src)
        self.assertIn("rate.fps()", src)
        self.assertIn("if (!eligible) return;", src)
        self.assertIn("g_pGameLevel && b_is_Active && !Paused() && !dwPrecacheFrame", src)
        self.assertIn("work.reset(); cadence.reset(); rate.reset();", src)
    def test_surface(self):
        self.assertIn("!MobileFrameMetrics::ValidSurface",read("src/xrEngine/device.cpp"))
    def test_focus_generation(self):
        s=read("src/xrEngine/xr_input.cpp")
        self.assertIn("mobileTouchGeneration.fetch_add",s)
        self.assertIn("event.motion.windowID != mobileTouchGeneration.load",s)
    def test_coalesce(self):
        self.assertIn("next.motion.state == MobileDirectTouch::Move",read("src/xrEngine/xr_input.cpp"))
    def test_drag(self):
        self.assertIn("!destinationRect.in(pos)",read("src/xrGame/UIDialogHolder.cpp"))
        self.assertIn("if (!w || m_drag_item) return;",read("src/xrGame/ui/UIDragDropListEx.cpp"))
    def test_version(self):
        import re
        m=re.search(r"\bversionCode\s+(\d+)",read("android/app/build.gradle"))
        self.assertIsNotNone(m)
        self.assertGreaterEqual(int(m.group(1)),53)
if __name__=="__main__": unittest.main()
