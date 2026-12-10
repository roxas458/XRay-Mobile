"""RC7.1 launcher/native wiring checks, not Android rendering tests."""
import unittest
from pathlib import Path
import xml.etree.ElementTree as ET
ROOT = Path(__file__).resolve().parents[1]
def read(path):
    return (ROOT / path).read_text(encoding="utf-8")
LAUNCH = read("android/app/src/main/java/org/openxray/LauncherActivity.java")
LAYOUT = read("android/app/src/main/res/layout/activity_launcher.xml")
START = read("src/xrEngine/x_ray.cpp")
STATS = read("src/xrEngine/Stats.cpp")

class FpsCounterTests(unittest.TestCase):
    def test_layout(self):
        root = ET.fromstring(LAYOUT)
        ids = [node.get("{http://schemas.android.com/apk/res/android}id") for node in root.iter()]
        self.assertEqual(ids.count("@+id/check_show_fps"), 1)
        self.assertIn("findViewById(R.id.check_show_fps)", LAUNCH)
    def test_persistence(self):
        self.assertIn('getBoolean("show_fps", false)', LAUNCH)
        self.assertIn('putBoolean("show_fps", mCheckShowFps.isChecked())', LAUNCH)
    def test_launch_flags(self):
        self.assertIn('mCheckShowFps.isChecked() ? "-mobile_show_fps " : "-mobile_hide_fps "', LAUNCH)
    def test_override_after_config(self):
        self.assertLess(START.index("    execUserScript();"), START.index('Console->Execute("rs_fps on")'))
        self.assertIn('Console->Execute("rs_fps off")', START)
        self.assertIn('hasFpsFlag("-mobile_show_fps")', START)
        self.assertIn("pos[length] == '\\0'", START)
    def test_measured_fps(self):
        self.assertIn("const float measured = Device.GetStats().fFPS;", STATS)
        self.assertIn("psDeviceFlags.test(rsShowFPS) && fpsFont", STATS)
        self.assertIn("CGameFont::alRight", STATS)
        self.assertIn("float(Device.dwWidth) - inset", STATS)
if __name__ == "__main__":
    unittest.main()
