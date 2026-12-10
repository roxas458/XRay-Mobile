import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def read(p): return (ROOT / p).read_text(encoding="utf-8")
class DirectTouchTests(unittest.TestCase):
    def test_jni(self):
        cpp = read("src/xrEngine/xr_input.cpp")
        self.assertIn("Java_org_openxray_TouchOverlayView_nativeDirectTouch", cpp)
        self.assertIn("SDL_PushEvent(&event)", cpp)
        self.assertIn("mouseState[0] = previous;", cpp)
    def test_context_isolation(self):
        self.assertIn("ui->MobileTouchContext() == context", read("src/xrGame/Level_input.cpp"))
        self.assertIn("IsActive() && context == 1", read("src/xrGame/MainMenu.cpp"))
    def test_cursor_order(self):
        cpp = read("src/xrGame/UIDialogHolder.cpp")
        self.assertLess(cpp.index("cursor.SetDirectTouchPosition(pos);"), cpp.index("switch (action)"))
        self.assertIn("TopInputReceiver() == target", cpp)
    def test_cancel(self):
        cpp = read("src/xrGame/UIDialogHolder.cpp")
        self.assertIn("owner->DestroyDragItem();", cpp)
        self.assertIn("if (!bounds.in(pos))", cpp)
        self.assertIn("CancelMobileDirectTouch();", cpp)
    def test_java_gate(self):
        s = read("android/app/src/main/java/org/openxray/TouchOverlayView.java")
        self.assertIn("mNativeMobileExperience && mMenuMode && mNativeContext != TouchMath.CONTEXT_GAME", s)
        self.assertIn("DirectTouchPolicy.DRAG_MOVE", s)
        self.assertIn("cancelDirectGesture();", s)
    def test_metadata(self):
        import re
        version = re.search(r"\bversionCode\s+(\d+)", read("android/app/build.gradle"))
        self.assertIsNotNone(version)
        self.assertGreaterEqual(int(version.group(1)), 51)
if __name__ == "__main__": unittest.main()
