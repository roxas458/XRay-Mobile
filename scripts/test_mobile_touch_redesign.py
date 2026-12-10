"""RC7.3 shared skin and layout source invariants."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1] / "android/app/src/main/java/org/openxray"
def read(name): return (ROOT / (name + ".java")).read_text(encoding="utf-8")
class ModernHudTests(unittest.TestCase):
    def test_shared_skin(self):
        for name in ("TouchOverlayView", "ControlLayoutEditorView"):
            s = read(name)
            self.assertIn("new TouchHudSkin()", s)
            self.assertIn("mSkin.drawButton(", s)
            self.assertIn("mSkin.drawJoystick(", s)
    def test_round_controls(self):
        s = read("TouchHudSkin")
        self.assertIn("c.drawCircle(0, 0, .94f, paint)", s)
        self.assertIn("TouchMath.insideCircle", read("TouchOverlayView"))
        self.assertIn("TouchMath.insideCircle", read("ControlLayoutEditorView"))
    def test_presets_and_saved_layouts(self):
        s = read("TouchLayoutConfig")
        self.assertIn('classicLayout()', s)
        self.assertIn('"minimal".equals(name)', s)
        self.assertIn("return decodeLayout(jsonStr);", s)
    def test_opacity(self):
        self.assertIn("mOverlayAlpha * btn.opacity", read("TouchOverlayView"))
        self.assertIn("mOverlayAlpha * mJoyOpacity", read("TouchOverlayView"))
if __name__ == "__main__": unittest.main()
