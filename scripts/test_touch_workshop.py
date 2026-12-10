"""Static compatibility checks for the customizable touch HUD."""
import unittest
from pathlib import Path
import xml.etree.ElementTree as ET
ROOT = Path(__file__).resolve().parents[1]
APP = ROOT / "android/app/src/main"
def java(name):
    return (APP / "java/org/openxray" / (name + ".java")).read_text(encoding="utf-8")
class TouchWorkshopTests(unittest.TestCase):
    def setUp(self):
        self.config = java("TouchLayoutConfig")
        self.overlay = java("TouchOverlayView")
        self.editor = java("ControlLayoutEditorView")
        self.activity = java("ControlLayoutEditorActivity")
    def test_button_properties_roundtrip(self):
        for key in ("radius", "opacity", "enabled"):
            self.assertIn('bObj.put("' + key + '"', self.config)
            self.assertIn('("' + key + '",', self.config)
    def test_hidden_and_radius_runtime(self):
        self.assertEqual(self.overlay.count("if (pos == null || !pos.enabled) return;"), 2)
        self.assertEqual(self.overlay.count("pos.radius() * mSafeArea.height()"), 2)
    def test_opacity_runtime(self):
        self.assertIn("mOverlayAlpha * btn.opacity, btn.isPressed", self.overlay)
        self.assertIn("mOverlayAlpha * mJoyOpacity", self.overlay)
        self.assertIn("bp.enabled ? bp.opacity : .18f", self.editor)
    def test_joystick_home_and_camera(self):
        self.assertIn("mFloatingJoystick && onMovementSide", self.overlay)
        self.assertIn("mJoyBaseX = mJoyHomeX; mJoyBaseY = mJoyHomeY;", self.overlay)
        self.assertIn("!mMenuMode && mInvertLookY", self.overlay)
    def test_profiles(self):
        self.assertIn('"_profile_" + TouchMath.mode(mode)', self.config)
        self.assertIn("loadProfile(this, mGameMode", self.activity)
        self.assertIn("saveProfile(this, mGameMode", self.activity)
    def test_menu_controls(self):
        for id in ("menu_back", "menu_inv", "menu_pda", "menu_alt", "menu_select"):
            self.assertIn('new ButtonPos("' + id + '"', self.config)
            self.assertIn('addButtonFromConfig(layout, "' + id + '"', self.overlay)
        self.assertIn('id.startsWith("menu_") == mMenuPreview', self.editor)
    def test_editor_controls(self):
        tree = ET.parse(APP / "res/layout/activity_control_editor.xml")
        ids = {x.get("{http://schemas.android.com/apk/res/android}id", "").split("/")[-1] for x in tree.iter()}
        for name in ("btn_editor_buttons", "btn_editor_presets", "btn_editor_preview", "btn_editor_joystick", "btn_editor_save"):
            self.assertIn(name, ids)
            self.assertIn("R.id." + name, self.activity)
    def test_escape_route_and_input_release(self):
        self.assertIn("mModeBounds.contains(x, y)", self.overlay)
        self.assertIn("releaseAllInputs();", self.overlay)
        self.assertIn("case MotionEvent.ACTION_CANCEL:", self.overlay)
    def test_manual_build(self):
        s = (ROOT / ".github/workflows/android-foundation.yml").read_text()
        self.assertEqual(s.split("on:\n", 1)[1].split("\npermissions:", 1)[0].strip(), "workflow_dispatch:")
if __name__ == "__main__":
    unittest.main()
