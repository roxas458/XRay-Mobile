#pragma once

#include "MobileTypography.h"
#include <algorithm>
#include <cmath>

namespace MobileResponsive
{
inline float Shift(float lo, float hi, float extent, float margin)
{
    if (!std::isfinite(lo) || !std::isfinite(hi) || !std::isfinite(extent) ||
        hi < lo || extent <= 2.f * margin || hi - lo > extent - 2.f * margin)
        return 0.f;
    if (lo < margin) return margin - lo;
    if (hi > extent - margin) return extent - margin - hi;
    return 0.f;
}

inline bool Movable(const CUIWindow& w)
{
    return w.GetAlignment() == waNone || w.GetAlignment() == waCenter;
}

inline void Fit(CUIWindow* w, float margin = 10.f)
{
    if (!MobileTypography::Enabled() || !w || !Movable(*w)) return;
    Frect rect;
    w->GetAbsoluteRect(rect);
    w->MoveWndDelta(Shift(rect.x1, rect.x2, UI_BASE_WIDTH, margin),
        Shift(rect.y1, rect.y2, UI_BASE_HEIGHT, margin));
}

// Move the two minimap roots together, keeping their child geometry and map clipping intact.
inline void FitPair(CUIWindow& a, CUIWindow& b)
{
    if (!MobileTypography::Enabled() || !Movable(a) || !Movable(b)) return;
    Frect ar, br;
    a.GetAbsoluteRect(ar); b.GetAbsoluteRect(br);
    const float dx = Shift(std::min(ar.x1, br.x1), std::max(ar.x2, br.x2), UI_BASE_WIDTH, 10.f);
    const float dy = Shift(std::min(ar.y1, br.y1), std::max(ar.y2, br.y2), UI_BASE_HEIGHT, 10.f);
    a.MoveWndDelta(dx, dy); b.MoveWndDelta(dx, dy);
}

// Enlarge small close/exit controls only when the parent has room, preserving their anchor.
inline void FitClose(CUIWindow* w)
{
    if (!MobileTypography::Enabled() || !w || w->GetAlignment() != waNone) return;
    const auto* parent = w->GetParent();
    if (!parent || parent->GetWidth() <= 0.f || parent->GetHeight() <= 0.f) return;
    const auto p = w->GetWndPos();
    if (p.x < 0.f || p.y < 0.f || p.x >= parent->GetWidth() || p.y >= parent->GetHeight()) return;
    const float width = std::min(std::max(w->GetWidth(), 42.f), parent->GetWidth() - p.x);
    const float height = std::min(std::max(w->GetHeight(), 30.f), parent->GetHeight() - p.y);
    // Never shrink original custom controls.
    w->SetWndSize(Fvector2().set(std::max(width, w->GetWidth()), std::max(height, w->GetHeight())));
    Fit(w, 6.f);
}
}
