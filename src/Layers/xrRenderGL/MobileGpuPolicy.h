#pragma once
#include <algorithm>
#include <cmath>
#include <cstddef>
#include <vector>
namespace MobileGpuPolicy
{
inline bool ValidFormatCount(int count) { return count > 0 && count <= 4096; }
inline void NormalizeFormats(std::vector<int>& formats)
{
    std::sort(formats.begin(), formats.end());
    formats.erase(std::unique(formats.begin(), formats.end()), formats.end());
}
inline bool NativeCompressed(int format, bool s3tc, const std::vector<int>& formats)
{
    return (format >= 0x9270 && format <= 0x9279) ||
        (s3tc && format >= 0x83F0 && format <= 0x83F3) ||
        std::binary_search(formats.begin(), formats.end(), format);
}
inline float Anisotropy(float requested, float maximum)
{
    if (!std::isfinite(maximum) || maximum < 1.f) maximum = 1.f;
    if (!std::isfinite(requested)) requested = 1.f;
    return std::max(1.f, std::min(requested, maximum));
}
inline bool ValidRange(std::size_t offset, std::size_t length, std::size_t capacity)
{
    return offset <= capacity && length <= capacity - offset;
}
}
