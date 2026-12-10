"""RC6.8 source checks, not ODE or device tests."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def source(path):
    return (ROOT / path).read_text(encoding="utf-8")
INTERP = source("src/xrPhysics/PHInterpolation.cpp")
SHELL = source("src/xrPhysics/PhysicsShellAnimator.cpp")
WORLD = source("src/xrPhysics/PHWorld.cpp")
ANIM = source("src/xrGame/animation_movement_controller.cpp")
MOVE = source("src/xrGame/movement_manager_physic.cpp")

class PhysicsAnimationSourceTests(unittest.TestCase):
    def test_initialized_history(self):
        ctor = INTERP.split("CPHInterpolation::CPHInterpolation()", 1)[1].split("::SetBody", 1)[0]
        self.assertIn("qPositions.fill_in", ctor)
        self.assertIn("qRotations.fill_in", ctor)
    def test_scalar_position_read(self):
        self.assertIn("out.set(pos[0], pos[1], pos[2])", INTERP)
        self.assertNotIn("(const Fvector*)pos", INTERP)
    def test_quaternion_validation(self):
        self.assertIn("length_squared <= EPS_S * EPS_S", INTERP)
        self.assertIn("candidate.normalize()", INTERP)
    def test_latest_valid_samples(self):
        self.assertEqual(INTERP.count("p = qPositions[1];"), 2)
        self.assertEqual(INTERP.count("fQ = qRotations[1];"), 2)
    def test_safe_interpolation_weight(self):
        self.assertIn("!ph_world || !_valid(fixed_step)", INTERP)
        self.assertEqual(INTERP.count("const float t = interpolation_weight();"), 2)
    def test_joint_erase_order(self):
        self.assertIn("i = m_pPhysicsShell->get_JointsNumber(); i > 0; --i", SHELL)
        self.assertIn("DeleteJoint(i - 1)", SHELL)
    def test_physics_timing_guards(self):
        self.assertIn("!_valid(s) || s <= EPS_S", WORLD)
        self.assertIn("!_valid(step) || step < 0.f", WORLD)
    def test_animation_delta(self):
        self.assertLess(ANIM.index("!_valid(dt) || dt <= EPS_S"), ANIM.index("blend_linear_speed = l / dt"))
        self.assertIn("blend_angular_speed = a / dt", ANIM)
    def test_npc_movement_delta(self):
        self.assertIn("!_valid(time_delta) || time_delta < EPS", MOVE)

if __name__ == "__main__":
    unittest.main()
