#pragma once
#include <cstddef>
#include <limits>
#include <string_view>
#include <cstdint>
#include <cmath>

namespace MobileLuaPolicy
{
// Preserve all valid nonnegative budgets. Invalid settings fall back to the existing 2 ms default.
inline std::uint64_t budgetTicks(float milliseconds, std::uint64_t frequency) noexcept
{
    if (!std::isfinite(milliseconds) || milliseconds < 0.f) milliseconds = 2.f;
    const long double ticks = static_cast<long double>(milliseconds) * frequency / 1000.L;
    const auto maximum = std::numeric_limits<std::uint64_t>::max();
    if (ticks >= static_cast<long double>(maximum)) return maximum;
    return static_cast<std::uint64_t>(ticks);
}

constexpr bool cacheable(std::size_t length, std::size_t capacity) noexcept
{
    return length > 0 && length < capacity;
}

constexpr bool combinedSize(std::size_t prefix, std::size_t body, std::size_t& total) noexcept
{
    // Reserve room for a trailing byte even for an empty Lua source.
    if (prefix == std::numeric_limits<std::size_t>::max() ||
        body > std::numeric_limits<std::size_t>::max() - prefix - 1) return false;
    total = prefix + body;
    return true;
}

constexpr bool callbackFits(std::string_view name, std::size_t capacity) noexcept
{
    if (name.empty() || name.front() == '.' || name.back() == '.') return false;
    const auto dot = name.rfind('.');
    const auto ns = dot == std::string_view::npos ? std::string_view{} : name.substr(0, dot);
    const auto fn = dot == std::string_view::npos ? name : name.substr(dot + 1);
    if (ns.size() >= capacity || fn.size() >= capacity) return false;
    for (std::size_t i = 1; i < name.size(); ++i)
        if (name[i] == '.' && name[i - 1] == '.') return false;
    return true;
}

constexpr bool namespaceFits(std::string_view name, std::size_t nameCapacity,
    std::size_t openCapacity, std::size_t closeCapacity) noexcept
{
    if (name.empty() || name.size() >= nameCapacity ||
        name.front() == '.' || name.back() == '.') return false;
    std::size_t dots = 0;
    bool previousDot = false;
    for (char c : name)
    {
        if (c == '.')
        {
            if (previousDot) return false;
            ++dots;
        }
        previousDot = c == '.';
    }
    // Generated prefix replaces dots with braces and assignments.
    return name.size() + dots + 1 < openCapacity && dots < closeCapacity;
}
}
