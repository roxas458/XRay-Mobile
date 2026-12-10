"""RC6.10 source policies, not GPU benchmarks."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def source(path):
    return (ROOT / path).read_text(encoding="utf-8")
LAUNCH = source("android/app/src/main/java/org/openxray/LauncherActivity.java")
TEX = source("src/Layers/xrRenderGL/glTexture.cpp")
AUDIO = source("src/xrSound/SoundRender_CoreA.cpp")
RAIN = source("src/Layers/xrRender/dxRainRender.cpp")
class LowEndTests(unittest.TestCase):
    def test_explicit_mode(self):
        self.assertIn('argsBuilder.append("-mobilelowend -sunstatic ")', LAUNCH)
        self.assertIn('RenderPolicy.graphicsPresetOrDefault(mPrefs.getString("graphics_preset", null))', LAUNCH)
    def test_render_budget(self):
        self.assertIn("RenderPolicy.lowEndResolution", LAUNCH)
        self.assertIn('{"r2_smap_size", "512"}', LAUNCH)
        self.assertIn('PerformancePolicy.profileIndex("battery")', LAUNCH)
    def test_mips_only_for_selected_world_textures(self):
        self.assertIn('strstr(Core.Params, "-mobilelowend") && texture.target() == gli::TARGET_2D', TEX)
        self.assertIn("if (worldTexture)", TEX)
        self.assertIn("firstMip + 1 < texture.levels()", TEX)
    def test_rebased_upload(self):
        self.assertIn("texture.extent(firstMip)", TEX)
        self.assertEqual(TEX.count("static_cast<GLint>(level - firstMip)"), 8)
        self.assertIn("texture.levels() - firstMip", TEX)
        self.assertIn("uploadedBytes += texture.size(level)", TEX)
    def test_audio_and_rain(self):
        self.assertIn("targetLimit = std::min(targetLimit, u32(16))", AUDIO)
        self.assertIn("visualBudget = 750", RAIN)
if __name__ == "__main__":
    unittest.main()
