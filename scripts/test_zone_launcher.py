"""Check Zone launcher resource structure and retained controls, without an APK build."""
import unittest
from pathlib import Path
import xml.etree.ElementTree as ET
ROOT = Path(__file__).resolve().parents[1]
APP = ROOT / "android/app/src/main"
A = "{http://schemas.android.com/apk/res/android}"
RETAINED = ["edit_game_path","btn_browse_path","btn_check_path","btn_view_logs","btn_report_bug","text_path_status","radiogroup_gamemode","radio_soc","radio_cs","radio_cop","check_nointro","check_nosound","check_noshadows","check_dlights","check_nosun","check_fastdxt","spinner_resolution","spinner_render_backend","text_render_backend_status","spinner_graphics_preset","spinner_performance","check_performance_log","edit_mod_name","edit_custom_args","label_look_sens","seek_look_sens","label_touch_opacity","seek_touch_opacity","label_touch_scale","seek_touch_scale","btn_edit_touch_layout","radiogroup_difficulty","radio_diff_novice","radio_diff_stalker","radio_diff_veteran","radio_diff_master","btn_start_new_game","btn_start_game"]
class ZoneLauncherTests(unittest.TestCase):
    def setUp(self):
        self.root = ET.parse(APP / "res/layout/activity_launcher.xml").getroot()
        self.by_id = {n.get(A+"id").split("/")[-1]: n for n in self.root.iter() if n.get(A+"id")}
        self.java = (APP / "java/org/openxray/LauncherActivity.java").read_text(encoding="utf-8")
    def test_all_original_controls_retained(self):
        self.assertTrue(set(RETAINED).issubset(self.by_id))
    def test_unique_ids(self):
        all_ids = [n.get(A+"id") for n in self.root.iter() if n.get(A+"id")]
        self.assertEqual(len(all_ids), len(set(all_ids)))
    def test_four_pages_and_tabs(self):
        for name in ("game", "settings", "controls", "data"):
            self.assertEqual(self.by_id["page_"+name].tag, "ScrollView")
            self.assertEqual(self.by_id["tab_"+name].tag, "Button")
            self.assertIn("R.id.page_"+name, self.java)
            self.assertIn("R.id.tab_"+name, self.java)
    def test_default_page(self):
        self.assertEqual(self.by_id["page_game"].get(A+"visibility"), "visible")
        for name in ("settings", "controls", "data"):
            self.assertEqual(self.by_id["page_"+name].get(A+"visibility"), "gone")
    def test_game_mode_and_difficulty_radio_groups(self):
        for name, count in (("radiogroup_gamemode", 3), ("radiogroup_difficulty", 4)):
            self.assertEqual(len(self.by_id[name].findall("RadioButton")), count)
    def test_custom_drawables_parse(self):
        for path in (APP / "res/drawable").glob("zone_*.xml"):
            ET.parse(path)
        ET.parse(APP / "res/color/zone_text_button.xml")
    def test_storage_status_navigation(self):
        self.assertIn("setCampaignDataStatus(", self.java)
        self.assertIn("R.id.tab_data).performClick()", self.java)
    def test_manual_build(self):
        s = (ROOT / ".github/workflows/android-foundation.yml").read_text()
        self.assertEqual(s.split("on:\n", 1)[1].split("\npermissions:", 1)[0].strip(), "workflow_dispatch:")
if __name__ == "__main__":
    unittest.main()
