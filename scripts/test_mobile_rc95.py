import unittest
from pathlib import Path
import re
ROOT=Path(__file__).resolve().parents[1]
def read(p):return (ROOT/p).read_text(encoding="utf-8")
class PhysicsTests(unittest.TestCase):
    def test_timing(self):
        s=read("src/xrPhysics/PHWorld.cpp")
        self.assertIn("MobilePhysicsPolicy::Plan(m_frame_time, step, fixed_step, ph_console::ph_max_substeps)",s)
        self.assertIn("MobilePhysicsPolicy::Estimate",s)
        self.assertNotIn("iFloor(frame_time / fixed_step)",s)
    def test_collision(self):
        s=read("src/xrPhysics/PHObject.cpp")
        self.assertIn("!from || !to",s)
        self.assertIn("!MobilePhysicsPolicy::ValidMagnitude",s)
        self.assertIn("AABB.x < 0.f",s)
    def test_contact(self):
        s=read("src/xrPhysics/PHContactBodyEffector.cpp")
        self.assertIn("~ClearBodyData()",s)
        self.assertIn("if (dV_valid(force))",s)
        self.assertIn("mass.mass <= 0.f",s)
    def test_repair(self):
        self.assertIn("norm <= EPS_S * EPS_S",read("src/xrPhysics/PHIsland.cpp"))
    def test_version(self):
        m=re.search(r"\bversionCode\s+(\d+)",read("android/app/build.gradle"))
        self.assertIsNotNone(m)
        self.assertGreaterEqual(int(m.group(1)),58)
if __name__=="__main__":unittest.main()
