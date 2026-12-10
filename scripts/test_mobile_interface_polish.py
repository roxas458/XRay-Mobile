import unittest
from pathlib import Path
import re
ROOT = Path(__file__).resolve().parents[1]
def read(p): return (ROOT / p).read_text(encoding="utf-8")
class InterfacePolishTests(unittest.TestCase):
    def test_cursor_art_only(self):
        cpp = read("src/xrUICore/Cursor/UICursor.cpp")
        hdr = read("src/xrUICore/Cursor/UICursor.h")
        self.assertIn("if (!IsVisible() || m_directTouchVisual)", cpp)
        self.assertIn("bool IsVisible() const { return bVisible; }", hdr)
        self.assertIn("m_directTouchVisual = true;", cpp)
        self.assertIn("RestorePointerVisual();", cpp)
    def test_pointer_fallback(self):
        cpp = read("src/xrGame/UIDialogHolder.cpp")
        self.assertIn("GetUICursor().RestorePointerVisual();", cpp)
    def test_scroll_and_tap(self):
        cpp = read("android/app/src/main/java/org/openxray/TouchOverlayView.java")
        self.assertIn("mDirectListScroll.move(x, y", cpp)
        self.assertIn("mDirectAnchorX, mDirectAnchorY", cpp)
        self.assertIn("!mDirectListScroll.isScrolling() && mMenuGesture.isTap", cpp)
    def test_haptics(self):
        cpp = read("android/app/src/main/java/org/openxray/TouchOverlayView.java")
        self.assertIn("if (!mHaptics || !mNativeMobileExperience) return;", cpp)
        self.assertIn("directHaptic(HapticFeedbackConstants.LONG_PRESS)", cpp)
        self.assertIn("directHaptic(HapticFeedbackConstants.VIRTUAL_KEY)", cpp)
    def test_feedback_and_cleanup(self):
        cpp = read("android/app/src/main/java/org/openxray/TouchOverlayView.java")
        self.assertIn("drawDirectFeedback(canvas);", cpp)
        self.assertIn("mDirectListScroll.reset();\n        clearDirectFeedback();", cpp)
        self.assertIn("if (!queued) sendDirect(DirectTouchPolicy.CANCEL", cpp)
    def test_lost_pointer_recovery(self):
        src = read("android/app/src/main/java/org/openxray/TouchOverlayView.java")
        policy = src.split("private boolean hasLostPointer(MotionEvent event)", 1)[1].split("@Override", 1)[0]
        for pointer in ("mJoyPointerId", "mLookPointerId", "mSecondDialogPointerId", "mModePointerId", "button.pointerId"):
            self.assertIn("event.findPointerIndex(" + pointer + ") < 0", policy)
        move = src.split("case MotionEvent.ACTION_MOVE:", 1)[1]
        self.assertRegex(move, r"if \(hasLostPointer\(event\)\)\s*\{\s*releaseAllInputs\(\);\s*return true;")
    def test_failed_multitouch_dispatch(self):
        src = read("android/app/src/main/java/org/openxray/TouchOverlayView.java")
        self.assertRegex(src, r"if \(!sendDirect\(ticks > 0 \? DirectTouchPolicy.WHEEL_UP : DirectTouchPolicy.WHEEL_DOWN, cx, cy\)\)\s*\{\s*releaseAllInputs\(\);\s*return true;")
    def test_metadata(self):
        version = re.search(r"\bversionCode\s+(\d+)", read("android/app/build.gradle"))
        self.assertIsNotNone(version)
        self.assertGreaterEqual(int(version.group(1)), 52)
if __name__ == "__main__": unittest.main()
