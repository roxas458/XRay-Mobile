////////////////////////////////////////////////////////////////////////////
//	Module 		: saved_game_wrapper.cpp
//	Created 	: 21.02.2006
//  Modified 	: 21.02.2006
//	Author		: Dmitriy Iassenev
//	Description : saved game wrapper class
////////////////////////////////////////////////////////////////////////////

#include "StdAfx.h"
#include "saved_game_wrapper.h"
#include "alife_time_manager.h"
#include "alife_object_registry.h"
#include "xrServer_Objects_ALife_Monsters.h"
#include "ai_space.h"
#include "xrAICore/Navigation/game_graph.h"
#include "alife_simulator_header.h"
#include "alife_simulator.h"
#include "alife_spawn_registry.h"
#include "mobile_save_policy.h"
#include "xrServerEntities/xrMessages.h"
#include "xrCore/Compression/rt_compressor.h"
#include <memory>

extern LPCSTR alife_section;

pcstr CSavedGameWrapper::saved_game_full_name(pcstr saved_game_name, string_path& result, pcstr extension)
{
    string_path temp;
    strconcat(sizeof(temp), temp, saved_game_name, extension);
    FS.update_path(result, "$game_saves$", temp);
    return (result);
}

bool CSavedGameWrapper::saved_game_exist(LPCSTR saved_game_name)
{
    if (!saved_game_name || !saved_game_name[0]) return false;
    string_path file_name;
    const pcstr extension = (ShadowOfChernobylMode || ClearSkyMode) ? SAVE_EXTENSION_LEGACY : SAVE_EXTENSION;
    return FS.exist(saved_game_full_name(saved_game_name, file_name, extension));
}

bool CSavedGameWrapper::valid_saved_game(IReader& stream)
{
    // Callers expect the reader at the unpacked-size field on success.
    if (!MobileSavePolicy::hasPayload(stream.length())) return false;
    const u32 marker = stream.r_u32();
    const u32 version = stream.r_u32();
    const u32 unpacked = stream.r_u32();
    stream.seek(2 * sizeof(u32));
#if defined(XR_PLATFORM_ANDROID)
    constexpr bool mobile = true;
#else
    constexpr bool mobile = false;
#endif
    return MobileSavePolicy::validHeader(stream.length(), marker, version, ALIFE_VERSION, unpacked, mobile);
}

bool CSavedGameWrapper::valid_saved_game(LPCSTR saved_game_name)
{
    if (!saved_game_name || !saved_game_name[0]) return false;
    string_path file_name;
    const pcstr extension = (ShadowOfChernobylMode || ClearSkyMode) ? SAVE_EXTENSION_LEGACY : SAVE_EXTENSION;
    saved_game_full_name(saved_game_name, file_name, extension);
    IReader* stream = FS.r_open(file_name);
    if (!stream) return false;
    const bool result = valid_saved_game(*stream);
    FS.r_close(stream);
    return result;
}

CSavedGameWrapper::CSavedGameWrapper(LPCSTR saved_game_name)
{
    CALifeTimeManager initial_time(alife_section);
    m_game_time = initial_time.game_time();
    m_actor_health = 1.f;
    m_level_id = _LEVEL_ID(-1);
    m_level_name = "";
    if (!saved_game_name || !saved_game_name[0]) return;
    string_path file_name;
    const pcstr extension = (ShadowOfChernobylMode || ClearSkyMode) ? SAVE_EXTENSION_LEGACY : SAVE_EXTENSION;
    saved_game_full_name(saved_game_name, file_name, extension);
    IReader* stream = FS.r_open(file_name);
    if (!stream) return;
    if (!valid_saved_game(*stream))
    {
        FS.r_close(stream);
        return;
    }

    const u32 source_count = stream->r_u32();
    auto free_buffer = [](void* data) { xr_free(data); };
    std::unique_ptr<void, decltype(free_buffer)> source_data(xr_malloc(source_count), free_buffer);
    const size_t compressed_size = stream->length() - 3 * sizeof(u32);
    const bool decoded = source_data && rtc_decompress_checked(source_data.get(), source_count, stream->pointer(), compressed_size);
    FS.r_close(stream);
    if (!decoded) return;

#if defined(XR_PLATFORM_ANDROID)
    // Preview only parses the first object, so avoid scanning every object packet.
    if (!MobileSavePolicy::Structure({static_cast<const std::uint8_t*>(source_data.get()), source_count},
        ALIFE_VERSION, sizeof(xrGUID), sizeof(NET_Packet().B.data), M_SPAWN, M_UPDATE, false))
        return;
#endif
    IReader reader(source_data.get(), source_count);

    {
        if (reader.find_chunk(GAME_TIME_CHUNK_DATA) < sizeof(u64) + 2 * sizeof(float))
        {
            Msg("! Invalid save time chunk [%s]", file_name);
            return;
        }
        CALifeTimeManager time_manager(alife_section);
        time_manager.load(reader);
        m_game_time = time_manager.game_time();
    }

    {
        if (reader.find_chunk(OBJECT_CHUNK_DATA) < sizeof(u32) + sizeof(u16))
        {
            Msg("! Missing or truncated save object chunk [%s]", file_name);
            return;
        }
        const u32 count = reader.r_u32();
        if (!count) return;
        CSE_ALifeDynamicObject* object = CALifeObjectRegistry::get_object(reader);
        if (!object) return;
        CSE_ALifeCreatureActor* actor = smart_cast<CSE_ALifeCreatureActor*>(object);
        if (object->ID != 0 || !actor)
        {
            F_entity_Destroy(object);
            return;
        }

        m_actor_health = actor->get_health();

        IReader* chunk = reader.open_chunk(SPAWN_CHUNK_DATA);
        if (!chunk)
        {
            F_entity_Destroy(object);
            Msg("! Missing save spawn chunk [%s]", file_name);
            return;
        }

        string_path spawn_file_name;
        {
            IReader* sub_chunk = chunk->open_chunk(0);
            if (!sub_chunk)
            {
                chunk->close();
                F_entity_Destroy(object);
                m_level_id = _LEVEL_ID(-1);
                m_level_name = "";
                return;
            }
            sub_chunk->r_stringZ(spawn_file_name, sizeof(spawn_file_name));
            sub_chunk->close();
        }

        chunk->close();

        if (!FS.exist(file_name, "$game_spawn$", spawn_file_name, ".spawn"))
        {
            F_entity_Destroy(object);
            m_level_id = _LEVEL_ID(-1);
            m_level_name = "";
            return;
        }

        IReader* spawn = NULL;
        bool b_destroy_spawn = true;
        if (ai().get_alife() && ai().alife().spawns().get_spawn_name() == spawn_file_name)
        {
            spawn = ai().alife().spawns().get_spawn_file();
            b_destroy_spawn = false;
        }
        else
            spawn = FS.r_open(file_name);

        if (!spawn)
        {
            F_entity_Destroy(object);
            m_level_id = _LEVEL_ID(-1);
            m_level_name = "";
            return;
        }

        chunk = spawn->open_chunk(4);
        if (!chunk) // Shadow of Chernobyl
        {
            string_path graph_path;
            FS.update_path(graph_path, "$game_data$", GRAPH_NAME);
            chunk = FS.r_open(graph_path);
        }

        if (!chunk)
        {
            F_entity_Destroy(object);
            if (b_destroy_spawn)
                FS.r_close(spawn);
            m_level_id = _LEVEL_ID(-1);
            m_level_name = "";
            return;
        }

        {
            CGameGraph graph(*chunk);
            if (object->m_tGraphID >= graph.header().vertex_count())
            {
                chunk->close();
                if (b_destroy_spawn) FS.r_close(spawn);
                F_entity_Destroy(object);
                return;
            }
            m_level_id = graph.vertex(object->m_tGraphID)->level_id();
            if (graph.header().level_exist(m_level_id))
                m_level_name = graph.header().level(m_level_id).name();
            else
                m_level_name = StringTable().translate("ui_st_error");
            Msg(">>> [CSavedGameWrapper] Parsed successfully: m_level_id=%u, m_level_name='%s', actor_health=%.2f",
                (u32)m_level_id, m_level_name.c_str(), m_actor_health);
        }

        chunk->close();
        if (b_destroy_spawn)
            FS.r_close(spawn);
        F_entity_Destroy(object);
    }

}
