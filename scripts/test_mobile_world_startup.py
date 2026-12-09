"""Source-level checks of RC5 startup guards; no native runtime simulation."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def source(path):
    return (ROOT / path).read_text(encoding="utf-8")
class WorldStartupTests(unittest.TestCase):
    def test_level_stream_guard(self):
        s = source("src/xrEngine/IGame_Level.cpp")
        self.assertLess(s.index("if (!LL_Stream)"), s.index("IReader& fs = *LL_Stream"))
    def test_level_header_before_collision(self):
        s = source("src/xrEngine/IGame_Level.cpp")
        self.assertLess(s.index("fs.find_chunk(fsL_HEADER) != sizeof(H)"), s.index("ObjectSpace.Load("))
        self.assertLess(s.index("XRCL_PRODUCTION_VERSION != H.XRLC_version"), s.index("ObjectSpace.Load("))
    def test_world_phase_diagnostics(self):
        s = source("src/xrEngine/IGame_Level.cpp")
        phases = ["collision ready", "render geometry ready", "objects ready"]
        indices = [s.index(phase) for phase in phases]
        self.assertEqual(indices, sorted(indices))
    def test_alife_command_line_guard(self):
        s = source("src/xrGame/alife_simulator.cpp")
        self.assertLess(s.index("R_ASSERT2(command_line &&"), s.index("setup_command_line(command_line)"))
    def test_failed_config_read_not_cached(self):
        s = source("src/xrGame/alife_simulator.cpp")
        self.assertLess(s.index("if (!reader)"), s.index("std::make_pair(config, reader)"))
    def test_level_name_guard(self):
        s = source("src/xrGame/alife_update_manager.cpp")
        self.assertIn('if (g_pGameLevel)\n        g_pGamePersistent->LoadTitle("st_server_connecting"', s)
    def test_save_writer_guard(self):
        s = source("src/xrGame/alife_storage_manager.cpp")
        self.assertLess(s.index("if (!writer || !writer->valid())"), s.index("writer->w_u32("))
        self.assertLess(s.index("if (!dest_count)"), s.index("FS.w_open(temp)"))
    def test_last_save_after_load(self):
        s = source("src/xrGame/alife_storage_manager.cpp").split("bool CALifeStorageManager::load(LPCSTR",1)[1]
        self.assertLess(s.index("VERIFY(graph().actor())"), s.index("xr_strcpy(g_last_saved_game, save_name)"))
    def test_prefetch_reuses_pool(self):
        s = source("src/Layers/xrRender/ModelPool.cpp").split("void CModelPool::Prefetch()",1)[1].split("void CModelPool::ClearPool",1)[0]
        self.assertLess(s.index("Pool.find(normalized)"), s.index("Create(item.first.c_str())"))
        self.assertIn("Android model prefetch:", s)
    def test_manual_build(self):
        s = source(".github/workflows/android-foundation.yml")
        self.assertEqual(s.split("on:\n",1)[1].split("\npermissions:",1)[0].strip(), "workflow_dispatch:")
if __name__ == "__main__":
    unittest.main()
