"""RC6.1 source regression checks; no full gameplay simulation."""
from pathlib import Path
import unittest
ROOT = Path(__file__).resolve().parents[1]
class OriginalMechanicsTests(unittest.TestCase):
    def test_namespace_stack(self):
        s = (ROOT / "src/xrScriptEngine/script_engine.cpp").read_text(encoding="utf-8")
        self.assertIn("lua_pushvalue(lua(), LUA_GLOBALSINDEX);", s)
        self.assertIn("lua_pushlstring(lua(), segment,", s)
        self.assertIn("lua_settop(lua(), start);", s)
        self.assertNotIn("FATAL(\" Error : the namespace name is already being used", s)
    def test_raw_callback_lookup(self):
        s = (ROOT / "src/xrScriptEngine/script_engine.cpp").read_text(encoding="utf-8")
        self.assertIn("lua_pushstring(lua(), identifier);\n    lua_rawget(lua(), -2);", s)
        self.assertIn("MobileLuaPolicy::callbackFits(function_to_call, 256)", s)
        self.assertNotIn("while (lua_next(lua(), -2))", s)
        self.assertNotIn("p = name - 1;", s)
    def test_utf8_bom(self):
        s = (ROOT / "src/xrScriptEngine/script_engine.cpp").read_text(encoding="utf-8")
        self.assertIn("static_cast<unsigned char>(caBuffer[0]) == 0xEF", s)
        self.assertIn("caBuffer += 3;\n        tSize -= 3;", s)
    def test_required_script(self):
        s = (ROOT / "src/xrScriptEngine/script_engine.cpp").read_text(encoding="utf-8")
        self.assertIn("Required script not found: %s", s)
        self.assertIn("lua_type(L, 2) != LUA_TSTRING", s)
        self.assertIn("lua_pushvalue(L, 2);\n    lua_rawget(L, 1);", s)
    def test_callback_policy(self):
        s = (ROOT / "src/xrScriptEngine/mobile_lua_policy.h").read_text(encoding="utf-8")
        self.assertIn("constexpr bool callbackFits(", s)
        self.assertIn("ns.size() >= capacity || fn.size() >= capacity", s)
        self.assertIn("name[i] == '.' && name[i - 1] == '.'", s)
    def test_dialog_lifetime(self):
        s = (ROOT / "src/xrGame/PhraseDialogManager.cpp").read_text(encoding="utf-8")
        self.assertIn("const DIALOG_SHARED_PTR active = phrase_dialog;", s)
        self.assertIn("if (!continue_talking || active->IsFinished())", s)
        self.assertIn("std::find(m_ActiveDialogs.begin(), m_ActiveDialogs.end(), active)", s)
    def test_dialog_branches(self):
        s = (ROOT / "src/xrGame/PhraseDialog.cpp").read_text(encoding="utf-8")
        self.assertIn("!data()->m_PhraseGraph.vertex(\"0\")", s)
        self.assertIn("No available reply in dialog", s)
        self.assertIn("phrase_dialog->m_bFinished = true;", s)
        self.assertNotIn("R_ASSERT2(!phrase_dialog->m_PhraseVector.empty()", s)
    def test_dialog_scripts(self):
        s = (ROOT / "src/xrGame/PhraseScript.cpp").read_text(encoding="utf-8")
        self.assertIn("if (tag_text && *tag_text)", s)
        self.assertIn("if (!pOwner || !Actor()) return false;", s)
        self.assertIn("return res ? res : str_to_translate;", s)
        self.assertIn("Dialog action failed:", s)
    def test_quest_transitions(self):
        s = (ROOT / "src/xrGame/GameTask.cpp").read_text(encoding="utf-8")
        self.assertIn("if (m_task_state == state) return;", s)
        self.assertIn("if (objective_id >= GetObjectivesCount())", s)
        self.assertIn("if (!(*it).is_valid()) return false;", s)
    def test_quest_manager(self):
        s = (ROOT / "src/xrGame/GametaskManager.cpp").read_text(encoding="utf-8")
        self.assertIn("if (!task || objective_id >= task->GetObjectivesCount())", s)
        self.assertIn("ActiveTask(type) == task", s)
        self.assertIn("objective_id < task->GetObjectivesCount(true)", s)
    def test_item_use(self):
        s = (ROOT / "src/xrGame/ActorInput.cpp").read_text(encoding="utf-8")
        self.assertIn("const shared_str used_item_name = itm->NameItem();", s)
        self.assertIn("used_item_name.c_str()", s)
        self.assertIn("if (_s && _s->wnd())", s)
        self.assertIn("m_pUsableObject && m_pObjectWeLookingAt", s)
    def test_thread_diagnostics(self):
        s = (ROOT / "src/xrScriptEngine/script_thread.cpp").read_text(encoding="utf-8")
        self.assertIn("Script thread failed: %s", s)
if __name__ == "__main__":
    unittest.main()
