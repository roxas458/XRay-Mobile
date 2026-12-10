import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
APP = ROOT / "android/app/src/main/java/org/openxray"
class ContextualInputTests(unittest.TestCase):
    def test_native_context(self):
        s = (ROOT / "src/xrGame/GamePersistent.cpp").read_text()
        self.assertIn('onNativeTouchContextChanged", "(I)V"', s)
        self.assertIn("PublishMobileTouchContext(main_menu ? 1 : (dialog ? game_ui->MobileTouchContext() : 0))", s)
    def test_main_menu_filter(self):
        s = (APP / "TouchOverlayView.java").read_text()
        self.assertIn("mNativeContext != TouchMath.CONTEXT_MAIN_MENU", s)
        self.assertIn("else if (changed) reloadLayout();", s)
    def test_input_selection(self):
        s = (APP / "TouchOverlayView.java").read_text()
        self.assertIn("distance < bestDistance", s)
        self.assertIn("if (closest.pointerId != -1) break;", s)
    def test_ui_thread(self):
        s = (APP / "OpenXRayActivity.java").read_text()
        self.assertIn("onNativeTouchContextChanged(int context)", s)
        self.assertIn("mTouchOverlay.setNativeContext(mNativeTouchContext)", s)
    def test_drag_and_preferences(self):
        s = (APP / "TouchOverlayView.java").read_text()
        self.assertIn("if (mMenuMode && !mMenuGesture.move(x, y)) {", s)
        self.assertIn("mHaptics = layout.haptics;\n        if (mMenuMode)", s)
if __name__ == "__main__": unittest.main()
