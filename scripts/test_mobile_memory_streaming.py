"""RC6.3 source invariants; not a measured memory or GPU test."""
from pathlib import Path
import unittest
ROOT = Path(__file__).resolve().parents[1]
class MemoryStreamingTests(unittest.TestCase):
    def test_deferred_loaded_state(self):
        s = (ROOT / "src/Layers/xrRender/ResourceManager.cpp").read_text(encoding="utf-8")
        self.assertIn("if (texture.second->flags.bLoaded)", s)
        self.assertIn("++reused;", s)
        self.assertIn("u64 resident_bytes = 0;", s)
        self.assertNotIn("texture.second->flags.bLoaded && texture.second->surface_get()", s)
    def test_idempotent_load(self):
        s = (ROOT / "src/Layers/xrRenderGL/glSH_Texture.cpp").read_text(encoding="utf-8")
        self.assertIn("if (flags.bLoaded) return;", s)
        self.assertIn("flags.bLoaded = FALSE;", s)
    def test_empty_sequence(self):
        s = (ROOT / "src/Layers/xrRenderGL/glSH_Texture.cpp").read_text(encoding="utf-8")
        self.assertIn("if (!seqMSPF || seqDATA.empty())", s)
        self.assertIn("apply_normal(cmd_list, dwStage);", s)
    def test_sequence_memory(self):
        s = (ROOT / "src/Layers/xrRenderGL/glSH_Texture.cpp").read_text(encoding="utf-8")
        self.assertIn("std::min<u64>(u64(flags.MemoryUsage) + mem, 0x0FFFFFFFu)", s)
        self.assertNotIn("flags.MemoryUsage += mem;", s)
    def test_unload_state(self):
        s = (ROOT / "src/Layers/xrRenderGL/glSH_Texture.cpp").read_text(encoding="utf-8")
        self.assertIn("m_width = m_height = 0;\n    seqMSPF = 0;\n    flags.seqCycles = FALSE;", s)
    def test_allocation_failure(self):
        s = (ROOT / "src/Layers/xrRenderGL/glTexture.cpp").read_text(encoding="utf-8")
        self.assertIn("if (err == GL_OUT_OF_MEMORY)", s)
        self.assertIn("out of memory allocating texture", s)
    def test_stop_upload(self):
        s = (ROOT / "src/Layers/xrRenderGL/glTexture.cpp").read_text(encoding="utf-8")
        self.assertIn("layer < texture.layers() && !upload_failed", s)
        self.assertIn("face < texture.faces() && !upload_failed", s)
        self.assertIn("level < texture.levels() && !upload_failed", s)
    def test_inactive_model_limit(self):
        s = (ROOT / "src/Layers/xrRender/ModelPool.cpp").read_text(encoding="utf-8")
        self.assertIn("constexpr size_t max_inactive_per_model = 8;", s)
        self.assertIn("if (Pool.count(it->second) >= max_inactive_per_model)\n                Discard(V, TRUE);", s)
    def test_queue_lifetime(self):
        s = (ROOT / "src/Layers/xrRender/ModelPool.cpp").read_text(encoding="utf-8")
        self.assertIn("Pool.clear();\n    // Registry owns the queued instances as well; do not keep stale pointers.\n    ModelsToDelete.clear();", s)
    def test_memory_telemetry(self):
        s = (ROOT / "android/app/src/main/java/org/openxray/OpenXRayActivity.java").read_text(encoding="utf-8")
        self.assertIn("android.os.Debug.getPss()", s)
        self.assertIn("processPssMiB=", s)
        self.assertIn("public void onLowMemory()", s)
        self.assertIn("TRIM_MEMORY_RUNNING_CRITICAL", s)
if __name__ == "__main__":
    unittest.main()
