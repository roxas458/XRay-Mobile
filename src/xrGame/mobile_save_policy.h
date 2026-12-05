#pragma once
#include <cstddef>
#include <cstdint>

namespace MobileSavePolicy
{
constexpr std::size_t HeaderBytes = 12;
constexpr std::uint32_t MaxMobileUnpackedBytes = 512u * 1024u * 1024u;
constexpr bool hasPayload(std::size_t length) noexcept { return length > HeaderBytes; }
constexpr bool validHeader(std::size_t length, std::uint32_t marker,
    std::uint32_t version, std::uint32_t minVersion, std::uint32_t unpacked,
    bool mobile) noexcept
{
    return hasPayload(length) && marker == 0xffffffffu && version >= minVersion
        && unpacked > 0 && (!mobile || unpacked <= MaxMobileUnpackedBytes);
}
}
