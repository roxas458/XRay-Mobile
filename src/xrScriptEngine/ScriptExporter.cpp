#include "pch.hpp"

#include "ScriptExporter.hpp"
#include "mobile_export_policy.h"

#include "xrCommon/xr_unordered_map.h"

namespace xray::script_export
{
static size_t nodes_count = 0;

node* node::first_node = nullptr;

node::node(export_func export_func, dependencies_getter deps_getter, const char* source, int line)
    : m_next_node(first_node), m_export_func(export_func), m_deps_getter(deps_getter), m_source(source), m_line(line)
{
    first_node = this;
    ++nodes_count;
}

node::~node()
{
    if (first_node == this)
        first_node = m_next_node;
    else
    {
        node* prev = first_node;
        while (prev && prev->m_next_node != this)
            prev = prev->m_next_node;
        if (prev)
            prev->m_next_node = m_next_node;
    }
}

void node::sort()
{
    enum class state
    {
        not_visited, visiting, done
    };
    xr_unordered_map<const node*, state> map;
    map.reserve(nodes_count);

    for (auto n = first_node; n; n = n->m_next_node)
        map[n] = state::not_visited;

    xr_vector<node*> sorted;
    sorted.reserve(map.size());

    std::function<void(const node*)> depth_first_search = [&](const node* n)
    {
        const auto it = map.find(n);
        if (it != map.end())
        {
            R_ASSERT2(it->second != state::visiting, "Cyclic dependency in script export!");
            if (it->second == state::done)
                return;
        }

        map[n] = state::visiting;

        const auto& [deps, deps_count] = n->m_deps_getter();
        for (size_t i = 0; i < deps_count; i++)
            depth_first_search(deps[i]);

        map[n] = state::done;
        sorted.push_back(const_cast<node*>(n));
    };

    // Iterate the original linked list, not the hash table: DFS may discover
    // additional dependency nodes and rehash the table.
    for (auto* n = first_node; n; n = n->m_next_node)
        depth_first_search(n);

    node* prev = nullptr;
    for (auto it = sorted.rbegin(); it != sorted.rend(); ++it)
    {
        (*it)->m_next_node = prev;
        prev = *it;
    }
    first_node = prev;

    // This is always logged to help find out if some nodes are missing
    Msg("* Script exporter has %zu nodes registered.", nodes_count);
}

void node::export_all(lua_State* luaState)
{
    if (!first_node)
        return;

    ZoneScoped;

    static bool sorted = false;
    if (!sorted)
    {
        sort();
        sorted = true;
    }

    // Inline static registration nodes can be instantiated in more than one
    // shared object. A single C++ registrar must execute once per Lua VM.
    // The registry belongs to the VM, not the lifetime of a native pointer.
    static char completed_key;
    lua_pushlightuserdata(luaState, &completed_key);
    lua_rawget(luaState, LUA_REGISTRYINDEX);
    const bool completed = lua_toboolean(luaState, -1) != 0;
    lua_pop(luaState, 1);
    if (completed)
    {
        Msg("* Script exporter: this Lua VM was already exported");
        return;
    }

    MobileExportPolicy::Once<export_func> once;
    size_t index = 0;
    for (auto node = first_node; node; node = node->m_next_node)
    {
        if (!once.accept(node->m_export_func))
        {
            Msg("! Duplicate script registrar skipped: %s:%d", node->m_source, node->m_line);
            continue;
        }
#if defined(XR_PLATFORM_ANDROID)
        Msg("* Lua export %zu: %s:%d", ++index, node->m_source, node->m_line);
#else
        ++index;
#endif
        node->m_export_func(luaState);
    }
    lua_pushlightuserdata(luaState, &completed_key);
    lua_pushboolean(luaState, 1);
    lua_rawset(luaState, LUA_REGISTRYINDEX);
    Msg("* Script exporter completed: %zu distinct registrars", index);
}
} // namespace xray::script_export
