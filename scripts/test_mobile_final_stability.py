"""RC6.15 source invariants; not native/runtime tests."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def source(path):
    return (ROOT / path).read_text(encoding="utf-8")
FS = source("src/xrCore/FS_impl.h")
LOC = source("src/xrCore/LocatorAPI.cpp")
TARGET = source("src/xrSound/SoundRender_TargetA.cpp")
AUDIO = source("src/xrSound/SoundRender_CoreA.cpp")
DEVICE = source("src/xrEngine/device.cpp")
SHADER = source("src/Layers/xrRenderPC_GL/rgl_shaders.cpp")
CACHE = source("src/Layers/xrRender/ShaderResourceTraits.h")
class FinalStabilityTests(unittest.TestCase):
    def test_chunk_bounds(self):
        self.assertIn("length - pos < header_size", FS)
        self.assertIn("dwSize <= length - impl().tell()", FS)
        self.assertIn("impl().seek(impl().tell() + dwSize)", FS)
    def test_null_close(self):
        self.assertIn("void CLocatorAPI::r_close(IReader*& fs)\n{\n    if (!fs)", LOC)
    def test_audio_allocation(self):
        self.assertIn("if (alGetError() != AL_NO_ERROR)", TARGET)
        self.assertIn("buffer && alIsBuffer(buffer)", TARGET)
        self.assertIn("pSource = 0;", TARGET)
        self.assertIn("buffer = 0;", TARGET)
    def test_listener_validation(self):
        method = AUDIO.split("void CSoundRender_CoreA::update_listener", 1)[1]
        self.assertLess(method.index("!_valid(dt)"), method.index("inherited::update_listener"))
    def test_frame_timing(self):
        self.assertIn("frameCounterEnd >= frameCounterStart", DEVICE)
        self.assertIn("fTimeDeltaReal <= 0.f", DEVICE)
    def test_shader_includes(self):
        self.assertIn("depth >= 64", SHADER)
        self.assertIn("load_includes(R, depth + 1)", SHADER)
        self.assertIn("if (!sources.compile(fs, options))", SHADER)
    def test_cache_writer(self):
        self.assertIn("if (!writer->valid())", CACHE)
if __name__ == "__main__":
    unittest.main()
