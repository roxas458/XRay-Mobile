"""RC6.9 source regression checks, not native audio playback tests."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def source(name):
    return (ROOT / "src/xrSound" / name).read_text(encoding="utf-8")
SRC = source("SoundRender_Source.cpp")
AL = source("SoundRender_CoreA.cpp")
CACHE = source("SoundRender_Core_SourceManager.cpp")
EMITTER = source("SoundRender_Emitter.cpp")

class MobileAudioSourceTests(unittest.TestCase):
    def test_silence_before_decode(self):
        self.assertIn("memset(dest, 0, size)", SRC)
        self.assertIn("!ovf || !m_data_info.blockAlign", SRC)
    def test_bounded_decoder_recovery(self):
        self.assertEqual(SRC.count("++retries >= 8"), 2)
        self.assertNotIn("TotalRet += ret;", SRC)
    def test_bounded_seek(self):
        self.assertIn("offset < -base || offset > length - base", SRC)
        self.assertIn("ov_pcm_seek(ovf, sample_offset) != 0", SRC)
    def test_failed_open_cleanup(self):
        self.assertIn("ov_open_callbacks(file, ovf, nullptr, 0, g_ov_callbacks) != 0", SRC)
        self.assertIn("FS.r_close(file);", SRC)
    def test_stream_layout(self):
        self.assertIn("ovi->channels > 2", SRC)
        self.assertIn("info->channels != ovi->channels", SRC)
    def test_pcm_size_and_metadata(self):
        self.assertIn("pcm_total > s64(u32(-1) / m_data_info.blockAlign)", SRC)
        self.assertIn("ovm->comment_lengths[0] < required", SRC)
    def test_context_activation(self):
        self.assertIn("if (!alcMakeContextCurrent(pContext))", AL)
        self.assertIn("if (pContext)", AL)
    def test_duplicate_cache_recheck(self):
        self.assertIn("const auto existing = s_sources.find(id);", CACHE)
        self.assertIn("return existing->second;", CACHE)
    def test_spatial_input(self):
        self.assertIn("!_valid(P) || !_valid(D) || !_valid(N)", AL)
        self.assertIn("if (!_valid(pos))", EMITTER)

if __name__ == "__main__":
    unittest.main()
