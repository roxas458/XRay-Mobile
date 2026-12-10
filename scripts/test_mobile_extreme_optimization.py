"""RC6.11 source invariants; native/device behavior requires compilation."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def source(path):
    return (ROOT / path).read_text(encoding="utf-8")
LAUNCH = source("android/app/src/main/java/org/openxray/LauncherActivity.java")
POLICY = source("android/app/src/main/java/org/openxray/RenderPolicy.java")
TEX = source("src/Layers/xrRenderGL/glTexture.cpp")
POOL = source("src/Layers/xrRender/ModelPool.cpp")

class ExtremeOptimizationTests(unittest.TestCase):
    def test_quality_is_manual(self):
        self.assertIn('if (saved == null) return "none";', POLICY)
        self.assertNotIn("isLowRamDevice()", LAUNCH)
        self.assertNotIn('lowEnd ? "ultra_low"', LAUNCH)
    def test_saved_choice_preserved(self):
        self.assertIn('case "extreme": case "ultra_low":', POLICY)
        self.assertIn("return saved;", POLICY)
    def test_trim_before_decode(self):
        self.assertLess(TEX.index("size_t firstMip = 0;"), TEX.index("fast_dxt_decode(texture, firstMip)"))
        self.assertIn("src.levels() - firstMip", TEX)
        self.assertIn("src.extent(firstMip)", TEX)
        self.assertIn("src.data(0, face, level + firstMip)", TEX)
    def test_decode_rebases_once(self):
        fast = TEX.split("if (!fast.empty())", 1)[1].split("else", 1)[0]
        self.assertIn("firstMip = 0;", fast)
        self.assertIn("texture.levels() - firstMip", TEX)
    def test_model_cache_only_opt_in(self):
        self.assertIn('strstr(Core.Params, "-mobilelowend") && Pool.count(it->second) >= 2', POOL)
        self.assertIn("constexpr size_t max_inactive_per_model = 8;", POOL)
    def test_optional_warmup_only_opt_in(self):
        prefetch = POOL.split("void CModelPool::Prefetch()", 1)[1]
        self.assertIn('if (strstr(Core.Params, "-mobilelowend"))', prefetch)
        self.assertLess(prefetch.index("skipped optional warm-up"), prefetch.index("dxRender_Visual* V = Create("))
if __name__ == "__main__":
    unittest.main()
