#pragma once
#include <cmath>
#include <cstdint>
#include <limits>
#include <algorithm>
namespace MobilePhysicsPolicy
{
struct StepPlan { std::uint32_t count{}; float remainder{}; bool valid{}; };
inline StepPlan Plan(float previous, float elapsed, float fixed, int cap)
{
    if (!std::isfinite(previous) || previous < 0.f ||
        !std::isfinite(elapsed) || elapsed < 0.f ||
        !std::isfinite(fixed) || fixed <= 0.f) return {};
    // Preserve ordinary float rounding. Use double for extreme quotients and
    // bound the result before converting it to an integer.
    const float sum = previous + elapsed;
    if (!std::isfinite(sum)) return {};
    if (sum < fixed) return {0, sum, true};
    const float ratio = sum / fixed;
    const bool ordinary = std::isfinite(ratio) && ratio < 16777216.f;
    const double whole = std::floor(ordinary ? double(ratio) : double(sum) / fixed);
    const double bounded = cap > 0 ? std::min(whole, double(cap)) : whole;
    if (bounded > double(std::numeric_limits<int>::max())) return {};
    const float remainder = ordinary ? std::max(0.f, sum - static_cast<float>(whole) * fixed) :
        static_cast<float>(std::fmod(double(sum), double(fixed)));
    return {static_cast<std::uint32_t>(bounded),
        remainder < fixed ? remainder : std::nextafter(fixed, 0.f), true};
}
inline std::uint32_t Estimate(std::uint32_t ms, float previous, float fixed)
{
    if (!std::isfinite(previous) || previous < 0.f ||
        !std::isfinite(fixed) || fixed <= 0.f) return 0;
    const double remaining = double(ms) - double(previous) * 1000.0;
    if (remaining <= 0.0) return 0;
    const float fixedMs = fixed * 1000.f;
    const float remainingMs = float(ms) - previous * 1000.f;
    const float ratio = remainingMs / fixedMs;
    const double steps = std::ceil(std::isfinite(ratio) && ratio < 16777216.f && fixedMs > 0.f ?
        double(std::max(0.f, ratio)) : remaining / (double(fixed) * 1000.0));
    return static_cast<std::uint32_t>(std::min(steps, double(std::numeric_limits<std::uint32_t>::max())));
}
inline bool ValidMagnitude(float value, float minimum)
{
    return std::isfinite(value) && value >= minimum;
}
inline bool Finite3(float x, float y, float z)
{
    return std::isfinite(x) && std::isfinite(y) && std::isfinite(z);
}
}
