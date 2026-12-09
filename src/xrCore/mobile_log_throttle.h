#pragma once
#include <array>
#include <cstdint>

// Bounded, allocation-free diagnostic rate limiter; not a resource cache.
// Call from a single thread (or use one thread_local instance per thread).
class MobileLogThrottle
{
    struct Entry { std::uint64_t key = 0; std::uint32_t time = 0; bool used = false; };
    std::array<Entry, 256> entries{};
    static std::uint64_t hash(std::uint64_t h, const char* text)
    {
        if (text)
            while (*text) { h ^= static_cast<unsigned char>(*text++); h *= 1099511628211ULL; }
        return (h ^ 255u) * 1099511628211ULL;
    }
public:
    bool allow(const char* section, const char* name, std::uint32_t now, std::uint32_t interval = 30000)
    {
        const auto key = hash(hash(14695981039346656037ULL, section), name);
        auto& e = entries[key % entries.size()];
        if (e.used && e.key == key && std::uint32_t(now - e.time) < interval)
            return false;
        e = {key, now, true};
        return true;
    }
};
