#include "stdafx.h"
#include "stream_reader.h"
#include "xrCore/_std_extensions.h"

#if defined(XR_PLATFORM_POSIX)
#include <sys/mman.h>
#endif

#if defined(XR_PLATFORM_WINDOWS)
void CStreamReader::construct(const HANDLE& file_mapping_handle, const size_t& start_offset, const size_t& file_size,
    const size_t& archive_size, const size_t& window_size)
{
    m_file_mapping_handle = file_mapping_handle;
    m_start_offset = start_offset;
    m_file_size = file_size;
    m_archive_size = archive_size;
    m_window_size = std::max(window_size, static_cast<size_t>(FS.dwAllocGranularity));

    map(0);
}
#elif defined(XR_PLATFORM_POSIX)
void CStreamReader::construct(int file_mapping_handle, const size_t& start_offset, const size_t& file_size,
    const size_t& archive_size, const size_t& window_size)
{
    m_file_mapping_handle = file_mapping_handle;
    m_start_offset = start_offset;
    m_file_size = file_size;
    m_archive_size = archive_size;
    m_window_size = std::max(window_size, static_cast<size_t>(FS.dwAllocGranularity));

    map(0);
}
#else
#   error Select or add implementation for your platform
#endif

void CStreamReader::destroy() { unmap(); }
void CStreamReader::map(const size_t& new_offset)
{
    R_ASSERT(new_offset <= m_file_size);
    R_ASSERT(m_start_offset <= m_archive_size && m_file_size <= m_archive_size - m_start_offset);
    m_current_offset_from_start = new_offset;
    m_current_window_size = 0;
    m_start_pointer = m_current_pointer = &m_empty;
    // EOF has a valid logical position, but no mapping is needed.
    if (new_offset == m_file_size)
        return;

    const size_t granularity = FS.dwAllocGranularity;
    R_ASSERT(granularity);
    const size_t absolute = m_start_offset + new_offset;
    const size_t start = absolute / granularity * granularity;
    const size_t prefix = absolute - start;
    const size_t readable = std::min(m_window_size, m_file_size - new_offset);
    m_mapped_size = prefix + readable;
#if defined(XR_PLATFORM_WINDOWS)
    m_current_map_view_of_file = static_cast<u8*>(MapViewOfFile(m_file_mapping_handle,
        FILE_MAP_READ, static_cast<DWORD>(u64(start) >> 32), static_cast<DWORD>(start), m_mapped_size));
    R_ASSERT2(m_current_map_view_of_file, "Cannot map stream window");
#elif defined(XR_PLATFORM_POSIX)
    m_current_map_view_of_file = static_cast<u8*>(::mmap(nullptr, m_mapped_size, PROT_READ,
        MAP_SHARED, m_file_mapping_handle, start));
    R_ASSERT2(m_current_map_view_of_file != MAP_FAILED, "Cannot map stream window");
#else
#   error Select or add implementation for your platform
#endif
    m_current_window_size = readable;
    m_start_pointer = m_current_pointer = m_current_map_view_of_file + prefix;
}

void CStreamReader::advance(intptr_t offset)
{
    const size_t current = tell();
    if (offset < 0)
    {
        const size_t distance = static_cast<size_t>(-(offset + 1)) + 1;
        R_ASSERT(distance <= current);
        seek(current - distance);
    }
    else
    {
        const size_t distance = static_cast<size_t>(offset);
        R_ASSERT(distance <= m_file_size - current);
        seek(current + distance);
    }
}

void CStreamReader::r(void* _buffer, size_t buffer_size)
{
    R_ASSERT(buffer_size <= m_file_size - tell());
    u8* buffer = static_cast<u8*>(_buffer);
    while (buffer_size)
    {
        const size_t available = m_current_window_size - static_cast<size_t>(m_current_pointer - m_start_pointer);
        if (!available)
        {
            remap(tell());
            continue;
        }
        const size_t count = std::min(available, buffer_size);
        memcpy(buffer, m_current_pointer, count);
        m_current_pointer += count;
        buffer += count;
        buffer_size -= count;
    }
}

CStreamReader* CStreamReader::open_chunk(const size_t& chunk_id)
{
    bool compressed;
    const auto size = find_chunk(chunk_id, &compressed);
    if (!size)
        return nullptr;

    R_ASSERT2(!compressed, "cannot use CStreamReader on compressed chunks");
    CStreamReader* result = xr_new<CStreamReader>();
    result->construct(file_mapping_handle(), m_start_offset + tell(), size, m_archive_size, m_window_size);
    return (result);
}

#include "FS_impl.h"
u32 CStreamReader::find_chunk(u32 ID, bool* bCompressed) { return inherited::find_chunk(ID, bCompressed); }
void CStreamReader::r_stringZ(shared_str& dest)
{
    xr_string value;
    while (elapsed() > 0)
    {
        const size_t available = m_current_window_size - static_cast<size_t>(m_current_pointer - m_start_pointer);
        if (!available)
        {
            remap(tell());
            continue;
        }
        const auto* end = static_cast<const u8*>(memchr(m_current_pointer, 0, available));
        const size_t count = end ? static_cast<size_t>(end - m_current_pointer) : available;
        R_ASSERT2(value.size() + count < 4096, "Stream string exceeds maximum length");
        if (end && value.empty())
        {
            dest = reinterpret_cast<const char*>(m_current_pointer);
            m_current_pointer += count + 1;
            return;
        }
        value.append(reinterpret_cast<const char*>(m_current_pointer), count);
        m_current_pointer += count;
        if (end)
        {
            ++m_current_pointer;
            dest = value.c_str();
            return;
        }
    }
    R_ASSERT2(false, "Unterminated stream string");
}
