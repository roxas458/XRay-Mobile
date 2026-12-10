////////////////////////////////////////////////////////////////////////////
//	Module 		: alife_storage_manager.cpp
//	Created 	: 25.12.2002
//  Modified 	: 12.05.2004
//	Author		: Dmitriy Iassenev
//	Description : ALife Simulator storage manager
////////////////////////////////////////////////////////////////////////////

#include "StdAfx.h"
#include "alife_storage_manager.h"
#include "alife_simulator_header.h"
#include "alife_time_manager.h"
#include "alife_spawn_registry.h"
#include "alife_object_registry.h"
#include "alife_graph_registry.h"
#include "alife_group_registry.h"
#include "alife_registry_container.h"
#include "xrServer.h"
#include "Level.h"
#include "saved_game_wrapper.h"
#include "xrCore/Compression/rt_compressor.h"
#include "mobile_save_policy.h"
#include "xrServerEntities/xrMessages.h"
#include <limits>
#include <memory>
#include "xrEngine/IGame_Persistent.h"
#include "autosave_manager.h"

using namespace ALife;

extern string_path g_last_saved_game;

CALifeStorageManager::~CALifeStorageManager() {}
void CALifeStorageManager::save(LPCSTR save_name_no_check, bool update_name)
{
    if (!save_name_no_check)
        save_name_no_check = "";
    pcstr gameSaveExtension = SAVE_EXTENSION;
    if (ShadowOfChernobylMode || ClearSkyMode)
        gameSaveExtension = SAVE_EXTENSION_LEGACY;

    LPCSTR game_saves_path = FS.get_path("$game_saves$")->m_Path;

    string_path save_name;
    const size_t path_overhead = 5 + xr_strlen(gameSaveExtension) + xr_strlen(game_saves_path);
    if (path_overhead >= sizeof(save_name))
    {
        Msg("! Save directory path too long");
        return;
    }
    strncpy_s(save_name, sizeof(save_name), save_name_no_check, sizeof(save_name) - path_overhead);

    string_path saveBackup;
    xr_strcpy(saveBackup, m_save_name);
    if (save_name[0])
    {
        strconcat(sizeof(m_save_name), m_save_name, save_name, gameSaveExtension);
    }
    else
    {
        if (!xr_strlen(m_save_name))
        {
            Log("There is no file name specified!");
            return;
        }
    }

	//Alundaio: To get the savegame fname to make our own custom save states
    luabind::functor<void> funct1;
    if (GEnv.ScriptEngine->functor("alife_storage_manager.CALifeStorageManager_before_save", funct1))
        funct1((pcstr)m_save_name);
	//-Alundaio

    u32 source_count;
    u32 dest_count;
    void* dest_data;
    {
        CMemoryWriter stream;
        header().save(stream);
        time_manager().save(stream);
        spawns().save(stream);
        objects().save(stream);
        registry().save(stream);

        const size_t serialized_size = stream.tell();
        if (!serialized_size || serialized_size > std::numeric_limits<u32>::max()
#if defined(XR_PLATFORM_ANDROID)
            || serialized_size > MobileSavePolicy::MaxMobileUnpackedBytes
#endif
        )
        {
            Msg("! Save exceeds supported serialized size");
            xr_strcpy(m_save_name, saveBackup);
            return;
        }
        source_count = static_cast<u32>(serialized_size);
        void* source_data = stream.pointer();
        const u32 capacity = rtc_csize(source_count);
        dest_data = capacity ? xr_malloc(capacity) : nullptr;
        const size_t compressed = dest_data ? rtc_compress(dest_data, capacity, source_data, source_count) : 0;
        dest_count = compressed <= capacity ? static_cast<u32>(compressed) : 0;
    }

    string_path temp;
    FS.update_path(temp, "$game_saves$", m_save_name);
    if (!dest_count)
    {
        Msg("! Cannot compress saved game [%s]", temp);
        xr_free(dest_data);
        xr_strcpy(m_save_name, saveBackup);
        return;
    }
#if defined(XR_PLATFORM_ANDROID)
    // Keep the original three-word header and compressed payload byte-for-byte compatible.
    const u32 save_header[] = {u32(-1), ALIFE_VERSION, source_count};
    const bool saved = FS.write_mobile_save_atomic(temp, save_header, sizeof(save_header), dest_data, dest_count);
    xr_free(dest_data);
    if (!saved)
    {
        Msg("! Cannot commit saved game [%s]; previous file retained", temp);
        xr_strcpy(m_save_name, saveBackup);
        return;
    }
#else
    IWriter* writer = FS.w_open(temp);
    if (!writer || !writer->valid())
    {
        if (writer) FS.w_close(writer);
        Msg("! Cannot open save for writing [%s]", temp);
        xr_free(dest_data);
        xr_strcpy(m_save_name, saveBackup);
        return;
    }
    writer->w_u32(u32(-1));
    writer->w_u32(ALIFE_VERSION);

    writer->w_u32(source_count);
    writer->w(dest_data, dest_count);
    xr_free(dest_data);
    FS.w_close(writer);
#endif
    if (save_name[0])
        xr_strcpy(g_last_saved_game, save_name);
#ifdef DEBUG
    Msg("* Game %s is successfully saved to file '%s' (%d bytes compressed to %d)", m_save_name, temp, source_count,
        dest_count + 4);
#else // DEBUG
    Msg("* Game %s is successfully saved to file '%s'", m_save_name, temp);
#endif // DEBUG

	//Alundaio: To get the savegame fname to make our own custom save states
    luabind::functor<void> funct2;
    if (GEnv.ScriptEngine->functor("alife_storage_manager.CALifeStorageManager_save", funct2))
        funct2((pcstr)m_save_name);
    //-Alundaio

    if (!update_name)
        xr_strcpy(m_save_name, saveBackup);
}

void CALifeStorageManager::load(void* buffer, const u32& buffer_size, LPCSTR file_name)
{
    Msg(">>> [CALifeStorageManager::load_buffer] entered, buffer_size=%u, file_name='%s'", buffer_size, file_name ? file_name : "<null>");
	//Alundaio: So we can get the fname to make our own custom save states
    luabind::functor<void> funct;
    if (GEnv.ScriptEngine->functor("alife_storage_manager.CALifeStorageManager_load", funct))
        funct(file_name);
	//-Alundaio

    IReader source(buffer, buffer_size);
    Msg(">>> [CALifeStorageManager::load_buffer] loading header...");
    header().load(source);
    Msg(">>> [CALifeStorageManager::load_buffer] loading time_manager...");
    time_manager().load(source);
    Msg(">>> [CALifeStorageManager::load_buffer] loading spawns...");
    spawns().load(source, file_name);
    Msg(">>> [CALifeStorageManager::load_buffer] calling graph().on_load()...");
    graph().on_load();
    Msg(">>> [CALifeStorageManager::load_buffer] loading objects...");
    objects().load(source);

    VERIFY(can_register_objects());
    can_register_objects(false);

    Msg(">>> [CALifeStorageManager::load_buffer] performing IDgen and register for %u objects...", (u32)objects().objects().size());
    for (auto& object : objects().objects())
    {
        ALife::_OBJECT_ID id = object.second->ID;
        object.second->ID = server().PerformIDgen(id);
        VERIFY(id == object.second->ID);
        register_object(object.second, false);
    }

    Msg(">>> [CALifeStorageManager::load_buffer] loading registry...");
    registry().load(source);

    can_register_objects(true);

    Msg(">>> [CALifeStorageManager::load_buffer] calling on_register for objects...");
    for (auto& object : objects().objects())
        object.second->on_register();

    if (!g_pGameLevel)
    {
        Msg(">>> [CALifeStorageManager::load_buffer] g_pGameLevel is null, returning early");
        return;
    }

    Msg(">>> [CALifeStorageManager::load_buffer] calling autosave_manager().on_game_loaded()...");
    Level().autosave_manager().on_game_loaded();

	//Neloreck: For consistency with before/after save callbacks.
    luabind::functor<void> funct2;
    if (GEnv.ScriptEngine->functor("alife_storage_manager.CALifeStorageManager_after_load", funct2))
        funct2(file_name);
	//-Neloreck
    Msg(">>> [CALifeStorageManager::load_buffer] completed successfully!");
}

bool CALifeStorageManager::load(LPCSTR save_name_no_check)
{
    Msg(">>> [CALifeStorageManager::load_file] entered with save_name_no_check='%s'", save_name_no_check ? save_name_no_check : "<null>");
    if (!save_name_no_check) return false;
    pcstr gameSaveExtension = SAVE_EXTENSION;
    if (ShadowOfChernobylMode || ClearSkyMode)
        gameSaveExtension = SAVE_EXTENSION_LEGACY;

    LPCSTR game_saves_path = FS.get_path("$game_saves$")->m_Path;

    string_path save_name;
    const size_t path_overhead = 5 + xr_strlen(gameSaveExtension) + xr_strlen(game_saves_path);
    if (path_overhead >= sizeof(save_name))
    {
        Msg("! Save directory path too long");
        return false;
    }
    strncpy_s(save_name, sizeof(save_name), save_name_no_check, sizeof(save_name) - path_overhead);

    CTimer timer;
    timer.Start();

    string_path saveBackup;
    xr_strcpy(saveBackup, m_save_name);
    if (!save_name[0])
    {
        if (!xr_strlen(m_save_name))
        {
            Log("There is no file name specified!");
            Msg(">>> [CALifeStorageManager::load_file] ERROR: No file name specified!");
            return false;
        }
    }
    else
    {
        strconcat(sizeof(m_save_name), m_save_name, save_name, gameSaveExtension);
    }
    string_path file_name;
    FS.update_path(file_name, "$game_saves$", m_save_name);
    Msg(">>> [CALifeStorageManager::load_file] resolved path: '%s'", file_name);

    // Commit last-save state only after header and payload validation.

    IReader* stream = FS.r_open(file_name);
    if (!stream)
    {
        Msg("* Cannot open saved game %s", file_name);
        xr_strcpy(m_save_name, saveBackup);
        return false;
    }
    Msg(">>> [CALifeStorageManager::load_file] save file opened, length=%u bytes", (u32)stream->length());

    constexpr pcstr mismatch = "Saved game version mismatch or saved game is corrupted";
    const bool gameSaveIsValid = CSavedGameWrapper::valid_saved_game(*stream);
    Msg(">>> [CALifeStorageManager::load_file] gameSaveIsValid=%d", (int)gameSaveIsValid);
    if (!gameSaveIsValid)
    {
        Msg("! %s [%s]", mismatch, file_name);
        FS.r_close(stream);
        xr_strcpy(m_save_name, saveBackup);
        return false;
    }

    // Decode before unloading the current simulation.
    const u32 source_count = stream->r_u32();
    auto free_buffer = [](void* data) { xr_free(data); };
    std::unique_ptr<void, decltype(free_buffer)> source_data(xr_malloc(source_count), free_buffer);
    const size_t compressed_size = stream->length() - 3 * sizeof(u32);
    const bool decoded = source_data && rtc_decompress_checked(source_data.get(), source_count, stream->pointer(), compressed_size);
    FS.r_close(stream);
    if (!decoded)
    {
        Msg("! Cannot decompress saved game %s", file_name);
        xr_strcpy(m_save_name, saveBackup);
        return false;
    }
#if defined(XR_PLATFORM_ANDROID)
    // Framing validation must run before the existing world is unloaded.
    if (!MobileSavePolicy::Structure({static_cast<const std::uint8_t*>(source_data.get()), source_count},
        ALIFE_VERSION, sizeof(xrGUID), sizeof(NET_Packet().B.data), M_SPAWN, M_UPDATE, true))
    {
        Msg("! Invalid save chunk or object packet structure [%s]", file_name);
        xr_strcpy(m_save_name, saveBackup);
        return false;
    }
#endif
    xrDebug::SetBugReportFile(file_name);

    string512 temp;
    strconcat(temp, StringTable().translate("st_loading_saved_game").c_str(),
        " \"", save_name, gameSaveExtension, "\"");

    g_pGamePersistent->LoadTitle(temp);

    Msg(">>> [CALifeStorageManager::load_file] Calling unload() and reload('%s')...", m_section ? m_section : "<null>");
    unload();
    reload(m_section);

    load(source_data.get(), source_count, file_name);
    source_data.reset();

    Msg(">>> [CALifeStorageManager::load_file] groups().on_after_game_load()...");
    groups().on_after_game_load();

    VERIFY(graph().actor());
    if (save_name[0])
        xr_strcpy(g_last_saved_game, save_name);

    Msg("* Game %s is successfully loaded from file '%s' (%.3fs)", save_name, file_name, timer.GetElapsed_sec());
    Msg(">>> [CALifeStorageManager::load_file] finished successfully!");

    return (true);
}

void CALifeStorageManager::save(NET_Packet& net_packet)
{
    prepare_objects_for_save();

    shared_str game_name;
    net_packet.r_stringZ(game_name);
    save(game_name.c_str(), !!net_packet.r_u8());
}

void CALifeStorageManager::prepare_objects_for_save()
{
    Level().ClientSend();
    Level().ClientSave();
}
