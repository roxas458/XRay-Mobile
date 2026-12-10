"""RC6.7 source regressions, not native A-Life simulation."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def source(name):
    return (ROOT / "src/xrGame" / name).read_text(encoding="utf-8")
DETAIL = source("alife_monster_detail_path_manager.cpp")
PATROL = source("alife_monster_patrol_path_manager.cpp")
MOVE = source("alife_monster_movement_manager.cpp")

class ALifeNavigationTests(unittest.TestCase):
    def test_route_origin(self):
        actual = DETAIL.split("::actual() const", 1)[1].split("::failed()", 1)[0]
        self.assertIn("m_path.back() != object().get_object().m_tGraphID", actual)
    def test_stale_route_returns(self):
        follow = DETAIL.split("::follow_path(", 1)[1].split("::on_switch_online()", 1)[0]
        self.assertIn("make_inactual();\n        return;", follow)
    def test_reset_partial_travel(self):
        reset = DETAIL.split("::make_inactual()", 1)[1].split("::actualize()", 1)[0]
        self.assertIn("m_walked_distance = 0.f", reset)
    def test_switch_time_baseline(self):
        switch = DETAIL.split("::on_switch_online()", 1)[1].split("::draw_level_position()", 1)[0]
        self.assertEqual(switch.count("m_last_update_time = 0;"), 2)
        self.assertIn("current_time < m_last_update_time", DETAIL)
    def test_stationary_object(self):
        self.assertIn("time_factor <= 0.f", DETAIL)
        self.assertIn("m_speed <= 0.f", DETAIL)
        self.assertIn("m_speed = 0.f", DETAIL)
    def test_coincident_positions(self):
        self.assertLess(DETAIL.index("direction.square_magnitude() <= EPS_S * EPS_S"), DETAIL.index("direction.normalize()"))
    def test_empty_patrol(self):
        self.assertIn("path().vertices().empty()", PATROL)
        self.assertIn("if (!patrol().has_target())", MOVE)
    def test_patrol_dead_end_returns(self):
        branch = PATROL.split("if (!branching_factor)", 1)[1].split("u32 chosen", 1)[0]
        self.assertIn("return;", branch)
        self.assertIn("std::swap", branch)
    def test_real_patrol_vertex_ids(self):
        self.assertIn("path().vertices().begin()->first", PATROL)
        self.assertIn("path().vertices().rbegin()->first", PATROL)

if __name__ == "__main__":
    unittest.main()
