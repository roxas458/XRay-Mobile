"""Source-level regression checks for SoC object factory startup ordering."""
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

def source(path):
    return (ROOT / path).read_text(encoding="utf-8")

class ObjectFactoryStartupTests(unittest.TestCase):
    def test_fallback_not_called_during_factory_init(self):
        src = source("src/xrServerEntities/object_factory_script.cpp")
        init = src.split("void CObjectFactory::register_script_classes()", 1)[1].split("void CObjectFactory::ensure_soc_main_menu()", 1)[0]
        self.assertNotIn("MAIN_MNU", init)
        self.assertNotIn("register_script_class(", init)

    def test_configured_registrators_before_fallback_and_export(self):
        src = source("src/xrGame/ai_space.cpp")
        setup = src.split("void CAI_Space::SetupScriptEngine()", 1)[1].split("void CAI_Space::RestartScriptEngine()", 1)[0]
        steps = ["GEnv.ScriptEngine->init(", "RegisterScriptClasses();",
                 "factory.ensure_soc_main_menu();", "factory.register_script();", "LoadCommonScripts();"]
        positions = [setup.index(step) for step in steps]
        self.assertEqual(positions, sorted(positions))
        self.assertEqual(len(set(positions)), len(positions))

    def test_fallback_only_for_missing_soc_menu(self):
        src = source("src/xrServerEntities/object_factory_script.cpp")
        fallback = src.split("void CObjectFactory::ensure_soc_main_menu()", 1)[1].split("struct CInternal", 1)[0]
        self.assertIn('!GEnv.isDedicatedServer', fallback)
        self.assertIn('strstr(Core.Params, "-soc")', fallback)
        self.assertIn('strstr(Core.Params, "-shoc")', fallback)
        self.assertLess(fallback.index('if (!item(TEXT2CLSID("MAIN_MNU"), true))'),
                        fallback.index('register_script_class("ui_main_menu.main_menu"'))

    def test_factory_reset_before_setup(self):
        src = source("src/xrGame/ai_space.cpp")
        restart = src.split("void CAI_Space::RestartScriptEngine()", 1)[1].split("void CAI_Space::load(", 1)[0]
        self.assertLess(restart.index("FireEvent(EVENT_SCRIPT_ENGINE_RESET)"), restart.index("SetupScriptEngine();"))

    def test_duplicate_assertion_preserved(self):
        src = source("src/xrServerEntities/object_factory_inline.h")
        self.assertIn("clsid is duplicated", src)
        self.assertIn("VERIFY2(0,", src)

    def test_manual_build_only(self):
        src = source(".github/workflows/android-foundation.yml")
        triggers = src.split("on:\n", 1)[1].split("\npermissions:", 1)[0]
        self.assertEqual(triggers.strip(), "workflow_dispatch:")

if __name__ == "__main__":
    unittest.main()
