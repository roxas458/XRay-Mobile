#pragma once
#include <cstdio>
#include <cstdlib>
#include <string>
#include <unistd.h>
#include <cstddef>

namespace MobileAtomicSave
{
// POSIX, same-directory replacement. Never unlink the destination before rename.
// File contents are flushed and synchronized before committing; directory
// durability after sudden power loss depends on the filesystem.
inline bool Write(const char* target, const void* header, std::size_t headerBytes,
    const void* payload, std::size_t payloadBytes)
{
    if (!target || !*target || !header || !headerBytes || !payload || !payloadBytes)
        return false;
    std::string temporary = std::string(target) + ".tmp-XXXXXX";
    const int fd = ::mkstemp(temporary.data());
    if (fd < 0) return false;
    std::FILE* file = ::fdopen(fd, "wb");
    if (!file)
    {
        ::close(fd);
        ::unlink(temporary.c_str());
        return false;
    }
    bool ok = std::fwrite(header, 1, headerBytes, file) == headerBytes &&
        std::fwrite(payload, 1, payloadBytes, file) == payloadBytes &&
        std::fflush(file) == 0 && ::fsync(fd) == 0;
    if (std::fclose(file) != 0) ok = false;
    if (ok) ok = std::rename(temporary.c_str(), target) == 0;
    if (!ok) ::unlink(temporary.c_str());
    return ok;
}
}
