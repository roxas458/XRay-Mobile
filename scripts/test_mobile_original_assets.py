"""RC6.2 asset source invariants. Does not load actual game resources."""
from pathlib import Path
import unittest
ROOT = Path(__file__).resolve().parents[1]
class OriginalAssetsTests(unittest.TestCase):
    def test_wide_alias(self):
        s = (ROOT / "src/xrGame/player_hud.cpp").read_text(encoding="utf-8")
        self.assertIn("xr_sprintf(wide_name, \"%s_16x9\", name.c_str());", s)
        self.assertIn("if (const auto* motion = find_motion(wide_name))", s)
        self.assertIn("return find_motion(name);", s)
    def test_shared_resolver(self):
        s = (ROOT / "src/xrGame/HudItem.cpp").read_text(encoding="utf-8")
        self.assertIn("data->m_hand_motions.resolve_motion(anim_name, attach_place_idx == 1 && is_16x9)", s)
        self.assertIn("if (temp_motion_def) return true;", s)
        self.assertNotIn("> 100)\n            return true;", s)
    def test_playback_resolver(self):
        s = (ROOT / "src/xrGame/player_hud.cpp").read_text(encoding="utf-8")
        self.assertIn("m_hand_motions.resolve_motion(anm_name_b, m_attach_place_idx == 1 && is_16x9)", s)
        self.assertIn("pi->m_hand_motions.resolve_motion(anim_name, pi->m_attach_place_idx == 1 && UICore::is_widescreen())", s)
    def test_motion_definition(self):
        s = (ROOT / "src/xrGame/player_hud.cpp").read_text(encoding="utf-8")
        self.assertIn("md = nullptr;", s)
        self.assertIn("if (!model || !M.valid()) return 0;", s)
        self.assertIn("if (!md) return 0;", s)
        self.assertNotIn("return 100; // ms TEMPORARY", s)
    def test_alias_validation(self):
        s = (ROOT / "src/xrGame/player_hud.cpp").read_text(encoding="utf-8")
        self.assertIn("m_anims.clear();", s)
        self.assertIn("if (pm.m_animations.empty())", s)
        self.assertIn("if (!(pm.m_anim_speed > 0.f) || !std::isfinite(pm.m_anim_speed))", s)
    def test_timing(self):
        s = (ROOT / "src/xrGame/player_hud.cpp").read_text(encoding="utf-8")
        self.assertIn("CalcMotionSpeed(pm->m_base_name, pm->m_anim_speed)", s)
        self.assertIn("!std::isfinite(playback_speed)", s)
        self.assertIn("!std::isfinite(duration)", s)
    def test_stale_motion(self):
        s = (ROOT / "src/xrGame/HudItem.cpp").read_text(encoding="utf-8")
        self.assertIn("m_current_motion = motion_name;\n    m_current_motion_def = nullptr;", s)
        self.assertIn("if (!anim_name || !*anim_name) return false;", s)
    def test_optional_sound(self):
        s = (ROOT / "src/xrGame/HudSound.cpp").read_text(encoding="utf-8")
        self.assertIn("if (!str || !*str) return;", s)
        self.assertIn("!snd.create(buf_str, st_Effect, type)", s)
        self.assertIn("if (!hud_snd.sounds[selected].snd._handle()) return;", s)
        self.assertIn("if (sound.snd._handle()) sound.snd.stop();", s)
    def test_prefetch(self):
        s = (ROOT / "src/Layers/xrRender/ModelPool.cpp").read_text(encoding="utf-8")
        self.assertIn("item.first.size() + sizeof(\".ogf\") <= sizeof(normalized)", s)
        self.assertIn("Optional model prefetch skipped: %s", s)
        self.assertIn("!FS.exist(resolved, \"$game_meshes$\", file_name)", s)
    def test_ui_atlas(self):
        s = (ROOT / "src/xrUICore/XML/UITextureMaster.cpp").read_text(encoding="utf-8")
        self.assertIn("TEX_INFO info{};", s)
        self.assertIn("Invalid UI texture rectangle", s)
        self.assertIn("Invalid UI atlas rectangle", s)
        self.assertIn("info.rect.width() > 0.f && info.rect.height() > 0.f", s)
if __name__ == "__main__":
    unittest.main()
