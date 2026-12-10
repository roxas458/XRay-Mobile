"""RC6.13 source checks; not driver or native shader tests."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def source(path):
    return (ROOT / path).read_text(encoding="utf-8")
TRAITS = source("src/Layers/xrRender/ShaderResourceTraits.h")
SHADER = source("src/Layers/xrRenderPC_GL/rgl_shaders.cpp")
RES = source("src/Layers/xrRenderGL/glResourceManager_Resources.cpp")
class ShaderCacheTests(unittest.TestCase):
    def test_support(self):
        self.assertIn("GL_NUM_PROGRAM_BINARY_FORMATS", TRAITS)
        self.assertIn("!glProgramBinary || !glGetProgramBinary", TRAITS)
        self.assertIn('"-noshadercache"', TRAITS)
    def test_driver_key(self):
        self.assertIn("GL_VENDOR, GL_RENDERER, GL_VERSION, GL_SHADING_LANGUAGE_VERSION", TRAITS)
        self.assertIn("shaders_cache_oxr_v2", TRAITS)
    def test_bounded_payload(self):
        self.assertIn("reader->length() >= 6 * sizeof(u32)", TRAITS)
        self.assertIn("reader->elapsed() == length", TRAITS)
        self.assertIn("crc32(reader->pointer(), length) == checksum", TRAITS)
    def test_binary_actual_size(self):
        self.assertIn("written <= 0 || written > capacity", TRAITS)
        self.assertIn("writer->w(binary.data(), written)", TRAITS)
    def test_separable_key_uses_expanded_sources(self):
        self.assertIn("sources.compile(fs, options)", SHADER)
        self.assertIn("source = add_string(source, sources.get()[i])", SHADER)
        self.assertIn("load(program, driver, source, true)", SHADER)
        self.assertIn("save(program, driver, source, true)", SHADER)
    def test_monolithic_cache(self):
        self.assertIn("add_shader_source(vs, source)", TRAITS)
        self.assertIn("add_shader_source(ps, source)", TRAITS)
        self.assertIn("add_shader_source(gs, source)", TRAITS)
        self.assertIn("load(program, driver, source, false)", TRAITS)
        self.assertIn("save(program, driver, source, false)", TRAITS)
    def test_fallback(self):
        self.assertIn("error == GL_NO_ERROR && linked == GL_TRUE", TRAITS)
        self.assertIn("program = create_shader(pTarget, sources.get()", SHADER)
        self.assertIn("Keep shader references on failure", RES)
if __name__ == "__main__":
    unittest.main()
