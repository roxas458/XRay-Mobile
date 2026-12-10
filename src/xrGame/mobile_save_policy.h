#pragma once
#include <cstddef>
#include <cstdint>
#include <cstring>

namespace MobileSavePolicy
{
constexpr std::size_t HeaderBytes = 12;
constexpr std::uint32_t MaxMobileUnpackedBytes = 512u * 1024u * 1024u;
// The outer save chunks are written uncompressed by the A-Life serializers.
// Read little-endian lengths without alignment assumptions or IReader assertions.
struct View { const std::uint8_t* data{}; std::size_t size{}; };
inline std::uint32_t Read32(const std::uint8_t* p) noexcept
{
    return std::uint32_t(p[0]) | (std::uint32_t(p[1]) << 8) |
        (std::uint32_t(p[2]) << 16) | (std::uint32_t(p[3]) << 24);
}
inline std::uint16_t Read16(const std::uint8_t* p) noexcept
{
    return std::uint16_t(p[0]) | (std::uint16_t(p[1]) << 8);
}
inline bool FindChunk(View input, std::uint32_t id, View& result) noexcept
{
    result = {};
    if (!input.data) return false;
    std::size_t offset = 0;
    while (offset < input.size)
    {
        if (input.size - offset < 8) return false;
        const auto type = Read32(input.data + offset);
        const auto length = Read32(input.data + offset + 4);
        offset += 8;
        if (length > input.size - offset) return false;
        if (type == id)
        {
            if (result.data) return false;
            result = {input.data + offset, length};
        }
        offset += length;
    }
    return result.data != nullptr;
}
inline bool ObjectPackets(View input, std::size_t packetCapacity, std::uint16_t spawnId,
    std::uint16_t updateId, bool all) noexcept
{
    if (!input.data || input.size < 4) return false;
    const auto count = Read32(input.data);
    if (!count || count > (input.size - 4) / 8) return false;
    std::size_t offset = 4;
    for (std::uint32_t i = 0; i < (all ? count : 1u); ++i)
    {
        for (unsigned kind = 0; kind < 2; ++kind)
        {
            if (input.size - offset < 2) return false;
            const auto length = Read16(input.data + offset);
            offset += 2;
            if (length < 2 || length > packetCapacity || length > input.size - offset)
                return false;
            const auto* packet = input.data + offset;
            if (Read16(packet) != (kind == 0 ? spawnId : updateId)) return false;
            if (kind == 0)
            {
                const auto* end = static_cast<const std::uint8_t*>(std::memchr(packet + 2, 0, length - 2));
                if (!end || end == packet + 2 || end - (packet + 2) >= 64) return false;
            }
            offset += length;
        }
    }
    return !all || offset == input.size;
}
inline bool Structure(View input, std::uint32_t version, std::size_t guidBytes,
    std::size_t packetCapacity, std::uint16_t spawnId, std::uint16_t updateId,
    bool allObjects) noexcept
{
    View header, time, spawn, objects, registry, spawnInfo, spawnUpdates;
    if (!FindChunk(input, 0, header) || header.size < 4 || Read32(header.data) < version ||
        !FindChunk(input, 5, time) || time.size < 16 ||
        !FindChunk(input, 1, spawn) || !FindChunk(spawn, 0, spawnInfo) ||
        !FindChunk(spawn, 1, spawnUpdates) ||
        !FindChunk(input, 2, objects) || !FindChunk(input, 9, registry) || !registry.size)
        return false;
    const auto* end = static_cast<const std::uint8_t*>(std::memchr(spawnInfo.data, 0, spawnInfo.size));
    if (!end || end == spawnInfo.data ||
        guidBytes > spawnInfo.size - std::size_t(end - spawnInfo.data) - 1)
        return false;
    return ObjectPackets(objects, packetCapacity, spawnId, updateId, allObjects);
}
constexpr bool hasPayload(std::size_t length) noexcept { return length > HeaderBytes; }
constexpr bool validHeader(std::size_t length, std::uint32_t marker,
    std::uint32_t version, std::uint32_t minVersion, std::uint32_t unpacked,
    bool mobile) noexcept
{
    return hasPayload(length) && marker == 0xffffffffu && version >= minVersion
        && unpacked > 0 && (!mobile || unpacked <= MaxMobileUnpackedBytes);
}
}
