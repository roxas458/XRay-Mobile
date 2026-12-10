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
    // Preserve the usual float accumulator; use double only for the quotient
    // and remainder, avoiding an out-of-range conversion before capping.
    const float sum = previous + elapsed;
    if (!std::isfinite(sum)) return {};
    if (sum < fixed) return {0, sum, true};
    const double whole = std::floor(double(sum) / fixed);
    const double bounded = cap > 0 ? std::min(whole, double(cap)) : whole;
    if (bounded > double(std::numeric_limits<int>::max())) return {};
    const float remainder = static_cast<float>(std::fmod(double(sum), double(fixed)));
    return {static_cast<std::uint32_t>(bounded),
        remainder < fixed ? remainder : std::nextafter(fixed, 0.f), true};
}
inline std::uint32_t Estimate(std::uint32_t ms, float previous, float fixed)
{
    if (!std::isfinite(previous) || previous < 0.f ||
        !std::isfinite(fixed) || fixed <= 0.f) return 0;
    const double remaining = double(ms) - double(previous) * 1000.0;
    if (remaining <= 0.0) return 0;
    const double steps = std::ceil(remaining / (double(fixed) * 1000.0));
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
