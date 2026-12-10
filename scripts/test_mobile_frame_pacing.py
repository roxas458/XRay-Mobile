"""RC5.5 source policies and a standalone diagnostic-throttle unit test."""
from pathlib import Path
import subprocess
import tempfile
import unittest
ROOT = Path(__file__).resolve().parents[1]
class FramePacingTests(unittest.TestCase):
    def test_optimized_debug(self):
        s = (ROOT / "src/CMakeLists.txt").read_text(encoding="utf-8")
        self.assertIn("XRAY_ANDROID_OPTIMIZED_DEBUG", s)
        self.assertIn("add_compile_options($<$<CONFIG:Debug>:-O2>)", s)
    def test_fractional_pacing(self):
        s = (ROOT / "src/xrEngine/device.cpp").read_text(encoding="utf-8")
        self.assertIn("SDL_GetPerformanceCounter()", s)
        self.assertIn("1.0 / double(targetFps) - elapsed", s)
        self.assertIn("nanosleep(&delay, &delay)", s)
        self.assertIn("if (targetFps <= 0) targetFps = 60;", s)
    def test_trace_opt_in(self):
        s = (ROOT / "src/xrEngine/device.cpp").read_text(encoding="utf-8")
        self.assertIn("g_detailed_trace.load(std::memory_order_relaxed) &&", s)
        self.assertIn("strstr(Core.Params, \"-frametrace\")", s)
    def test_aggregated_timings(self):
        s = (ROOT / "src/xrEngine/device.cpp").read_text(encoding="utf-8")
        self.assertIn("ft::sample_frame(frameWorkEnd", s)
        self.assertIn("now - since < 5000", s)
        self.assertIn("update_max=%llums render_max=%llums wait_max=%llums", s)
    def test_path_validity(self):
        s = (ROOT / "src/xrGame/detail_path_manager.cpp").read_text(encoding="utf-8")
        self.assertIn("level_path.empty() || intermediate_index >= level_path.size()", s)
        self.assertIn("valid_vertex_id(level_path.front())", s)
        self.assertIn("m_last_patrol_point < m_path.size()", s)
        self.assertIn("if (!failed() && valid())", s)
    def test_path_warning_throttle(self):
        s = (ROOT / "src/xrGame/detail_path_manager.cpp").read_text(encoding="utf-8")
        self.assertIn("now - m_last_failure_log >= 5000", s)
        self.assertIn("m_failure_logged = true;", s)
    def test_hud_warning_throttle(self):
        s = (ROOT / "src/xrGame/HudItem.cpp").read_text(encoding="utf-8")
        self.assertIn("static thread_local MobileLogThrottle throttle", s)
        self.assertIn("throttle.allow(HudSection().c_str(), anim_name, Device.dwTimeGlobal)", s)
    def test_texture_native_formats(self):
        s = (ROOT / "src/Layers/xrRenderGL/glTexture.cpp").read_text(encoding="utf-8")
        self.assertIn("GL_NUM_COMPRESSED_TEXTURE_FORMATS", s)
        self.assertIn("GL_COMPRESSED_TEXTURE_FORMATS", s)
        # RC9.2 moved the format decision into the shared capability policy.
        self.assertIn("gli::is_compressed(texture.format()) && !s_force_cpu", s)
        self.assertIn("HW.MobileS3TC, HW.MobileCompressedFormats", s)
        self.assertIn("MobileGpuPolicy::NativeCompressed(internal_format, s3tc, formats)", s)
        policy = (ROOT / "src/Layers/xrRenderGL/MobileGpuPolicy.h").read_text(encoding="utf-8")
        self.assertIn("format >= 0x9270 && format <= 0x9279", policy)
        self.assertIn("s3tc && format >= 0x83F0 && format <= 0x83F3", policy)
        self.assertIn("std::binary_search(formats.begin(), formats.end(), format)", policy)
        self.assertIn("s_force_cpu || !native_compressed", s)
        self.assertIn("missing_texture_log.allow", s)
        self.assertNotIn("s_force_cpu || !s_has_s3tc", s)
    def test_lua_probe_syntax(self):
        s = (ROOT / "src/xrScriptEngine/script_engine.cpp").read_text(encoding="utf-8")
        self.assertIn("xr_sprintf(probe_chunk, \"return %s\", expr)", s)
        self.assertIn("luaL_loadstring(lua(), probe_chunk)", s)
        self.assertNotIn("luaL_loadstring(lua(), expr)", s)
    def test_lua_trace_opt_in(self):
        s = (ROOT / "src/xrScriptEngine/script_engine.cpp").read_text(encoding="utf-8")
        self.assertIn("strstr(Core.Params, \"-luatrace\")", s)
        self.assertIn("m_profiler->IsActive()", s)
        self.assertIn("CScriptProfilerType::Hook", s)
    def test_coroutine_hook_policy(self):
        s = (ROOT / "src/xrScriptEngine/script_thread.cpp").read_text(encoding="utf-8")
        self.assertIn("lua_gethook(engineLua) == CScriptEngine::lua_hook_call", s)
    def test_touch_redraw(self):
        s = (ROOT / "android/app/src/main/java/org/openxray/TouchOverlayView.java").read_text(encoding="utf-8")
        self.assertIn("boolean redrawHud = false;", s)
        self.assertIn("if (redrawHud) postInvalidateOnAnimation();", s)
        self.assertIn("oldX != mJoyThumbX || oldY != mJoyThumbY", s)
    def test_launcher_defaults(self):
        s = (ROOT / "android/app/src/main/java/org/openxray/LauncherActivity.java").read_text(encoding="utf-8")
        self.assertIn("mPrefs.getString(\"performance_profile\", \"smooth\")", s)
        self.assertIn("recommended for stable FPS", s)
    def test_throttle_behavior(self):
        with tempfile.TemporaryDirectory() as td:
            exe = Path(td) / "throttle_test"
            subprocess.run(["c++", "-std=c++17", "-Wall", "-Wextra", "-Werror", "-I", str(ROOT / "src"), str(ROOT / "scripts/tests/MobileLogThrottleTest.cpp"), "-o", str(exe)], check=True)
            subprocess.run([str(exe)], check=True)
if __name__ == "__main__":
    unittest.main()
