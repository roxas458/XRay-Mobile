"""RC6 targeted source regression checks. Full gameplay requires Android."""
from pathlib import Path
import unittest
ROOT = Path(__file__).resolve().parents[1]
class GameplayCompatibilityTests(unittest.TestCase):
    def test_binocular_cleanup(self):
        s = (ROOT / "src/xrGame/WeaponBinoculars.cpp").read_text(encoding="utf-8")
        self.assertIn("xr_delete(m_binoc_vision);\n\n    inherited::OnZoomOut();", s)
        self.assertIn("return inherited::net_Spawn(DC);", s)
        self.assertIn("if (!H_Parent() || !IsZoomed())", s)
        self.assertNotIn("VERIFY(m_binoc_vision);", s)
    def test_binocular_interface(self):
        s = (ROOT / "src/xrGame/WeaponBinoculars.cpp").read_text(encoding="utf-8")
        self.assertIn("m_pInventory && m_pInventory->ActiveItem() == this", s)
        self.assertIn("(m_binoc_vision || inherited::render_item_ui_query())", s)
        self.assertIn("if (m_pInventory && inherited::render_item_ui_query())", s)
    def test_binocular_config(self):
        s = (ROOT / "src/xrGame/WeaponBinoculars.cpp").read_text(encoding="utf-8")
        self.assertIn("read_if_exists<bool>(section, \"vision_present\", false)", s)
        self.assertIn("m_zoom_params.m_fScopeZoomFactor < float(g_fov)", s)
    def test_binocular_zoom_direction(self):
        s = (ROOT / "src/xrGame/WeaponBinoculars.cpp").read_text(encoding="utf-8")
        self.assertIn("float f = GetZoomFactor() - delta;", s)
        self.assertIn("float f = GetZoomFactor() + delta;", s)
    def test_vision_lifetime(self):
        s = (ROOT / "src/xrGame/WeaponBinocularsVision.cpp").read_text(encoding="utf-8")
        self.assertIn("if (!m_object || !m_object->Visual())", s)
        self.assertIn("if (!_object_) continue;", s)
        self.assertIn("xr_delete(*iter);", s)
        self.assertIn("iter = m_active_objects.erase(iter);", s)
        self.assertIn("xr_delete(*I);\n    m_active_objects.erase(I);", s)
        self.assertNotIn("std::sort(m_active_objects.begin(), m_active_objects.end());", s)
    def test_optional_hud_sound(self):
        s = (ROOT / "src/xrGame/HudSound.cpp").read_text(encoding="utf-8")
        self.assertIn("if (HUD_SOUND_ITEM* snd_item = FindSoundItem(alias, false))", s)
        self.assertIn("std::min<size_t>(index, hud_snd.sounds.size() - 1)", s)
    def test_hud_new_buttons(self):
        s = (ROOT / "android/app/src/main/java/org/openxray/TouchLayoutConfig.java").read_text(encoding="utf-8")
        self.assertIn("ld.buttons.put(\"zoom_in\"", s)
        self.assertIn("ld.buttons.put(\"zoom_out\"", s)
        self.assertIn("ld.buttons.put(\"map\"", s)
        self.assertIn("ld.buttons.put(\"contacts\"", s)
        self.assertIn("ld.buttons.put(\"night\"", s)
        self.assertIn("ld.buttons.put(\"menu_scroll_up\"", s)
        self.assertIn("ld.buttons.put(\"menu_scroll_down\"", s)
        self.assertIn("ld.buttons.put(\"menu_accept\"", s)
    def test_hud_dispatch(self):
        s = (ROOT / "android/app/src/main/java/org/openxray/TouchOverlayView.java").read_text(encoding="utf-8")
        self.assertIn("\"zoom_in\", \"ZOOM +\", KeyEvent.KEYCODE_NUMPAD_ADD", s)
        self.assertIn("\"zoom_out\", \"ZOOM -\", KeyEvent.KEYCODE_NUMPAD_SUBTRACT", s)
        self.assertIn("\"map\", \"MAP\", KeyEvent.KEYCODE_M", s)
        self.assertIn("\"contacts\", \"CONTACTS\", KeyEvent.KEYCODE_H", s)
        self.assertIn("\"night\", \"NIGHT\", KeyEvent.KEYCODE_N", s)
        self.assertIn("SDLActivity.onNativeMouse(0, MotionEvent.ACTION_SCROLL", s)
    def test_native_keys(self):
        s = (ROOT / "src/xrEngine/xr_level_controller.cpp").read_text(encoding="utf-8")
        self.assertIn("kWPN_ZOOM_INC,            { SDL_SCANCODE_KP_PLUS", s)
        self.assertIn("kWPN_ZOOM_DEC,            { SDL_SCANCODE_KP_MINUS", s)
        self.assertIn("kNIGHT_VISION,            { SDL_SCANCODE_N", s)
    def test_binding_preservation(self):
        s = (ROOT / "android/app/src/main/java/org/openxray/LauncherActivity.java").read_text(encoding="utf-8")
        self.assertIn("ensureMobileBinding(lines, \"wpn_zoom_inc\", \"kADD\");", s)
        self.assertIn("ensureMobileBinding(lines, \"wpn_zoom_dec\", \"kSUBTRACT\");", s)
        self.assertIn("if (!occupied && (!primary || !secondary))", s)
        self.assertIn("keeping user configuration", s)
    def test_editor_integration(self):
        s = (ROOT / "android/app/src/main/java/org/openxray/ControlLayoutEditorView.java").read_text(encoding="utf-8")
        self.assertIn("if (\"zoom_in\".equals(id)) return \"Optical zoom +\";", s)
        self.assertIn("if (\"zoom_out\".equals(id)) return \"Optical zoom -\";", s)
if __name__ == "__main__":
    unittest.main()
