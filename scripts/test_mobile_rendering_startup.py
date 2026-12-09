"""Source-level checks for the RC4 texture-loading changes (not GPU tests)."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def source(path):
    return (ROOT / path).read_text(encoding="utf-8")
class RenderingStartupTests(unittest.TestCase):
    def setUp(self):
        self.loader = source("src/Layers/xrRenderGL/glTexture.cpp")
        self.texture = source("src/Layers/xrRenderGL/glSH_Texture.cpp")
        self.manager = source("src/Layers/xrRender/ResourceManager.cpp")
    def test_bump_lookup_short_circuits(self):
        self.assertIn('if (strstr(fname, "_bump") && !FS.exist(', self.loader)
    def test_reader_released_before_decode_and_upload(self):
        self.assertLess(self.loader.index("gli::load("), self.loader.index("FS.r_close(S);", self.loader.index("gli::load(")))
        self.assertLess(self.loader.index("FS.r_close(S);"), self.loader.index("glGenTextures(1, &pTexture)"))
        self.assertEqual(self.loader.count("FS.r_close(S);"), 2)
    def test_empty_texture_rejected(self):
        self.assertIn("if (texture.empty())", self.loader)
    def test_trace_opt_in(self):
        self.assertIn('strstr(Core.Params, "-texturetrace")', self.loader)
    def test_resident_texture_skip(self):
        self.assertIn("texture.second->flags.bLoaded && texture.second->surface_get()", self.manager)
        self.assertIn("Android texture upload:", self.manager)
    def test_unload_resets_handle(self):
        unload = self.texture.split("void CTexture::Unload()", 1)[1]
        self.assertIn("glDeleteTextures(1, &pSurface));\n    pSurface = 0;", unload)
        self.assertIn("flags.MemoryUsage = 0;", unload)
    def test_invalid_sequence_rate(self):
        self.assertLess(self.texture.index("if (fps <= 0 || fps > 1000)"), self.texture.index("seqMSPF = 1000 / fps;"))
    def test_binding_fallback(self):
        apply = self.texture.split("void CTexture::apply_load(", 1)[1].split("void CTexture::apply_theora(", 1)[0]
        self.assertIn("PostLoad();\n    bind(", apply)
        self.assertNotIn("else PostLoad()", apply)
if __name__ == "__main__":
    unittest.main()
