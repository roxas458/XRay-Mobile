"""RC5.6 source regression checks; native Android validation is separate."""
from pathlib import Path
import unittest
ROOT = Path(__file__).resolve().parents[1]
class RuntimeCompatibilityTests(unittest.TestCase):
    def test_legacy_atlas(self):
        s = (ROOT / "src/xrUICore/Windows/UIFrameLineWnd.cpp").read_text(encoding="utf-8")
        self.assertIn("ShadowOfChernobylMode && CUITextureMaster::ItemExist(texture)", s)
        self.assertIn("m_shader[flFirst] = m_shader[flBack];", s)
        self.assertIn("m_tex_rect[flSecond] = {0, 0, 0, 0};", s)
    def test_frame_geometry(self):
        s = (ROOT / "src/xrUICore/Windows/UIFrameLineWnd.cpp").read_text(encoding="utf-8")
        self.assertIn("if (!(total_line_len > 0.0f))", s)
        self.assertIn("if (!(ts.x > 0.f && ts.y > 0.f)) return;", s)
    def test_scroll_range(self):
        s = (ROOT / "src/xrUICore/ScrollBar/UIScrollBar.cpp").read_text(encoding="utf-8")
        self.assertIn("m_iMaxPos = _max(iMin, iMax);", s)
        self.assertNotIn("m_iMaxPos = iMax;\n    VERIFY(iMax >= iMin);", s)
    def test_texture_lookup(self):
        s = (ROOT / "src/xrUICore/XML/UITextureMaster.cpp").read_text(encoding="utf-8")
        self.assertIn("if (!default_texture || !default_texture[0])", s)
        self.assertIn("return texture_name.c_str() && strchr(texture_name.c_str(), _DELIMITER) == nullptr;", s)
    def test_path_direction(self):
        s = (ROOT / "src/xrGame/detail_path_manager_smooth.cpp").read_text(encoding="utf-8")
        self.assertIn("EDirectionType start_direction_type = eDirectionTypePP;", s)
        self.assertIn("EDirectionType direction_type = start_direction_type;", s)
        self.assertNotIn("\n                vertex_id = vertex_id;", s)
        self.assertNotIn("d = p;", s)
    def test_short_path(self):
        s = (ROOT / "src/xrGame/detail_path_manager_smooth.cpp").read_text(encoding="utf-8")
        self.assertIn("if (m_path.size() <= 1)", s)
        self.assertIn("B == E || m_key_points.size() == 1", s)
        self.assertIn("if (m_path.empty())\n        return;\n    add_patrol_point();", s)
    def test_path_initialization(self):
        s = (ROOT / "src/xrGame/detail_path_manager.h").read_text(encoding="utf-8")
        self.assertIn("STravelParams() : linear_velocity(0.f), angular_velocity(0.f), real_angular_velocity(0.f) {}", s)
        self.assertIn("STravelParamsIndex() : index(u32(-1)) {}", s)
    def test_native_flush(self):
        s = (ROOT / "src/xrCore/log.cpp").read_text(encoding="utf-8")
        self.assertIn("pending_lines >= 64", s)
        self.assertIn("std::chrono::milliseconds(500)", s)
        self.assertIn("|| ForceFlushLog || critical", s)
        self.assertIn("strstr(Core.Params, \"-force_flushlog\")", s)
    def test_logcat_flush(self):
        s = (ROOT / "android/app/src/main/java/org/openxray/AppLog.java").read_text(encoding="utf-8")
        self.assertIn("pendingLines >= 32 || now - lastFlush >= 250L || critical", s)
        self.assertIn("line.contains(\"Fatal signal\")", s)
        self.assertIn("writer.close();", s)
    def test_native_log_discovery(self):
        s = (ROOT / "android/app/src/main/java/org/openxray/AppLog.java").read_text(encoding="utf-8")
        self.assertIn("new File(dir, \"_appdata_/logs\")", s)
        self.assertIn("new File(dir, \"appdata/logs\")", s)
        self.assertIn("!lower.equals(APP_LOG_NAME)", s)
        self.assertIn("!lower.equals(LOGCAT_LOG_NAME)", s)
        self.assertIn("f.lastModified() > newest.lastModified()", s)
        self.assertNotIn("NOT FOUND (engine did not start)", s)
    def test_truthful_report(self):
        s = (ROOT / "android/app/src/main/java/org/openxray/LauncherActivity.java").read_text(encoding="utf-8")
        self.assertIn("Native engine log not found in known log folders.", s)
        self.assertNotIn("the engine never got far enough to create its log.", s)
if __name__ == "__main__":
    unittest.main()
