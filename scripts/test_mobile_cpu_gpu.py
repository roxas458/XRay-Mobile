"""RC6.12 source invariants, not GPU benchmarks."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def source(path):
    return (ROOT / path).read_text(encoding="utf-8")
BASE = "src/Layers/"
DETAIL = source(BASE + "xrRenderGL/glDetailManager_VS.cpp")
BACKEND = source(BASE + "xrRender/R_Backend.h")
REFLECT = source(BASE + "xrRenderGL/glr_constants.cpp")
CONST = source(BASE + "xrRender/r_constants.h")
MERGE = source(BASE + "xrRender/r_constants.cpp")
VIS = source(BASE + "xrRender/DetailManager.cpp")
class CpuGpuTests(unittest.TestCase):
    def test_reflected_capacity(self):
        self.assertEqual(REFLECT.count("L.array_size = size;"), 2)
        self.assertIn("array_size == C.array_size", CONST)
        self.assertIn("dL.array_size = sL.array_size;", MERGE)
    def test_batch_guards(self):
        self.assertIn("count > static_cast<size_t>(L.array_size)", BACKEND)
        self.assertIn("L.program != pp", BACKEND)
        self.assertIn("C->destination != expected", BACKEND)
        self.assertIn("L.cls != RC_1x4", BACKEND)
    def test_both_gl_paths(self):
        self.assertIn("glProgramUniform4fv(L.program, L.location", BACKEND)
        self.assertIn("glUniform4fv(L.location", BACKEND)
    def test_exact_instance_data(self):
        self.assertIn("batchConstants[base + 0].set(M._11 * scale", DETAIL)
        self.assertIn("batchConstants[base + 3].set(s, s, s, h)", DETAIL)
        self.assertIn("size_t(dwBatch) * 4", DETAIL)
    def test_full_and_partial_flush(self):
        self.assertEqual(DETAIL.count("uploadBatch();"), 2)
        self.assertIn("if (activeArray && cmd_list.set_ca_vec4_batch", DETAIL)
        self.assertIn("cmd_list.set_ca(array_ptr, static_cast<u32>(i)", DETAIL)
    def test_finite_visibility(self):
        self.assertIn("std::max(dist_sq, EPS_S)", VIS)
        self.assertIn("std::max(fade_limit - fade_start, EPS_S)", VIS)
if __name__ == "__main__":
    unittest.main()
