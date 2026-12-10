#include "stdafx.h"

#include "SoundRender_Core.h"
#include "SoundRender_Source.h"

#include <vorbis/vorbisfile.h>

CSoundRender_Source::~CSoundRender_Source() { unload(); }

namespace
{
bool ov_can_continue_read(long res)
{
    switch (res)
    {
    case 0:
        return false;
    // info
    case OV_HOLE:
        Msg("Vorbisfile encoutered missing or corrupt data in the bitstream. Recovery is normally automatic and this "
            "return code is for informational purposes only.");
        return true;
    case OV_EBADLINK:
        Msg("The given link exists in the Vorbis data stream, but is not decipherable due to garbage or corruption.");
        return true;
    // error
    case OV_FALSE: Msg("Not true, or no data available"); return false;
    case OV_EREAD: Msg("Read error while fetching compressed data for decode"); return false;
    case OV_EFAULT: Msg("Internal inconsistency in decode state. Continuing is likely not possible."); return false;
    case OV_EIMPL: Msg("Feature not implemented"); return false;
    case OV_EINVAL:
        Msg("Either an invalid argument, or incompletely initialized argument passed to libvorbisfile call");
        return false;
    case OV_ENOTVORBIS: Msg("The given file/data was not recognized as Ogg Vorbis data."); return false;
    case OV_EBADHEADER:
        Msg("The file/data is apparently an Ogg Vorbis stream, but contains a corrupted or undecipherable header.");
        return false;
    case OV_EVERSION: Msg("The bitstream format revision of the given stream is not supported."); return false;
    case OV_ENOSEEK: Msg("The given stream is not seekable"); return false;
    }
    return false;
}
}

void CSoundRender_Source::decompress(void* dest, u32 byte_offset, u32 size, OggVorbis_File* ovf) const
{
    ZoneScoped;

    if (!dest || !size)
        return;

    // Silence any unread tail, including failed reopen/seek and truncated data.
    memset(dest, 0, size);
    if (!ovf || !m_data_info.blockAlign)
        return;

    const auto sample_offset = ogg_int64_t(byte_offset / m_data_info.blockAlign);
    const auto cur_pos = ov_pcm_tell(ovf);
    if (cur_pos != sample_offset && ov_pcm_seek(ovf, sample_offset) != 0)
        return;

    // decompress
    if (m_data_info.format == SoundFormat::Float32)
        i_decompress(ovf, static_cast<float*>(dest), size);
    else
        i_decompress(ovf, static_cast<char*>(dest), size);
}

void CSoundRender_Source::i_decompress(OggVorbis_File* ovf, char* _dest, u32 size) const
{
    u32 TotalRet = 0;
    unsigned retries = 0;
    while (TotalRet < size)
    {
        const auto ret = ov_read(ovf, _dest + TotalRet, static_cast<int>(std::min(size - TotalRet, u32(0x7fffffff))), 0, 2, 1, nullptr);
        if (ret <= 0)
        {
            if (!ov_can_continue_read(ret) || ++retries >= 8)
                break;
            continue;
        }
        retries = 0;
        TotalRet += static_cast<u32>(ret);
    }
}

void CSoundRender_Source::i_decompress(OggVorbis_File* ovf, float* _dest, u32 size) const
{
    s32 left = s32(size / m_data_info.blockAlign);
    unsigned retries = 0;
    while (left > 0)
    {
        float** pcm = nullptr;
        long samples = ov_read_float(ovf, &pcm, left, nullptr);

        if (samples <= 0)
        {
            if (!ov_can_continue_read(samples) || ++retries >= 8)
                break;
            continue;
        }
        if (!pcm)
            break;
        retries = 0;
        if (samples > left)
            samples = left;

        for (long j = 0; j < samples; j++)
            for (long i = 0; i < m_data_info.channels; i++)
                *_dest++ = _valid(pcm[i][j]) ? clampr(pcm[i][j], -1.0f, 1.0f) : 0.f;

        left -= samples;
    }
}

constexpr ov_callbacks g_ov_callbacks =
{
    // read
    [](void* ptr, size_t size, size_t nmemb, void* datasource) -> size_t
    {
        auto* file = static_cast<IReader*>(datasource);
        if (!file || !size || !nmemb || file->elapsed() <= 0)
            return 0;
        const size_t exist_block = static_cast<size_t>(file->elapsed()) / size;
        const size_t read_block = std::min(exist_block, nmemb);
        if (read_block)
            file->r(ptr, read_block * size);
        return read_block;
    },
    // seek
    [](void* datasource, ogg_int64_t offset, int whence) -> int
    {
        auto* file = static_cast<IReader*>(datasource);
        if (!file)
            return -1;
        const auto length = static_cast<ogg_int64_t>(file->length());
        ogg_int64_t base = 0;
        switch (whence)
        {
        case SEEK_SET: break;
        case SEEK_CUR: base = static_cast<ogg_int64_t>(file->tell()); break;
        case SEEK_END: base = length; break;
        default: return -1;
        }
        if (offset < -base || offset > length - base)
            return -1;
        file->seek(static_cast<size_t>(base + offset));
        return 0;
    },
    // close
    [](void* datasource) -> int
    {
        auto* file = static_cast<IReader*>(datasource);
        FS.r_close(file);
        return 0;
    },
    // tell
    [](void* datasource) -> long
    {
        const auto file = static_cast<IReader*>(datasource);
        return static_cast<long>(file->tell());
    },
};

OggVorbis_File* CSoundRender_Source::open() const
{
    auto file = FS.r_open(pname.c_str());
    if (!file)
        return nullptr;
    if (!file->length())
    {
        FS.r_close(file);
        return nullptr;
    }
    auto ovf = xr_new<OggVorbis_File>();
    if (ov_open_callbacks(file, ovf, nullptr, 0, g_ov_callbacks) != 0)
    {
        FS.r_close(file);
        xr_delete(ovf);
        return nullptr;
    }
    return ovf;
}

void CSoundRender_Source::close(OggVorbis_File*& ovf) const
{
    if (!ovf)
        return;
    ov_clear(ovf);
    xr_delete(ovf);
}

bool CSoundRender_Source::LoadWave(pcstr pName)
{
    ZoneScoped;

    pname = pName;

    // Load file into memory and parse WAV-format
    OggVorbis_File ovf;
    {
        IReader* wave = FS.r_open(pname.c_str());
        if (!wave)
            return false;
        if (!wave->length() || ov_open_callbacks(wave, &ovf, nullptr, 0, g_ov_callbacks) != 0)
        {
            FS.r_close(wave);
            return false;
        }
    }

    const vorbis_info* ovi = ov_info(&ovf, -1);

    // verify
    R_ASSERT3_CURE(ovi, "Invalid source info:", pName,
    {
        ov_clear(&ovf);
        return false;
    });

    // OpenAL targets support mono and stereo only. Chained streams must
    // retain the same channel layout and sample rate across every link.
    if (ovi->channels < 1 || ovi->channels > 2 || ovi->rate <= 0 || ovi->rate > 384000)
    {
        ov_clear(&ovf);
        return false;
    }
    for (long link = 0; link < ov_streams(&ovf); ++link)
    {
        const auto* info = ov_info(&ovf, static_cast<int>(link));
        if (!info || info->channels != ovi->channels || info->rate != ovi->rate)
        {
            ov_clear(&ovf);
            return false;
        }
    }

    m_data_info = {};

    m_data_info.samplesPerSec = ovi->rate;
    m_data_info.channels = u16(ovi->channels);

    if (SoundRender->supports_float_pcm)
    {
        m_data_info.format = SoundFormat::Float32;
        m_data_info.bitsPerSample = 32;
    }
    else
    {
        m_data_info.format = SoundFormat::PCM;
        m_data_info.bitsPerSample = 16;
    }

    m_data_info.blockAlign = m_data_info.bitsPerSample / 8 * m_data_info.channels;
    m_data_info.avgBytesPerSec = m_data_info.samplesPerSec * m_data_info.blockAlign;
    m_data_info.bytesPerBuffer = static_cast<u32>(
        (u64(sdef_target_block) * m_data_info.samplesPerSec / 1000) * m_data_info.blockAlign);
    const s64 pcm_total = ov_pcm_total(&ovf, -1);
    if (pcm_total <= 0 || pcm_total > s64(u32(-1) / m_data_info.blockAlign) || !m_data_info.bytesPerBuffer)
    {
        ov_clear(&ovf);
        return false;
    }
    dwBytesTotal = u32(pcm_total * m_data_info.blockAlign);
    fTimeTotal = dwBytesTotal / float(m_data_info.avgBytesPerSec);

    m_info = {};

    const vorbis_comment* ovm = ov_comment(&ovf, -1);
    if (ovm && ovm->comments > 0 && ovm->user_comments && ovm->user_comments[0] &&
        ovm->comment_lengths && ovm->comment_lengths[0] >= 4)
    {
        IReader F(ovm->user_comments[0], ovm->comment_lengths[0]);
        const u32 vers = F.r_u32();
        const int required = vers == 0x0001 ? 16 : vers == 0x0002 ? 20 : vers == OGG_COMMENT_VERSION ? 24 : 4;
        if (ovm->comment_lengths[0] < required)
        {
            ov_clear(&ovf);
            return false;
        }
        if (vers == 0x0001)
        {
            m_info.minDist = F.r_float();
            m_info.maxDist = F.r_float();
            m_info.baseVolume = 1.f;
            m_info.gameType = F.r_u32();
            m_info.maxAIDist = m_info.maxDist;
        }
        else if (vers == 0x0002)
        {
            m_info.minDist = F.r_float();
            m_info.maxDist = F.r_float();
            m_info.baseVolume = F.r_float();
            m_info.gameType = F.r_u32();
            m_info.maxAIDist = m_info.maxDist;
        }
        else if (vers == OGG_COMMENT_VERSION)
        {
            m_info.minDist = F.r_float();
            m_info.maxDist = F.r_float();
            m_info.baseVolume = F.r_float();
            m_info.gameType = F.r_u32();
            m_info.maxAIDist = F.r_float();
        }
        else
        {
#ifndef MASTER_GOLD
            Log("! Invalid ogg-comment version, file: ", pName);
#endif
        }
    }
    else
    {
#ifndef MASTER_GOLD
        Log("! Missing ogg-comment, file: ", pName);
#endif
    }

    R_ASSERT3_CURE(m_info.maxAIDist >= 0.1f && m_info.maxDist >= 0.1f, "Invalid max distance.", pName,
    {
        ov_clear(&ovf);
        return false;
    });

    ov_clear(&ovf);
    return true;
}

bool CSoundRender_Source::load(pcstr name)
{
    string_path fn, N;
    xr_strcpy(N, name);
#ifdef XR_PLATFORM_WINDOWS
    xr_strlwr(N);
#endif

    if (strext(N))
        *strext(N) = 0;

    fname = N;

    strconcat(fn, N, ".ogg");
    if (!FS.exist("$level$", fn))
        FS.update_path(fn, "$game_sounds$", fn);

#ifndef MASTER_GOLD
    if (!FS.exist(fn))
    {
        Msg("~ %s: Can't find sound '%s'", __FUNCTION__, name);
#   ifdef _EDITOR
        FS.update_path(fn, "$game_sounds$", "$no_sound.ogg");
#   endif
    }
#endif

    if (FS.exist(fn))
    {
        if (LoadWave(fn))
            return true;
    }

    return false;
}

void CSoundRender_Source::unload()
{
    fTimeTotal = 0.0f;
    dwBytesTotal = 0;
}
