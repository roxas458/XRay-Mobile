"""RC5.4 targeted source regression checks; not a native runtime test."""
from pathlib import Path
import unittest
ROOT = Path(__file__).resolve().parents[1]
class WarningCleanupTests(unittest.TestCase):
    def test_sound_debug_initialization(self):
        s = (ROOT / "src/xrEngine/Stats.cpp").read_text(encoding="utf-8")
        self.assertIn("xr_string out_txt = (item.name.size() &&", s)
        self.assertNotIn("xr_string out_txt = (out_txt.size()", s)
    def test_graph_value_initialization(self):
        s = (ROOT / "src/xrAICore/Navigation/graph_abstract_inline.h").read_text(encoding="utf-8")
        self.assertIn("_vertex_id_type vertex_id{};", s)
        self.assertIn("_vertex_id_type vertex_id0{};", s)
        self.assertIn("_vertex_id_type vertex_id1{};", s)
        self.assertIn("_edge_weight_type edge_weight{};", s)
    def test_console_pointer_guards(self):
        s = (ROOT / "src/xrGame/console_commands_mp.cpp").read_text(encoding="utf-8")
        self.assertIn("if (!g_pGameLevel || !Level().game || IsGameTypeSingle())", s)
        self.assertNotIn("if (!(&Level()))", s)
        self.assertNotIn("if (!(&Game()))", s)
    def test_inventory_pointer_guard(self):
        s = (ROOT / "src/xrGame/ui/UIActorMenu.cpp").read_text(encoding="utf-8")
        self.assertIn("if (!g_pGameLevel || !Level().game || !Game().local_player", s)
        self.assertNotIn("if (!&Level()", s)
    def test_message_initialization(self):
        s = (ROOT / "src/xrGame/game_cl_base.cpp").read_text(encoding="utf-8")
        self.assertIn("u32 msg{};", s)
        self.assertNotIn("VERIFY(this && &P);", s)
    def test_sort_fallback(self):
        s = (ROOT / "src/xrGame/ui/ServerList.cpp").read_text(encoding="utf-8")
        self.assertIn("if (!func_name)", s)
        self.assertIn("ESortingMode mode = SORT_SERVERNAME;", s)
        self.assertIn("Msg(\"! Unsupported server sorting function: %s\", func_name);", s)
        self.assertNotIn("R_ASSERT2(false, \"Unsupported sorting function name\");", s)
    def test_empty_transport(self):
        s = (ROOT / "src/xrNetServer/empty/NET_Server.cpp").read_text(encoding="utf-8")
        self.assertIn("if (!C || !psNET_direct_connect)", s)
        self.assertIn("C->dwTime_LastUpdate = TimeGlobal(device_timer);", s)
        self.assertNotIn("u32 dwPending;", s)
    def test_render_context(self):
        s = (ROOT / "src/Layers/xrRenderPC_GL/gl_rendertarget_u_set_rt.cpp").read_text(encoding="utf-8")
        self.assertIn("VERIFY(dwWidth[cmd_list.context_id]  != 0);", s)
        self.assertIn("VERIFY(dwHeight[cmd_list.context_id] != 0);", s)
        self.assertNotIn("VERIFY(dwWidth  != 0);", s)
        self.assertNotIn("VERIFY(dwHeight != 0);", s)
    def test_bone_sentinel(self):
        s = (ROOT / "src/xrGame/BoneProtections.cpp").read_text(encoding="utf-8")
        self.assertIn("if (static_cast<u16>(bone_id) == BI_NONE)", s)
        self.assertIn("Unknown model bone in protection section", s)
        self.assertNotIn("R_ASSERT2(BI_NONE != bone_id", s)
    def test_community_sentinel(self):
        s = (ROOT / "src/xrGame/Entity.cpp").read_text(encoding="utf-8")
        self.assertIn("monster_community.index() != NO_MONSTER_COMMUNITY_INDEX", s)
        self.assertIn("team != static_cast<u8>(NO_COMMUNITY_INDEX)", s)
        self.assertNotIn("monster_community.team() != NO_COMMUNITY_INDEX", s)
    def test_level_sentinel(self):
        s = (ROOT / "src/xrGame/ai/stalker/ai_stalker.cpp").read_text(encoding="utf-8")
        self.assertIn("ai().level_graph().level_id() != static_cast<GameGraph::_LEVEL_ID>(-1)", s)
        self.assertNotIn("ai().level_graph().level_id() != u32(-1)", s)
    def test_scan_iteration(self):
        s = (ROOT / "src/xrGame/ai/monsters/chimera/chimera_attack_state_inline.h").read_text(encoding="utf-8")
        self.assertIn("for (u32 index = 0; index < num_scan_points; ++index)", s)
        self.assertNotIn("        ++index;\n    }\n\n    return select_target_for_attack_jump();", s)
    def test_lua_diagnostic(self):
        s = (ROOT / "src/xrScriptEngine/script_lua_helper.cpp").read_text(encoding="utf-8")
        self.assertIn("char szTmp[32];", s)
        self.assertIn("if (ar.short_src[0])", s)
        self.assertIn("const char* source = ar.source ? ar.source : \"\";", s)
        self.assertNotIn("if (ar.short_src)\n", s)
    def test_token_destructor(self):
        s = (ROOT / "src/xrServerEntities/script_token_list.h").read_text(encoding="utf-8")
        self.assertIn("~CScriptTokenList() noexcept;", s)
    def test_loading_draw(self):
        s = (ROOT / "src/xrEngine/IGame_Persistent.cpp").read_text(encoding="utf-8")
        self.assertIn("    //else\n    load_draw_internal();", s)
    def test_restrictor_indentation(self):
        s = (ROOT / "src/xrGame/space_restrictor.cpp").read_text(encoding="utf-8")
        self.assertIn("    CCustomZone* zone = smart_cast<CCustomZone*>(this);", s)
    def test_inventory_condition(self):
        s = (ROOT / "src/xrGame/ui/UIWpnParams.cpp").read_text(encoding="utf-8")
        self.assertIn("pSettings->line_exist(wpn_section, \"ammo_mag_size\") &&", s)
if __name__ == "__main__":
    unittest.main()
