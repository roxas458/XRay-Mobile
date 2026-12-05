import struct
import tempfile
import unittest
import zipfile
from pathlib import Path

from verify_mobile_apk import verify


class ApkCheckTests(unittest.TestCase):
    def make_apk(self, path, omit=None, machine=183, extra_abi=False):
        header = bytearray(20)
        header[:6] = b"\x7fELF\x02\x01"
        struct.pack_into("<H", header, 18, machine)
        files = {"AndroidManifest.xml": b"manifest", "classes.dex": b"dex"}
        for name in ("libmain.so", "libxrEngine.so", "libxrGame.so"):
            files[f"lib/arm64-v8a/{name}"] = bytes(header)
        for mode in ("soc", "cs", "cop"):
            files[f"assets/{mode}/fsgame.ltx"] = b"overlay"
        if extra_abi:
            files["lib/x86_64/libextra.so"] = bytes(header)
        with zipfile.ZipFile(path, "w") as archive:
            for name, data in files.items():
                if name != omit:
                    archive.writestr(name, data)

    def test_valid(self):
        with tempfile.TemporaryDirectory() as d:
            apk = Path(d) / "test.apk"
            self.make_apk(apk)
            self.assertEqual(verify(apk), 3)

    def test_missing_overlay(self):
        with tempfile.TemporaryDirectory() as d:
            apk = Path(d) / "test.apk"
            self.make_apk(apk, omit="assets/cs/fsgame.ltx")
            with self.assertRaisesRegex(ValueError, "Missing game overlay: cs"):
                verify(apk)

    def test_wrong_elf_machine(self):
        with tempfile.TemporaryDirectory() as d:
            apk = Path(d) / "test.apk"
            self.make_apk(apk, machine=62)
            with self.assertRaisesRegex(ValueError, "AArch64"):
                verify(apk)

    def test_unexpected_abi(self):
        with tempfile.TemporaryDirectory() as d:
            apk = Path(d) / "test.apk"
            self.make_apk(apk, extra_abi=True)
            with self.assertRaisesRegex(ValueError, "Unexpected ABI"):
                verify(apk)

    def test_missing_engine(self):
        with tempfile.TemporaryDirectory() as d:
            apk = Path(d) / "test.apk"
            self.make_apk(apk, omit="lib/arm64-v8a/libxrEngine.so")
            with self.assertRaisesRegex(ValueError, "Missing native library"):
                verify(apk)


if __name__ == "__main__":
    unittest.main()
