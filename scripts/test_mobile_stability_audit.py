"""RC5.3 source invariants. Does not execute the renderer or the Android game."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def read(path):
    return (ROOT / path).read_text(encoding="utf-8")
class StabilityAuditTests(unittest.TestCase):
    def test_texture_validation(self):
        s = read("src/Layers/xrRenderGL/glTexture.cpp")
        self.assertLess(s.index("if (img_size < 16)"), s.index("gli::load("))
        self.assertLess(s.index("unsupported texture target or decode failure"), s.index("GL.translate(texture.format()"))
    def test_failed_texture_discarded(self):
        s = read("src/Layers/xrRenderGL/glTexture.cpp")
        self.assertEqual(s.count("upload_failed = true;"), 4)
        self.assertIn("if (upload_failed)\n    {\n        glDeleteTextures(1, &pTexture);\n        return 0;", s)
    def test_texture_memory(self):
        s = read("src/Layers/xrRenderGL/glTexture.cpp")
        self.assertIn("size_t uploadedBytes = texture.size();", s)
        self.assertIn("uploadedBytes += texture.size(level);", s)
        self.assertIn("std::min<size_t>(uploadedBytes, 0x0FFFFFFFu)", s)
    def test_save_path_and_writer(self):
        s = read("src/xrGame/alife_storage_manager.cpp")
        self.assertEqual(s.count("path_overhead >= sizeof(save_name)"), 2)
        self.assertLess(s.index("!writer || !writer->valid()"), s.index("writer->w_u32("))
    def test_save_preview_guards(self):
        s = read("src/xrGame/saved_game_wrapper.cpp")
        for token in ("reader.find_chunk(GAME_TIME_CHUNK_DATA) <", "reader.find_chunk(OBJECT_CHUNK_DATA) <", "if (!count) return;", "if (object->ID != 0 || !actor)", "object->m_tGraphID >= graph.header().vertex_count()"):
            self.assertIn(token, s)
    def test_file_stat_guards(self):
        s = read("src/xrCore/LocatorAPI.cpp")
        self.assertIn("if (_stat(fname, &st) != 0)", s)
        self.assertIn("if (::stat(fname, &st) != 0)", s)
    def test_level_load_failure(self):
        s = read("src/xrGame/Level_network_start_client.cpp")
        self.assertIn("if (!Load(level_id))", s)
        self.assertLess(s.index("if (!Load(level_id))"), s.index("map_data.m_map_loaded = true;"))
    def test_floating_joystick_origin(self):
        s = read("android/app/src/main/java/org/openxray/TouchOverlayView.java")
        self.assertIn("mJoyTouchOffsetX = x - mJoyBaseX;", s)
        self.assertIn("x - mJoyBaseX - mJoyTouchOffsetX", s)
        self.assertIn("y - mJoyBaseY - mJoyTouchOffsetY", s)
    def test_bad_button_json(self):
        s = read("android/app/src/main/java/org/openxray/TouchLayoutConfig.java")
        self.assertIn("btns.optJSONObject(id)", s)
        self.assertIn("if (bObj == null) continue;", s)
    def test_manual_ci(self):
        s = read(".github/workflows/android-foundation.yml")
        self.assertEqual(s.split("on:\n", 1)[1].split("\npermissions:", 1)[0].strip(), "workflow_dispatch:")
if __name__ == "__main__":
    unittest.main()
