import unittest
import re
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def read(path): return (ROOT / path).read_text(encoding="utf-8")
class MobileTypographyTests(unittest.TestCase):
    def test_preference_before_sdl(self):
        activity = read("android/app/src/main/java/org/openxray/OpenXRayActivity.java")
        self.assertIn('getBooleanExtra("extra_native_mobile_experience", false)', activity)
        self.assertLess(activity.index('Os.setenv("XRAY_NATIVE_MOBILE_UI"'), activity.index("super.onCreate(savedInstanceState)"))
        self.assertIn('Os.unsetenv("XRAY_NATIVE_MOBILE_UI")', activity)
    def test_platform_and_mode(self):
        h = read("src/xrGame/ui/MobileTypography.h")
        self.assertIn("defined(XR_PLATFORM_ANDROID)", h)
        self.assertIn('std::getenv("XRAY_NATIVE_MOBILE_UI")', h)
        self.assertIn("if (!Enabled() || !label) return;", h)
    def test_font_promotion_bounded(self):
        h = read("src/xrGame/ui/MobileTypography.h")
        self.assertIn("MobileTypographyPolicy::CanPromote", h)
        self.assertIn("label->SetFont(candidate);", h)
        self.assertIn("CGameFont* candidate = nullptr;", h)
    def test_prompt(self):
        self.assertIn("MobileTypography::AdaptPrompt(UIStaticQuickHelp);", read("src/xrGame/ui/UIMainIngameWnd.cpp"))
        h = read("src/xrGame/ui/MobileTypography.h")
        self.assertIn("MobileTypographyPolicy::PromptTop", h)
        self.assertIn("label->GetAlignment() == waNone", h)
    def test_dialogue(self):
        cpp = read("src/xrGame/ui/UITalkDialogWnd.cpp")
        self.assertEqual(cpp.count("MobileTypography::AdaptDialogueBody(m_text);"), 2)
        self.assertIn("m_text->SetHeight(MobileTypographyPolicy::QuestionHeight", cpp)
        self.assertIn("m_text->AdjustHeightToText();", cpp)
    def test_metadata(self):
        g = read("android/app/build.gradle")
        code = re.search(r"\bversionCode\s+(\d+)", g)
        self.assertIsNotNone(code)
        self.assertGreaterEqual(int(code.group(1)), 49)
if __name__ == "__main__": unittest.main()
