import tempfile
import unittest
import zipfile
from pathlib import Path
from verify_trilogy_release import verify, REQUIRED


class ReleasePackagingTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.apk = Path(self.temp.name) / "fixture.apk"
        self.entries = {}
        for mode, folder in REQUIRED.items():
            self.entries[f"assets/{mode}/fsgame.ltx"] = b"fixture"
            self.entries[f"assets/{mode}/gamedata/{folder}/openxray.ltx"] = b"fixture"
            self.entries[f"assets/{mode}/gamedata/scripts/_g.script"] = b"fixture"
            for shader in ("deffer_detail_s_flat.vs", "deffer_detail_w_flat.vs"):
                self.entries[f"assets/{mode}/gamedata/shaders/gl/{shader}"] = b"fixture"

    def write(self):
        with zipfile.ZipFile(self.apk, "w") as archive:
            for name, value in self.entries.items():
                archive.writestr(name, value)

    def rejected(self):
        self.write()
        with self.assertRaises(ValueError):
            verify(self.apk)

    def test_valid(self):
        self.write()
        verify(self.apk)

    def test_missing_mode_fs(self):
        del self.entries["assets/soc/fsgame.ltx"]
        self.rejected()

    def test_empty_config(self):
        self.entries["assets/cs/gamedata/configs/openxray.ltx"] = b""
        self.rejected()

    def test_wrong_config_folder(self):
        self.entries["assets/soc/gamedata/configs/openxray.ltx"] = self.entries.pop(
            "assets/soc/gamedata/config/openxray.ltx")
        self.rejected()

    def test_missing_script(self):
        del self.entries["assets/cop/gamedata/scripts/_g.script"]
        self.rejected()

    def test_numbered_archive(self):
        self.entries["assets/cop/resources.db0"] = b"archive"
        self.rejected()

    def test_lettered_archive(self):
        self.entries["assets/soc/gamedata.DBA"] = b"archive"
        self.rejected()

    def test_missing_detail_shader(self):
        del self.entries["assets/cs/gamedata/shaders/gl/deffer_detail_w_flat.vs"]
        self.rejected()

    def test_empty_detail_shader(self):
        self.entries["assets/cop/gamedata/shaders/gl/deffer_detail_s_flat.vs"] = b""
        self.rejected()
