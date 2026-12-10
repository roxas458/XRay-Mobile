#pragma once
#include <cmath>
#include <cstdint>

namespace MobileDirectTouch
{
constexpr std::uint32_t Tag = 0x58520000u;
constexpr std::uint32_t Mask = 0xfffffff0u;
constexpr int Units = 1000000;
enum Action { Begin, Move, Press, DragMove, Release, Tap, Cancel, WheelUp, WheelDown };
inline bool Valid(int context, int action, float x, float y)
{
    return context >= 1 && context <= 4 && action >= Begin && action <= WheelDown &&
        std::isfinite(x) && std::isfinite(y) && x >= 0.f && x <= 1.f && y >= 0.f && y <= 1.f;
}
inline bool IsTagged(std::uint32_t which) { return (which & Mask) == Tag; }
inline bool Held(int action) { return action == Press || action == DragMove || action == Tap; }
}
