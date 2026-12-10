"""RC7.2 source invariants."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def read(path):
    return (ROOT / path).read_text(encoding="utf-8")
class PrebuildAudit(unittest.TestCase):
    def test_shader_options(self):
        s = read("src/Layers/xrRenderPC_GL/rgl_shaders.cpp")
        self.assertIn("xr_vector<xr_string> m_options;", s)
        self.assertNotIn("string512 m_options[128]", s)
        self.assertIn("m_options[idx].c_str()", s)
    def test_file_registry(self):
        s = read("src/xrCore/LocatorAPI.cpp")
        self.assertEqual(s.count("std::lock_guard<std::mutex> guard(g_open_files_mutex)"), 3)
        self.assertIn("snapshot = g_open_files;", s)
        self.assertIn("if (it != g_open_files.end())", s)
    def test_manual_workflow(self):
        s = read(".github/workflows/android-foundation.yml")
        self.assertEqual(s.split("on:\n", 1)[1].split("\npermissions:", 1)[0].strip(), "workflow_dispatch:")
        self.assertIn("if: ${{ false }}", s)
if __name__ == "__main__":
    unittest.main()
