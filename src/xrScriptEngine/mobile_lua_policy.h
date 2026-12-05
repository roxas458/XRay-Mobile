#pragma once
#include <cstddef>
#include <limits>
#include <string_view>

namespace MobileLuaPolicy
{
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
