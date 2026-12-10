import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def read(p): return (ROOT / p).read_text(encoding="utf-8")
class ResponsiveTests(unittest.TestCase):
    def test_cutouts(self):
        a = read("android/app/src/main/java/org/openxray/OpenXRayActivity.java")
        self.assertIn("LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER", a)
        self.assertIn("LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES", a)
    def test_mode_gate(self):
        h = read("src/xrGame/ui/MobileResponsive.h")
        self.assertIn("if (!MobileTypography::Enabled()", h)
    def test_minimap(self):
        self.assertIn("MobileResponsive::FitPair(m_clipFrame, m_background);", read("src/xrGame/UIZoneMap.cpp"))
    def test_hud(self):
        self.assertIn("MobileResponsive::Fit(m_ui_hud_states);", read("src/xrGame/ui/UIMainIngameWnd.cpp"))
    def test_overlay(self):
        s = read("android/app/src/main/java/org/openxray/TouchOverlayView.java")
        self.assertIn("if (mNativeMobileExperience) adaptGameplayControls();", s)
        self.assertIn("if (itemDialogGestures()) adaptDialogControls();", s)
    def test_close(self):
        self.assertIn("MobileResponsive::FitClose(m_exit_button);", read("src/xrGame/ui/UIActorMenuInitialize.cpp"))
        self.assertIn("MobileResponsive::FitClose(m_btn_close);", read("src/xrGame/ui/UIPdaWnd.cpp"))
    def test_metadata(self):
        import re
        version = re.search(r"\bversionCode\s+(\d+)", read("android/app/build.gradle"))
        self.assertIsNotNone(version)
        self.assertGreaterEqual(int(version.group(1)), 50)
if __name__ == "__main__": unittest.main()
