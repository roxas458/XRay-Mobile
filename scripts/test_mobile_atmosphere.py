"""RC6.6 source regressions; no GPU or native simulation."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def source(path):
    return (ROOT / path).read_text(encoding="utf-8")
ENV = source("src/xrEngine/Environment.cpp")
MIX = source("src/xrEngine/Environment_misc.cpp")
BOLT = source("src/xrEngine/thunderbolt.cpp")
RAIN = source("src/Layers/xrRender/dxRainRender.cpp")

class AtmosphereSourceTests(unittest.TestCase):
    def test_time_wrap(self):
        self.assertIn("std::fmod(tm, DAY_LENGTH)", ENV)
        self.assertIn("!std::isfinite(tm)", ENV)
    def test_sun_uses_game_clock(self):
        self.assertIn("calculate_dynamic_sun_dir(parent.GetGameTime(), sun_azimuth)", MIX)
    def test_weather_effect_boundary(self):
        self.assertIn("remaining_weight > EPS ?", ENV)
        self.assertIn("lead_in + rewind_tm >= DAY_LENGTH", ENV)
        self.assertNotIn("rewind_tm / (Current[1]->exec_time - fGameTime)", ENV)
    def test_weather_descriptor_validation(self):
        self.assertLess(ENV.index("it->second.size() < 4"), ENV.index("const float current_weight = TimeWeight"))
    def test_thunderbolt_duration_and_period(self):
        self.assertIn("std::isfinite(currentEnv.bolt_duration)", BOLT)
        self.assertIn("std::isfinite(currentEnv.bolt_period)", BOLT)
    def test_finished_flash_not_sampled(self):
        self.assertLess(BOLT.index("if (current_time >= life_time)"), BOLT.index("CalculateRGB(progress"))
        self.assertIn("clampr(current_time / life_time, 0.f, 1.f)", BOLT)
    def test_dry_weather_clears_rain(self):
        self.assertIn("owner.items.clear()", RAIN)
        self.assertIn("owner.p_free(owner.particle_active)", RAIN)
    def test_no_splash_for_miss(self):
        self.assertIn("one.dwTime_Hit <= one.dwTime_Life", RAIN)
        self.assertIn("one.dwTime_Life != 0", RAIN)

if __name__ == "__main__":
    unittest.main()
