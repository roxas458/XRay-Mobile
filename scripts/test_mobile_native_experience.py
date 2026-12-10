import unittest
from pathlib import Path
import xml.etree.ElementTree as ET
ROOT = Path(__file__).resolve().parents[1]
APP = ROOT / "android/app/src/main"
def read(name): return (APP / "java/org/openxray" / (name + ".java")).read_text()
class NativeExperienceTests(unittest.TestCase):
    def test_opt_in_and_persistence(self):
        launcher = read("LauncherActivity")
        self.assertIn('getBoolean("native_mobile_experience", false)', launcher)
        self.assertIn('putBoolean("native_mobile_experience", mCheckNativeMobile.isChecked())', launcher)
        root = ET.parse(APP / "res/layout/activity_launcher.xml")
        ns = "{http://schemas.android.com/apk/res/android}"
        check = [n for n in root.iter() if n.get(ns+"id") == "@+id/check_native_mobile"]
        self.assertEqual(len(check), 1)
        self.assertEqual(check[0].get(ns+"checked"), "false")
    def test_launch_and_editor(self):
        self.assertEqual(read("LauncherActivity").count('putExtra("extra_native_mobile_experience", mCheckNativeMobile.isChecked())'), 2)
        for name in ("OpenXRayActivity", "ControlLayoutEditorActivity"):
            self.assertIn('getBooleanExtra("extra_native_mobile_experience", false)', read(name))
    def test_shared_optional_skin(self):
        self.assertIn("nativeMobileExperience ? MobileUiPolicy.controlCaption(id) : null", read("TouchHudSkin"))
        for name in ("TouchOverlayView", "ControlLayoutEditorView"):
            self.assertIn("mSkin.setNativeMobileExperience(enabled)", read(name))
    def test_legacy_pointer(self):
        self.assertIn("if (!nativeMobile) return sensitivity * 720f / Math.max(1f, height);", read("MobileUiPolicy"))
        self.assertIn("float gain = menu ? 1f : sensitivity;", read("MobileUiPolicy"))
        self.assertIn("MobileUiPolicy.pointerScale(mNativeMobileExperience, mMenuMode", read("TouchOverlayView"))
if __name__ == "__main__": unittest.main()
