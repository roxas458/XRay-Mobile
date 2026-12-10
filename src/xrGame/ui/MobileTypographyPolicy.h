#pragma once

#include <algorithm>
#include <cmath>

namespace MobileTypographyPolicy
{
// All dimensions are in the engine's logical UI coordinates, not Android dp.
inline bool CanPromote(float original, float candidate, float limit)
{
    return std::isfinite(original) && std::isfinite(candidate) && std::isfinite(limit) &&
        original > 0.f && candidate > original && candidate <= original * 1.65f &&
        candidate <= limit;
}

inline float QuestionHeight(float original)
{
    return std::isfinite(original) ? std::max(original, 34.f) : 34.f;
}

inline float PromptTop(float originalTop, float boxHeight, float viewportHeight)
{
    if (!std::isfinite(originalTop) || !std::isfinite(boxHeight) ||
        !std::isfinite(viewportHeight) || boxHeight < 0.f || viewportHeight <= 0.f)
        return originalTop;
    // Keep an extra bottom reserve for touch controls without moving an already higher prompt.
    return std::max(0.f, std::min(originalTop, viewportHeight * 0.88f - boxHeight));
}
}
