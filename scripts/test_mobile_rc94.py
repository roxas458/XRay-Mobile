import unittest
from pathlib import Path
import re
ROOT=Path(__file__).resolve().parents[1]
def read(p):return (ROOT/p).read_text(encoding="utf-8")
class AlifeLuaTests(unittest.TestCase):
    def test_registry(self):
        s=read("src/xrGame/safe_map_iterator_inline.h")
        self.assertIn("m_objects.emplace(id, value)",s)
        self.assertIn("m_objects.clear();\n    m_next_iterator = m_objects.end();",s)
        self.assertIn("m_objects.try_emplace(index, data)",read("src/xrGame/alife_abstract_registry_inline.h"))
    def test_config(self):
        self.assertIn("m_configs_lru.splice(m_configs_lru.begin(), m_configs_lru, found)",read("src/xrGame/alife_simulator.cpp"))
    def test_switch(self):
        s=read("src/xrGame/alife_switch_manager.cpp")
        self.assertIn("l_tpALifeCreatureAbstract ? l_tpALifeCreatureAbstract->get_health() : 0.f",s)
        self.assertIn("if (!parent) return;",s)
    def test_script_ownership(self):
        s=read("src/xrScriptEngine/script_process.hpp")
        self.assertIn("std::exchange(script.m_script_name, nullptr)",s)
        p=read("src/xrScriptEngine/script_process.cpp")
        self.assertLess(p.index("CScriptToRun request(std::move"),p.index("m_scripts_to_run.pop_back();"))
        self.assertNotIn("pstr S = xr_strdup(I)",p)
    def test_budget(self):
        s=read("src/xrScriptEngine/script_process.cpp")
        self.assertIn("MobileLuaPolicy::budgetTicks(ps_script_budget_ms, CPU::qpc_freq)",s)
        self.assertIn("CPU::QPC() - started >= budget",s)
    def test_version(self):
        m=re.search(r"\bversionCode\s+(\d+)",read("android/app/build.gradle"))
        self.assertIsNotNone(m)
        self.assertGreaterEqual(int(m.group(1)),57)
if __name__=="__main__":unittest.main()
