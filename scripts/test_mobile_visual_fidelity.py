"""RC6.5 source regressions, not native GL or visual tests."""
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
STATE = (ROOT / "src/Layers/xrRenderGL/glState.cpp").read_text(encoding="utf-8")

class VisualFidelitySourceTests(unittest.TestCase):
    def test_normalized_border(self):
        block = STATE.split("case D3DSAMP_BORDERCOLOR:", 1)[1].split("case D3DSAMP_MAGFILTER:", 1)[0]
        self.assertEqual(block.count("/ 255.0f"), 4)
        self.assertIn("glSamplerParameterfv", block)
        self.assertNotIn("glSamplerParameterIuiv", block)
        self.assertIn("GLAD_GL_ES_VERSION_3_2", block)

    def test_mip_level_uses_sampler_lod(self):
        block = STATE.split("case D3DSAMP_MAXMIPLEVEL:", 1)[1].split("case D3DSAMP_MAXANISOTROPY:", 1)[0]
        self.assertIn("glSamplerParameterf(m_samplerArray[stage], GL_TEXTURE_MIN_LOD", block)
        self.assertNotIn("glSamplerParameteri", block)

    def test_apply_does_not_reset_lod(self):
        block = STATE.split("void glState::Apply()", 1)[1].split("void glState::Release()", 1)[0]
        self.assertNotIn("GL_TEXTURE_MIN_LOD", block)
        self.assertNotIn("GL_TEXTURE_MAX_LOD", block)

    def test_anisotropy_respects_hardware_limits(self):
        block = STATE.split("case D3DSAMP_MAXANISOTROPY:", 1)[1].split("case XRDX11SAMP_COMPARISONFILTER:", 1)[0]
        self.assertIn("GL_MAX_TEXTURE_MAX_ANISOTROPY", block)
        # RC9.2 centralizes anisotropy bounds in a host-tested GPU policy.
        self.assertIn("if (HW.HasMobileCaps())", block)
        self.assertIn("maxAnisotropy = HW.MobileMaxAnisotropy;", block)
        self.assertIn("MobileGpuPolicy::Anisotropy(static_cast<GLfloat>(value), maxAnisotropy)", block)
        policy = (ROOT / "src/Layers/xrRenderGL/MobileGpuPolicy.h").read_text(encoding="utf-8")
        self.assertIn("!std::isfinite(maximum) || maximum < 1.f", policy)
        self.assertIn("!std::isfinite(requested)", policy)
        self.assertIn("std::max(1.f, std::min(requested, maximum))", policy)
        self.assertIn("GL_TEXTURE_MAX_ANISOTROPY, requested", block)

if __name__ == "__main__":
    unittest.main()
