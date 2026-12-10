#pragma once
#include <cstddef>
#include <cstdint>
#include <limits>
#include <algorithm>
namespace MobileResourcePolicy
{
inline bool RgbaBytes(std::uint32_t width, std::uint32_t height, std::size_t& bytes)
{
    bytes = 0;
    if (!width || !height || std::size_t(width) > std::numeric_limits<std::size_t>::max() / 4 / height)
        return false;
    bytes = std::size_t(width) * height * 4;
    return true;
}
inline std::uint32_t SaturatingAdd(std::uint32_t a, std::uint32_t b)
{
    return b > std::numeric_limits<std::uint32_t>::max() - a ?
        std::numeric_limits<std::uint32_t>::max() : a + b;
}
inline std::size_t PixelIndex(std::uint32_t x, std::uint32_t y, std::size_t stride)
{
    return std::size_t(y) * stride + x;
}
inline bool ReleaseVideoScratch(std::size_t capacityBytes)
{
    return capacityBytes > 4u * 1024u * 1024u;
}
}
