import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
APP = ROOT / "android/app/src/main/java/org/openxray"
class DialogGestureTests(unittest.TestCase):
    def test_native_contexts(self):
        cpp = (ROOT / "src/xrGame/UIGameCustom.cpp").read_text()
        self.assertIn("top == ActorMenu && ActorMenu->GetMenuMode() == mmInventory", cpp)
        self.assertIn("PdaMenu && top == PdaMenu", cpp)
    def test_standard_mode(self):
        math = (APP / "TouchMath.java").read_text()
        self.assertIn("!nativeMobile && isItemDialog(ctx) ? CONTEXT_DIALOG : ctx", math)
    def test_gesture_scope(self):
        overlay = (APP / "TouchOverlayView.java").read_text()
        self.assertIn("mNativeMobileExperience && mMenuMode && TouchMath.isItemDialog(mNativeContext)", overlay)
        self.assertIn("postDelayed(mStartDialogHold, 400)", overlay)
        self.assertIn("!wasDialogDrag && mMenuMode", overlay)
    def test_cancellation(self):
        overlay = (APP / "TouchOverlayView.java").read_text()
        self.assertIn("public void releaseAllInputs() {\n        removeCallbacks(mStartDialogHold);\n        cancelDirectGesture();\n        endDialogDrag();", overlay)
        self.assertIn("mSecondDialogPointerId = -1;\n                    mLookPointerId = -1;", overlay)
    def test_wheel_and_buttons(self):
        overlay = (APP / "TouchOverlayView.java").read_text()
        self.assertIn("mDialogWheel.move(value", overlay)
        self.assertIn("if (mSecondDialogPointerId != -1) continue;", overlay)
        self.assertIn("boolean held = btn.isMouseLeft && mDialogDrag;", overlay)
if __name__ == "__main__":
    unittest.main()
