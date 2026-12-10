import unittest
from pathlib import Path
import re
ROOT=Path(__file__).resolve().parents[1]
def read(p):return (ROOT/p).read_text(encoding="utf-8")
class ResourceTests(unittest.TestCase):
    def test_alpha(self):
        s=read("src/xrEngine/xrTheora_Surface.cpp")
        self.assertIn("PixelIndex(w, h, stride)",s)
        self.assertNotIn("data[++pos]",s)
        self.assertIn("incompatible alpha stream",s)
    def test_decoder(self):
        s=read("src/xrEngine/xrTheora_Stream.cpp")
        self.assertNotIn("exit(1);",s)
        self.assertIn("if (!source) return false;",s)
        self.assertIn("if (!key_rate) key_rate = std::numeric_limits<u32>::max();",s)
    def test_scratch(self):
        s=read("src/Layers/xrRenderGL/glSH_Texture.cpp")
        self.assertIn("ReleaseVideoScratch",s)
        self.assertIn("xr_vector<GLuint>().swap(seqDATA)",s)
    def test_memory(self):
        s=read("src/Layers/xrRender/ResourceManager.cpp")
        self.assertEqual(s.count("MobileResourcePolicy::SaturatingAdd"),2)
    def test_teardown(self):
        self.assertIn("xr_vector<ref_texture>().swap(m_necessary)",read("src/Layers/xrRender/ResourceManager_Loader.cpp"))
    def test_version(self):
        m=re.search(r"\bversionCode\s+(\d+)",read("android/app/build.gradle"))
        self.assertIsNotNone(m)
        self.assertGreaterEqual(int(m.group(1)),56)
if __name__=="__main__":unittest.main()
