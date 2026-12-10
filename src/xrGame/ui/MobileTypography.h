#pragma once

#include "MobileTypographyPolicy.h"
#include "xrEngine/GameFont.h"
#include "xrUICore/Static/UIStatic.h"
#include "xrUICore/ui_base.h"
#include <cstdlib>

namespace MobileTypography
{
inline bool Enabled()
{
#if defined(XR_PLATFORM_ANDROID)
    const char* value = std::getenv("XRAY_NATIVE_MOBILE_UI");
    return value && value[0] == '1' && value[1] == '\0';
#else
    return false;
#endif
}

inline float LogicalHeight(CGameFont* font)
{
    if (!font) return 0.f;
    float height = font->CurrentHeight_();
    UI().ClientToScreenScaledHeight(height);
    return height;
}

// Only use an existing larger font in the same family. Unknown/mod fonts stay intact.
inline bool Promote(CUIStatic* label, float maxHeight)
{
    if (!Enabled() || !label) return false;
    auto* original = label->GetFont();
    if (!original) return false;
    auto& fonts = UI().Font();
    CGameFont* candidate = nullptr;
    if (original == fonts.pFontLetterica16Russian) candidate = fonts.pFontLetterica18Russian;
    else if (original == fonts.pFontLetterica18Russian) candidate = fonts.pFontLetterica25;
    else if (original == fonts.pFontGraffiti19Russian) candidate = fonts.pFontGraffiti22Russian;
    else if (original == fonts.pFontGraffiti22Russian) candidate = fonts.pFontGraffiti32Russian;
    if (!candidate || !MobileTypographyPolicy::CanPromote(LogicalHeight(original),
        LogicalHeight(candidate), maxHeight)) return false;
    label->SetFont(candidate);
    return true;
}

inline void AdaptPrompt(CUIStatic* label)
{
    if (!Enabled() || !label) return;
    Promote(label, 32.f);
    label->SetTextComplexMode(true);
    // Keep the original width, artwork and horizontal anchor.
    label->SetHeight(std::max(label->GetHeight(), 64.f));
    if (label->GetAlignment() == waNone)
    {
        auto pos = label->GetWndPos();
        pos.y = MobileTypographyPolicy::PromptTop(pos.y, label->GetHeight(), UI_BASE_HEIGHT);
        label->SetWndPos(pos);
    }
}

inline void AdaptDialogueBody(CUIStatic* label)
{
    if (!Enabled() || !label) return;
    Promote(label, 32.f);
    label->SetTextComplexMode(true);
    label->SetCutWordsMode(true);
}
}
