// Texture.cpp: implementation of the CTexture class.
//
//////////////////////////////////////////////////////////////////////

#include "stdafx.h"

#include <gli/gli.hpp>
#include <vector>
#if defined(XR_PLATFORM_ANDROID)
#include "xrCore/mobile_log_throttle.h"
#include <SDL_timer.h>
#endif

#define BCDEC_IMPLEMENTATION
#include "bcdec.h"

namespace xray::render::RENDER_NAMESPACE
{
namespace
{
// Fast DXT1/3/5 -> RGBA8 decode via bcdec (an order of magnitude faster than
// gli's per-texel convert). Returns an empty texture when the format/target
// combination is not handled; the caller then falls back to gli::convert.
enum class FastDxtKind
{
    None,
    BC1,
    BC2,
    BC3
};

FastDxtKind fast_dxt_kind(gli::format f)
{
    switch (f)
    {
    case gli::FORMAT_RGB_DXT1_UNORM_BLOCK8:
    case gli::FORMAT_RGB_DXT1_SRGB_BLOCK8:
    case gli::FORMAT_RGBA_DXT1_UNORM_BLOCK8:
    case gli::FORMAT_RGBA_DXT1_SRGB_BLOCK8:
        return FastDxtKind::BC1;
    case gli::FORMAT_RGBA_DXT3_UNORM_BLOCK16:
    case gli::FORMAT_RGBA_DXT3_SRGB_BLOCK16:
        return FastDxtKind::BC2;
    case gli::FORMAT_RGBA_DXT5_UNORM_BLOCK16:
    case gli::FORMAT_RGBA_DXT5_SRGB_BLOCK16:
        return FastDxtKind::BC3;
    default:
        return FastDxtKind::None;
    }
}

void fast_dxt_block(FastDxtKind kind, const u8* src, u8* dst, int dstPitch)
{
    switch (kind)
    {
    case FastDxtKind::BC1:
        bcdec_bc1(src, dst, dstPitch);
        break;
    case FastDxtKind::BC2:
        bcdec_bc2(src, dst, dstPitch);
        break;
    case FastDxtKind::BC3:
        bcdec_bc3(src, dst, dstPitch);
        break;
    default:
        break;
    }
}

// Decodes one mip level; handles partial (sub-4x4) tail mips via temp block.
void fast_dxt_level(FastDxtKind kind, const u8* src, u8* dst, u32 w, u32 h, size_t srcRowBlocks, size_t blockBytes, size_t dstPitch)
{
    const u32 bw = (w + 3) / 4;
    const u32 bh = (h + 3) / 4;
    u8 tmp[4 * 4 * 4];
    for (u32 by = 0; by < bh; ++by)
    {
        for (u32 bx = 0; bx < bw; ++bx)
        {
            const u8* s = src + (size_t(by) * srcRowBlocks + bx) * blockBytes;
            const u32 cw = (bx + 1) * 4 <= w ? 4 : w - bx * 4;
            const u32 ch = (by + 1) * 4 <= h ? 4 : h - by * 4;
            u8* d = dst + size_t(by) * 4 * dstPitch + size_t(bx) * 4 * 4;
            if (cw == 4 && ch == 4)
            {
                fast_dxt_block(kind, s, d, (int)dstPitch);
            }
            else
            {
                fast_dxt_block(kind, s, tmp, 16);
                for (u32 row = 0; row < ch; ++row)
                    CopyMemory(d + size_t(row) * dstPitch, tmp + size_t(row) * 16, size_t(cw) * 4);
            }
        }
    }
}

gli::texture fast_dxt_decode(const gli::texture& src, size_t firstMip)
{
    const FastDxtKind kind = fast_dxt_kind(src.format());
    if (kind == FastDxtKind::None)
        return gli::texture();
    if (src.target() != gli::TARGET_2D && src.target() != gli::TARGET_CUBE)
        return gli::texture();

    if (firstMip >= src.levels())
        return gli::texture();
    const auto levels = src.levels() - firstMip;
    const size_t blockBytes = (kind == FastDxtKind::BC1) ? 8 : 16;
    const auto extent = src.extent(firstMip);
    const gli::texture2d::extent_type baseExtent((gli::texture::size_type)extent.x, (gli::texture::size_type)extent.y);
    gli::texture dst;
    if (src.target() == gli::TARGET_2D)
        dst = gli::texture2d(gli::FORMAT_RGBA8_UNORM_PACK8, baseExtent, levels, src.swizzles());
    else
        dst = gli::texture_cube(gli::FORMAT_RGBA8_UNORM_PACK8, baseExtent, levels, src.swizzles());

    for (gli::texture::size_type face = 0; face < dst.faces(); ++face)
    {
        for (gli::texture::size_type level = 0; level < dst.levels(); ++level)
        {
            const u32 w = (u32)dst.extent(level).x;
            const u32 h = (u32)dst.extent(level).y;
            const size_t dstPitch = size_t(w) * 4;
            const size_t srcRowBlocks = (size_t(w) + 3) / 4;
            fast_dxt_level(kind, (const u8*)src.data(0, face, level + firstMip), (u8*)dst.data(0, face, level),
                w, h, srcRowBlocks, blockBytes, dstPitch);
        }
    }
    return dst;
}
} // namespace
void fix_texture_name(pstr fn)
{
    pstr _ext = strext(fn);
    if (_ext &&
        (0 == xr_stricmp(_ext, ".tga") ||
            0 == xr_stricmp(_ext, ".dds") ||
            0 == xr_stricmp(_ext, ".ktx") ||
            0 == xr_stricmp(_ext, ".bmp") ||
            0 == xr_stricmp(_ext, ".ogm")))
        *_ext = 0;
}

int get_texture_load_lod(LPCSTR fn)
{
    if (!pSettings || !pSettings->section_exist("reduce_lod_texture_list"))
        return psTextureLOD < 2 ? 0 : (psTextureLOD < 4 ? 1 : 2);
    CInifile::Sect& sect = pSettings->r_section("reduce_lod_texture_list");

    for (const auto& item : sect.Data)
    {
        if (strstr(fn, item.first.c_str()))
        {
            if (psTextureLOD < 1)
                return 0;
            if (psTextureLOD < 3)
                return 1;
            return 2;
        }
    }

    if (psTextureLOD < 2)
        return 0;
    if (psTextureLOD < 4)
        return 1;
    return 2;
}

u32 calc_texture_size(int lod, u32 mip_cnt, size_t orig_size)
{
    if (1 == mip_cnt)
        return orig_size;

    int _lod = lod;
    float res = float(orig_size);

    while (_lod > 0)
    {
        --_lod;
        res -= res / 1.333f;
    }
    return iFloor(res);
}

GLuint CRender::texture_load(LPCSTR fRName, u32& ret_msize, GLenum& ret_desc)
{
    ret_msize = 0;
    R_ASSERT1_CURE(fRName && fRName[0], { return 0; });

    GLuint pTexture = 0;
    string_path fn;
    {
        // make file name
        string_path fname;
        xr_strcpy(fname, fRName);
        fix_texture_name(fname);

        // Call to FS.exist WRITES to fn !

        if (strstr(fname, "_bump") && !FS.exist(fn, "$game_textures$", fname, ".dds"))
        {
            Msg("! Fallback to default bump map: %s", fname);
            if (strstr(fname, "_bump#"))
                R_ASSERT1_CURE(FS.exist(fn, "$game_textures$", "ed\\ed_dummy_bump#", ".dds"), return 0);
            else
                R_ASSERT1_CURE(FS.exist(fn, "$game_textures$", "ed\\ed_dummy_bump", ".dds"), return 0);
        }
        else
        {
            bool exist = false;

            for (cpcstr folder : { "$level$", "$game_saves$", "$game_textures$" })
            {
                // Prefer ETC2-compressed .ktx override when present (direct GPU
                // upload, no CPU decode); fall back to the original .dds.
                exist = FS.exist(fn, folder, fname, ".ktx");
                if (exist)
                    break;
                exist = FS.exist(fn, folder, fname, ".dds");
                if (exist)
                    break;
            }

            if (!exist)
            {
#if defined(XR_PLATFORM_ANDROID)
                static thread_local MobileLogThrottle missing_texture_log;
                if (missing_texture_log.allow("texture", fname, SDL_GetTicks()))
#endif
                    Msg("! Can't find texture '%s'", fname);
                if (!FS.exist(fn, "$game_textures$", "ed\\ed_not_existing_texture", ".dds"))
                    return 0;
            }
        }
    }

    // Load and get header
    IReader* S = FS.r_open(fn);
    R_ASSERT2_CURE(S, fn, { return 0; });
    size_t img_size = S->length();
#ifdef DEBUG
    #if defined(XR_PLATFORM_ANDROID)
    static const bool trace_textures = strstr(Core.Params, "-texturetrace") != nullptr;
    if (trace_textures)
    #endif
        Msg("* Loaded: %s[%zu]b", fn, img_size);
#endif // DEBUG
    if (img_size < 16)
    {
        FS.r_close(S);
        Msg("! OpenGL: truncated texture [%s]", fn);
        return 0;
    }
    gli::texture texture = gli::load((char*)S->pointer(), img_size);
    FS.r_close(S);
    if (texture.empty())
    {
        Msg("! OpenGL: failed to decode texture '%s'", fn);
        return 0;
    }


    // Opt-in mobile budget: only known world-texture families, never HUD/UI,
    // fonts, sky cubemaps, save thumbnails or textures without mipmaps.
    size_t firstMip = 0;
#if defined(XR_PLATFORM_ANDROID)
    if (strstr(Core.Params, "-mobilelowend") && texture.target() == gli::TARGET_2D)
    {
        string_path normalized;
        xr_strcpy(normalized, fRName);
        xr_strlwr(normalized);
        for (char* ch = normalized; *ch; ++ch)
            if (*ch == '/') *ch = '\\';
        const char* families[] = {"terrain\\", "detail\\", "trees\\", "ground\\", "brick\\",
            "concrete\\", "metal\\", "wood\\", "stone\\"};
        bool worldTexture = false;
        for (const char* family : families)
            if (strncmp(normalized, family, strlen(family)) == 0)
                worldTexture = true;
        if (worldTexture)
        {
            while (firstMip < 2 && firstMip + 1 < texture.levels())
            {
                const auto extent = texture.extent(firstMip);
                const auto next = texture.extent(firstMip + 1);
                if (std::max(extent.x, extent.y) <= 256 || std::min(next.x, next.y) < 64)
                    break;
                ++firstMip;
            }
        }
    }
#endif

#if defined(XR_PLATFORM_ANDROID) || defined(XRAY_USE_GLES)
    static bool s_has_s3tc = false;
    static std::vector<GLint> s_native_compressed_formats;
    static bool s_s3tc_checked = false;
    if (!s_s3tc_checked)
    {
        s_s3tc_checked = true;
        GLint num_extensions = 0;
        glGetIntegerv(GL_NUM_EXTENSIONS, &num_extensions);
        if (num_extensions > 0 && glGetStringi != nullptr)
        {
            for (GLint i = 0; i < num_extensions; ++i)
            {
                const char* ext = (const char*)glGetStringi(GL_EXTENSIONS, i);
                if (ext && (!strcmp(ext, "GL_EXT_texture_compression_s3tc") || !strcmp(ext, "GL_NV_texture_compression_s3tc")))
                {
                    s_has_s3tc = true;
                    break;
                }
            }
        }
        else
        {
            const char* extensions = (const char*)glGetString(GL_EXTENSIONS);
            if (extensions)
            {
                s_has_s3tc = (strstr(extensions, "GL_EXT_texture_compression_s3tc") != nullptr) ||
                             (strstr(extensions, "GL_NV_texture_compression_s3tc") != nullptr);
            }
        }
        GLint count = 0;
        glGetIntegerv(GL_NUM_COMPRESSED_TEXTURE_FORMATS, &count);
        if (count > 0 && count <= 4096)
        {
            s_native_compressed_formats.resize(static_cast<size_t>(count));
            glGetIntegerv(GL_COMPRESSED_TEXTURE_FORMATS, s_native_compressed_formats.data());
        }
        Msg("* OpenGL: S3TC/DXT texture compression supported: %s; advertised compressed formats: %zu",
            s_has_s3tc ? "yes" : "no", s_native_compressed_formats.size());
    }

    // TEMP DIAG: "-forcecpudxt" forces the software decode path to tell HW
    // upload issues apart from data issues (remove after diagnosis).
    static const bool s_force_cpu = (strstr(Core.Params, "-forcecpudxt") != nullptr);
    // Do not decode native ETC2/EAC or supported individual DXT formats merely
    // because the driver does not advertise the full S3TC extension.
    const gli::gl capability_translator(gli::gl::PROFILE_ES30);
    const auto internal_format = static_cast<GLint>(capability_translator.translate(texture.format(), texture.swizzles()).Internal);
    const bool native_etc2 = internal_format >= 0x9270 && internal_format <= 0x9279; // GLES 3 core EAC/ETC2
    const bool native_dxt = s_has_s3tc && internal_format >= 0x83F0 && internal_format <= 0x83F3;
    const bool native_compressed = native_etc2 || native_dxt ||
        std::find(s_native_compressed_formats.begin(), s_native_compressed_formats.end(), internal_format) != s_native_compressed_formats.end();
    if ((s_force_cpu || !native_compressed) && gli::is_compressed(texture.format()) && gli::has_decoder(texture.format()))
    {
#ifdef DEBUG
        #if defined(XR_PLATFORM_ANDROID)
        if (trace_textures)
        #endif
            Msg("* OpenGL: Decompressing texture '%s' on CPU -> RGBA8", fn);
#endif
        // Fast path: bcdec decodes DXT1/3/5 blocks an order of magnitude
        // faster than gli's per-texel convert. Toggle via r__fast_dxt.
        gli::texture fast;
        if (ps_r__fast_dxt)
            fast = fast_dxt_decode(texture, firstMip);
        if (!fast.empty())
        {
            texture = fast;
            // The decoder already dropped the high-resolution levels.
            // Rebase once; do not drop another pair at GPU upload.
            firstMip = 0;
        }
        else
        {
            gli::format target_format = gli::FORMAT_RGBA8_UNORM_PACK8;
            switch (texture.target())
            {
            case gli::TARGET_2D:
                texture = gli::convert(gli::texture2d(texture), target_format);
                break;
            case gli::TARGET_CUBE:
                texture = gli::convert(gli::texture_cube(texture), target_format);
                break;
            case gli::TARGET_2D_ARRAY:
                texture = gli::convert(gli::texture2d_array(texture), target_format);
                break;
            case gli::TARGET_3D:
                texture = gli::convert(gli::texture3d(texture), target_format);
                break;
            case gli::TARGET_CUBE_ARRAY:
                texture = gli::convert(gli::texture_cube_array(texture), target_format);
                break;
            default:
                break;
            }
        }
    }
#endif

#if defined(XR_PLATFORM_ANDROID) || defined(XRAY_USE_GLES)
    gli::gl GL(gli::gl::PROFILE_ES30);
#else
    gli::gl GL(gli::gl::PROFILE_GL33);
#endif

    // Do not enter unsupported upload paths with partially initialized objects.
    if (texture.empty() || (texture.target() != gli::TARGET_2D && texture.target() != gli::TARGET_CUBE && texture.target() != gli::TARGET_3D))
    {
        Msg("! OpenGL: unsupported texture target or decode failure [%s]", fn);
        return 0;
    }
    const auto uploadLevels = texture.levels() - firstMip;
    gli::gl::format const format = GL.translate(texture.format(), texture.swizzles());
    GLenum target = GL.translate(texture.target());
    for (unsigned i = 0; i < 16 && glGetError() != GL_NO_ERROR; ++i) {}
    glGenTextures(1, &pTexture);
    if (!pTexture)
        return 0;
    glBindTexture(target, pTexture);

    glTexParameteri(target, GL_TEXTURE_BASE_LEVEL, 0);
    glTexParameteri(target, GL_TEXTURE_MAX_LEVEL, static_cast<GLint>(uploadLevels - 1));
    if (uploadLevels <= 1)
        glTexParameteri(target, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
    else
        glTexParameteri(target, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
    glTexParameteri(target, GL_TEXTURE_MAG_FILTER, GL_LINEAR);

#if defined(XR_PLATFORM_ANDROID) || defined(XRAY_USE_GLES)
    if (gli::gl::EXTERNAL_RED != format.External)
    {
        glTexParameteri(target, GL_TEXTURE_SWIZZLE_R, format.Swizzles[gli::SWIZZLE_RED]);
        glTexParameteri(target, GL_TEXTURE_SWIZZLE_G, format.Swizzles[gli::SWIZZLE_GREEN]);
        glTexParameteri(target, GL_TEXTURE_SWIZZLE_B, format.Swizzles[gli::SWIZZLE_BLUE]);
        glTexParameteri(target, GL_TEXTURE_SWIZZLE_A, format.Swizzles[gli::SWIZZLE_ALPHA]);
    }
#else
    if (gli::gl::EXTERNAL_RED != format.External) // skip for proper greyscale-alpha font textures
        glTexParameteriv(target, GL_TEXTURE_SWIZZLE_RGBA, &format.Swizzles[gli::SWIZZLE_RED]);
#endif

    glm::tvec3<GLsizei> const tex_extent(texture.extent(firstMip));

    GLenum err;
    bool use_storage = true;
    switch (texture.target())
    {
    case gli::TARGET_2D:
    case gli::TARGET_CUBE:
        glTexStorage2D(target, static_cast<GLint>(uploadLevels), format.Internal,
                       tex_extent.x, tex_extent.y);
        err = glGetError();
        if (err == GL_OUT_OF_MEMORY)
        {
            Msg("! OpenGL: out of memory allocating texture [%s]", fn);
            glDeleteTextures(1, &pTexture);
            return 0;
        }
        if (err != GL_NO_ERROR)
        {
            use_storage = false;
            for (unsigned i = 0; i < 16 && glGetError() != GL_NO_ERROR; ++i) {}
        }
        break;
    case gli::TARGET_3D:
    case gli::TARGET_CUBE_ARRAY:
        glTexStorage3D(target, static_cast<GLint>(uploadLevels), format.Internal,
                       tex_extent.x, tex_extent.y, tex_extent.z);
        err = glGetError();
        if (err == GL_OUT_OF_MEMORY)
        {
            Msg("! OpenGL: out of memory allocating texture [%s]", fn);
            glDeleteTextures(1, &pTexture);
            return 0;
        }
        if (err != GL_NO_ERROR)
        {
            use_storage = false;
            for (unsigned i = 0; i < 16 && glGetError() != GL_NO_ERROR; ++i) {}
        }
        break;
    default:
        NODEFAULT;
        break;
    }

    bool upload_failed = false;
    for (size_t layer = 0; layer < texture.layers() && !upload_failed; ++layer)
    {
        for (size_t face = 0; face < texture.faces() && !upload_failed; ++face)
        {
            for (size_t level = firstMip; level < texture.levels() && !upload_failed; ++level)
            {
                glm::tvec3<GLsizei> const tex_level_extent(texture.extent(level));
                GLenum sub_target = gli::is_target_cube(texture.target())
                         ? static_cast<GLenum>(GL_TEXTURE_CUBE_MAP_POSITIVE_X + face)
                         : target;

                switch (texture.target())
                {
                case gli::TARGET_2D:
                case gli::TARGET_CUBE:
                {
                    if (gli::is_compressed(texture.format()))
                    {
                        if (use_storage)
                        {
                            glCompressedTexSubImage2D(sub_target, static_cast<GLint>(level - firstMip),
                                        0, 0, tex_level_extent.x, tex_level_extent.y,
                                        format.Internal, static_cast<GLsizei>(texture.size(level)),
                                        texture.data(layer, face, level));
                        }
                        else
                        {
                            glCompressedTexImage2D(sub_target, static_cast<GLint>(level - firstMip),
                                        format.Internal, tex_level_extent.x, tex_level_extent.y,
                                        0, static_cast<GLsizei>(texture.size(level)),
                                        texture.data(layer, face, level));
                        }
                        err = glGetError();
                        if (err != GL_NO_ERROR)
                        {
                            Msg("! OpenGL: 0x%x: Invalid 2D compressed texture: '%s'", err, fn);
                            upload_failed = true;
                        }
                    }
                    else
                    {
                        if (use_storage)
                        {
                            glTexSubImage2D(sub_target, static_cast<GLint>(level - firstMip),
                                        0, 0, tex_level_extent.x, tex_level_extent.y,
                                        format.External, format.Type,
                                        texture.data(layer, face, level));
                        }
                        else
                        {
                            glTexImage2D(sub_target, static_cast<GLint>(level - firstMip),
                                        format.Internal, tex_level_extent.x, tex_level_extent.y,
                                        0, format.External, format.Type,
                                        texture.data(layer, face, level));
                        }
                        err = glGetError();
                        if (err != GL_NO_ERROR)
                        {
                            Msg("! OpenGL: 0x%x: Invalid 2D texture: '%s'", err, fn);
                            upload_failed = true;
                        }

                    }
                    break;
                }
                case gli::TARGET_3D:
                case gli::TARGET_CUBE_ARRAY:
                {
                    if (gli::is_compressed(texture.format()))
                    {
                        if (use_storage)
                        {
                            glCompressedTexSubImage3D(target, static_cast<GLint>(level - firstMip),
                                        0, 0, 0, tex_level_extent.x, tex_level_extent.y, tex_level_extent.z,
                                        format.Internal, static_cast<GLsizei>(texture.size(level)),
                                        texture.data(layer, face, level));
                        }
                        else
                        {
                            glCompressedTexImage3D(target, static_cast<GLint>(level - firstMip),
                                        format.Internal, tex_level_extent.x, tex_level_extent.y, tex_level_extent.z,
                                        0, static_cast<GLsizei>(texture.size(level)),
                                        texture.data(layer, face, level));
                        }
                        err = glGetError();
                        if (err != GL_NO_ERROR)
                        {
                            Msg("! OpenGL: 0x%x: Invalid compressed 3D texture: '%s'", err, fn);
                            upload_failed = true;
                        }
                    }
                    else
                    {
                        if (use_storage)
                        {
                            glTexSubImage3D(target, static_cast<GLint>(level - firstMip),
                                        0, 0, 0, tex_level_extent.x, tex_level_extent.y, tex_level_extent.z,
                                        format.External, format.Type,
                                        texture.data(layer, face, level));
                        }
                        else
                        {
                            glTexImage3D(target, static_cast<GLint>(level - firstMip),
                                        format.Internal, tex_level_extent.x, tex_level_extent.y, tex_level_extent.z,
                                        0, format.External, format.Type,
                                        texture.data(layer, face, level));
                        }
                        err = glGetError();
                        if (err != GL_NO_ERROR)
                        {
                            Msg("! OpenGL: 0x%x: Invalid 3D texture: '%s'", err, fn);
                            upload_failed = true;
                        }
                    }
                    break;
                }
                default:
                    NODEFAULT;
                    break;
                }
            }
        }
    }

    if (upload_failed)
    {
        glDeleteTextures(1, &pTexture);
        return 0;
    }
    ret_desc = target;
    // Account for the actual uploaded mip chain, including CPU-decompressed data.
    size_t uploadedBytes = texture.size();
    if (firstMip)
    {
        uploadedBytes = 0;
        for (size_t level = firstMip; level < texture.levels(); ++level)
            uploadedBytes += texture.size(level);
    }
    ret_msize = static_cast<u32>(std::min<size_t>(uploadedBytes, 0x0FFFFFFFu));
    return pTexture;
}
} // namespace xray::render::RENDER_NAMESPACE
