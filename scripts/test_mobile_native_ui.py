"""RC6.4 source regression checks; rendering and JNI need device validation."""
from pathlib import Path
import unittest
ROOT = Path(__file__).resolve().parents[1]
class NativeUiCompatibilityTests(unittest.TestCase):
    def test_empty_outfit(self):
        s = (ROOT / "src/xrGame/ui/UIActorMenuInventory.cpp").read_text(encoding="utf-8")
        self.assertIn("slot_idx == OUTFIT_SLOT && ShadowOfChernobylMode && m_currMenuMode == mmInventory", s)
        self.assertIn("outfit->SetItem(nullptr);", s)
    def test_original_silhouette(self):
        s = (ROOT / "res/soc/gamedata/config/ui/styles_/ui_style_cs/textures_descr/ui_icons_npc.xml").read_text(encoding="utf-8")
        self.assertIn("id=\"npc_icon_without_outfit\"", s)
    def test_outfit_icon(self):
        s = (ROOT / "src/xrGame/ui/UIOutfitSlot.cpp").read_text(encoding="utf-8")
        self.assertIn("CUITextureMaster::ItemExist(icon)", s)
        self.assertIn("CUITextureMaster::ItemExist(m_default_outfit)", s)
        self.assertIn("m_background->InitTexture(m_default_outfit.c_str());", s)
        self.assertIn("m_background->TextureOff();", s)
    def test_armor_visibility(self):
        s = (ROOT / "src/xrGame/ui/UIHudStatesWnd.cpp").read_text(encoding="utf-8")
        self.assertIn("CCustomOutfit* outfit = actor->GetOutfit();", s)
        self.assertIn("m_static_armor->Show(true);", s)
        self.assertIn("m_ui_armor_bar->SetProgressPos(outfit->GetCondition() * 100.0f);", s)
        self.assertIn("m_ui_armor_bar->Show(false);", s)
    def test_single_dialog_update(self):
        s = (ROOT / "src/xrGame/UIDialogHolder.cpp").read_text(encoding="utf-8")
        self.assertIn("const bool top_updated = wnd && wnd->IsEnabled();", s)
        self.assertIn("(!top_updated || (*it).wnd != wnd)", s)
    def test_native_ui_state(self):
        s = (ROOT / "src/xrGame/GamePersistent.cpp").read_text(encoding="utf-8")
        self.assertIn("SDL_AndroidGetJNIEnv()", s)
        self.assertIn("SDL_AndroidGetActivity()", s)
        self.assertIn("onNativeTouchContextChanged\", \"(I)V\"", s)
        self.assertIn("game_ui && game_ui->TopInputReceiver()", s)
        self.assertIn("m_pMainMenu && m_pMainMenu->IsActive()", s)
        self.assertIn("env->DeleteLocalRef(activity);", s)
    def test_android_ui_thread(self):
        s = (ROOT / "android/app/src/main/java/org/openxray/OpenXRayActivity.java").read_text(encoding="utf-8")
        self.assertIn("public void onNativeMenuModeChanged(boolean menu)", s)
        self.assertIn("runOnUiThread(() -> {", s)
        # Context-aware input replaced the old boolean-only menu callback.
        self.assertIn("onNativeTouchContextChanged(menu ? TouchMath.CONTEXT_DIALOG : TouchMath.CONTEXT_GAME);", s)
        callback = s.split("public void onNativeTouchContextChanged(int context)", 1)[1].split("private final android.os.Handler", 1)[0]
        self.assertIn("runOnUiThread(() -> {", callback)
        self.assertIn("if (isFinishing() || isDestroyed()) return;", callback)
        self.assertIn("mNativeTouchContext = TouchMath.context(context);", callback)
        self.assertIn("if (mTouchOverlay != null) mTouchOverlay.setNativeContext(mNativeTouchContext);", callback)
        overlay = (ROOT / "android/app/src/main/java/org/openxray/TouchOverlayView.java").read_text(encoding="utf-8")
        self.assertIn("if (mMenuMode != menu) setMenuMode(menu);", overlay)
        self.assertIn("if (mNativeTouchContext != null) mTouchOverlay.setNativeContext(mNativeTouchContext);", s)
    def test_missing_main_menu_dialog_preserves_ids(self):
        src = (ROOT / "src/xrGame/MainMenu.cpp").read_text(encoding="utf-8")
        ctor = src.split("CMainMenu::CMainMenu()", 1)[1].split("CMainMenu::~CMainMenu()", 1)[0]
        self.assertIn("m_pMB_ErrDlgs.resize(ErrMax, nullptr);", ctor)
        self.assertIn("static_assert(sizeof(ErrMsgBoxTemplate) / sizeof(ErrMsgBoxTemplate[0]) == ErrMax);", ctor)
        self.assertIn("m_pMB_ErrDlgs[index] = msgBox;", ctor)
        self.assertNotIn("m_pMB_ErrDlgs.pop_back()", ctor)
        self.assertLess(ctor.index("if (!msgBox->InitMessageBox(name))"), ctor.index("m_pMB_ErrDlgs[index] = msgBox;"))
        self.assertIn("if (downloadMsg)", ctor)
        self.assertIn("index < m_pMB_ErrDlgs.size() && m_pMB_ErrDlgs[index]", src)
        for dialog in ("NoNewPatch", "SessionTerminate", "LoadingError"):
            self.assertIn("if (auto* dialog = m_pMB_ErrDlgs[" + dialog + "])", src)
    def test_manual_fallback(self):
        s = (ROOT / "android/app/src/main/java/org/openxray/TouchOverlayView.java").read_text(encoding="utf-8")
        self.assertIn("setMenuMode(!mMenuMode);", s)
        self.assertIn("public void reloadLayout() {", s)
        self.assertIn("releaseAllInputs();", s)
if __name__ == "__main__":
    unittest.main()
