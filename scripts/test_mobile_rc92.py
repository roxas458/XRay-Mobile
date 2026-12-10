import unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
def read(p): return (ROOT/p).read_text(encoding="utf-8")
class GpuTests(unittest.TestCase):
    def test_context_caps(self):
        h=read("src/Layers/xrRenderGL/glHW.cpp")
        self.assertIn("SDL_GL_GetCurrentContext() == m_context",h)
        self.assertIn("MobileCapsReady = false;",h.split("void CHW::DestroyDevice()",1)[1])
    def test_texture_path(self):
        s=read("src/Layers/xrRenderGL/glTexture.cpp")
        self.assertIn("gli::is_compressed(texture.format()) && !s_force_cpu",s)
        self.assertIn("HW.MobileS3TC, HW.MobileCompressedFormats",s)
        self.assertNotIn("s_s3tc_checked",s)
    def test_shader_key(self):
        s=read("src/Layers/xrRender/ShaderResourceTraits.h")
        self.assertIn("return HW.MobileDriverKey;",s)
        self.assertIn("return HW.MobileProgramBinaryFormats > 0;",s)
        self.assertIn("shaders_cache_oxr_v2",s)
    def test_sampler(self):
        self.assertIn("HW.MobileMaxAnisotropy",read("src/Layers/xrRenderGL/glState.cpp"))
    def test_buffer(self):
        s=read("src/Layers/xrRenderGL/glBufferUtils.cpp")
        self.assertEqual(s.count("MobileGpuPolicy::ValidRange(offset, size, m_Size)"),2)
        self.assertEqual(s.count("GL_COPY_READ_BUFFER, static_cast<GLuint>(previous)"),2)
    def test_present(self):
        self.assertIn("!pFB || !Device.dwWidth || !Device.dwHeight",read("src/Layers/xrRenderGL/glHW.cpp"))
    def test_version(self):
        import re
        m=re.search(r"\bversionCode\s+(\d+)",read("android/app/build.gradle"))
        self.assertIsNotNone(m)
        self.assertGreaterEqual(int(m.group(1)),55)
if __name__=="__main__":unittest.main()
