import unittest
from mobile_release_metadata import metadata

class MetadataTests(unittest.TestCase):
    def test_release_candidate(self):
        result = metadata('versionCode 42\nversionName "1.0.1-rc.7"\n')
        self.assertEqual(result["version_code"], "42")
        self.assertEqual(result["apk_name"], "XRay-Mobile-1.0.1-rc.7-arm64-debug.apk")
    def test_nested_rc(self):
        self.assertEqual(metadata('versionCode 41\nversionName "1.0.1-rc.6.15"')["version_name"], "1.0.1-rc.6.15")
    def test_stable(self):
        self.assertEqual(metadata('versionCode 43\nversionName "1.0.1"')["artifact_name"], "XRay-Mobile-1.0.1-arm64-debug")
    def test_duplicate(self):
        with self.assertRaises(ValueError):
            metadata('versionCode 42\nversionCode 43\nversionName "1.0.1"')
    def test_invalid_name(self):
        with self.assertRaises(ValueError):
            metadata('versionCode 42\nversionName "../x"')
    def test_invalid_code(self):
        with self.assertRaises(ValueError):
            metadata('versionCode 0\nversionName "1.0.1"')
    def test_missing(self):
        with self.assertRaises(ValueError):
            metadata('versionCode 42')
if __name__ == "__main__":
    unittest.main()
