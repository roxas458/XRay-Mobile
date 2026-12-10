import unittest
from pathlib import Path
import re
ROOT=Path(__file__).resolve().parents[1]
def read(p):return (ROOT/p).read_text(encoding="utf-8")
class SaveTests(unittest.TestCase):
    def test_transaction(self):
        s=read("src/xrCore/Memory/MobileAtomicSave.h")
        self.assertIn("::mkstemp",s)
        self.assertIn("::fsync(fd)",s)
        self.assertIn("std::rename(temporary.c_str(), target)",s)
        self.assertNotIn("unlink(target)",s)
    def test_vfs(self):
        s=read("src/xrCore/LocatorAPI.cpp").split("bool CLocatorAPI::write_mobile_save_atomic",1)[1]
        self.assertLess(s.index("MobileAtomicSave::Write"),s.index("RegisterExternal(physical)"))
    def test_save(self):
        s=read("src/xrGame/alife_storage_manager.cpp")
        self.assertIn("FS.write_mobile_save_atomic",s)
        self.assertIn("MaxMobileUnpackedBytes",s)
    def test_preflight(self):
        s=read("src/xrGame/alife_storage_manager.cpp").split("bool CALifeStorageManager::load(LPCSTR",1)[1]
        self.assertLess(s.index("MobileSavePolicy::Structure"),s.index("    unload();"))
        self.assertIn("M_SPAWN, M_UPDATE, false",read("src/xrGame/saved_game_wrapper.cpp"))
    def test_stack(self):
        s=read("src/xrGame/alife_object_registry.cpp")
        self.assertNotIn("xr_alloca(count * sizeof(CSE_ALifeDynamicObject*))",s)
    def test_version(self):
        m=re.search(r"\bversionCode\s+(\d+)",read("android/app/build.gradle"))
        self.assertIsNotNone(m)
        self.assertGreaterEqual(int(m.group(1)),59)
if __name__=="__main__":unittest.main()
