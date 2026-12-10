"""RC6.14 source regressions, not native mmap tests."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1] / "src/xrCore"
def source(name):
    return (ROOT / name).read_text(encoding="utf-8")
FS = source("FS.cpp")
HEADER = source("FS_internal.h")
LOC = source("LocatorAPI.cpp")
STREAM = source("stream_reader.cpp")
INLINE = source("stream_reader_inline.h")
class WorldStreamingTests(unittest.TestCase):
    def test_exact_pack_mapping(self):
        self.assertIn("mapped_size(_mapped_size)", HEADER)
        self.assertIn("::munmap(base_address, mapped_size)", FS)
        self.assertIn("desc.size_real, sz)", LOC)
    def test_archive_range(self):
        self.assertIn("compressed > A.size - offset", LOC)
        self.assertIn("offset - start + compressed", LOC)
        self.assertIn("ptr == MAP_FAILED", LOC)
    def test_checked_decompression(self):
        self.assertIn("rtc_decompress_checked(dest, desc.size_real", LOC)
        self.assertIn("Invalid compressed archive entry", LOC)
    def test_window_length(self):
        self.assertIn("m_file_size - new_offset", STREAM)
        self.assertIn("m_mapped_size = prefix + readable", STREAM)
        self.assertIn("::munmap(m_current_map_view_of_file, m_mapped_size)", INLINE)
    def test_eof_and_reads(self):
        self.assertIn("new_offset == m_file_size", STREAM)
        self.assertIn("buffer_size <= m_file_size - tell()", STREAM)
        self.assertIn("std::min(available, buffer_size)", STREAM)
    def test_seek(self):
        self.assertIn("distance <= current", STREAM)
        self.assertIn("offset - m_current_offset_from_start <= m_current_window_size", INLINE)
    def test_string_across_windows(self):
        self.assertIn("memchr(m_current_pointer, 0, available)", STREAM)
        self.assertIn("value.append", STREAM)
        self.assertIn("Unterminated stream string", STREAM)
    def test_bounded_copy(self):
        self.assertIn("block_size = 64 * 1024", LOC)
        self.assertIn("std::min(capacity, static_cast<size_t>(r->elapsed()))", LOC)
if __name__ == "__main__":
    unittest.main()
