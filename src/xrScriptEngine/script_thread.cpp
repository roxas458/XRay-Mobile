////////////////////////////////////////////////////////////////////////////
//	Module 		: script_thread.cpp
//	Created 	: 19.09.2003
//  Modified 	: 29.06.2004
//	Author		: Dmitriy Iassenev
//	Description : Script thread class
////////////////////////////////////////////////////////////////////////////

#include "pch.hpp"
#include "script_thread.hpp"
#include "script_engine.hpp"
#include <string>

#ifdef USE_DEBUGGER
#include "script_debugger.hpp"
#endif

const LPCSTR main_function = "console_command_run_string_main_thread_function";

// void print_stack_(lua_State *L)
//{
//	Msg(" ");
//	for (int i=0; lua_type(L, -i-1); i++)
//		Msg("%2d : %s",-i-1,lua_typename(L, lua_type(L, -i-1)));
//}

// extern "C" XR_IMPORT lua_State *lua_newcthread(lua_State *OL, int cstacksize);

CScriptThread::CScriptThread(CScriptEngine* scriptEngine, LPCSTR caNamespaceName, bool do_string, bool reload)
#ifdef DEBUG
    : CScriptStackTracker(scriptEngine)
#endif
{
    this->scriptEngine = scriptEngine;
    m_virtual_machine = nullptr;
    m_thread_reference = LUA_NOREF;
    m_active = false;
    lua_State* engineLua = scriptEngine->lua();
    if (!engineLua || !caNamespaceName) return;
    const int initial_top = lua_gettop(engineLua);
    try
    {
        std::string source;
        if (!do_string)
        {
            m_script_name = caNamespaceName;
            if (!scriptEngine->process_file(caNamespaceName, reload)) return;
        }
        else
        {
            m_script_name = "console command";
            source = std::string("function ") + main_function + "()\n" + caNamespaceName + "\nend\n";
            int l_iErrorCode = luaL_loadbuffer(engineLua, source.data(), source.size(), "@console_command");
            if (!l_iErrorCode)
            {
                l_iErrorCode = lua_pcall(engineLua, 0, 0, 0);
                if (l_iErrorCode)
                {
                    CScriptEngine::print_output(engineLua, m_script_name.c_str(), l_iErrorCode);
                    CScriptEngine::on_error(engineLua);
                    lua_settop(engineLua, initial_top);
                    return;
                }
            }
            else
            {
                CScriptEngine::print_output(engineLua, m_script_name.c_str(), l_iErrorCode);
                CScriptEngine::on_error(engineLua);
                lua_settop(engineLua, initial_top);
                return;
            }
        }
        m_virtual_machine = lua_newthread(engineLua);
        if (!lua()) return;
        // Error reporting during load_buffer needs an already registered state.
        CScriptEngine::RegisterState(lua(), scriptEngine);
#ifndef LUABIND_HAS_BUGS_WITH_LUA_THREADS
        m_thread_reference = luaL_ref(engineLua, LUA_REGISTRYINDEX);
#endif
#if !defined(USE_LUA_STUDIO) && defined(DEBUG)
#ifdef USE_DEBUGGER
        if (scriptEngine->debugger() && scriptEngine->debugger()->Active())
            lua_sethook(lua(), CDbgLuaHelper::hookLua, LUA_MASKLINE | LUA_MASKCALL | LUA_MASKRET, 0);
        else
#endif
        {
#if defined(XR_PLATFORM_ANDROID)
            if (lua_gethook(engineLua) == CScriptEngine::lua_hook_call)
#endif
                lua_sethook(lua(), CScriptEngine::lua_hook_call, LUA_MASKLINE | LUA_MASKCALL | LUA_MASKRET, 0);
        }
#endif
        source = !do_string ? std::string(caNamespaceName) + ".main()" : std::string(main_function) + "()";
        if (!scriptEngine->load_buffer(lua(), source.data(), source.size(), "@_thread_main"))
            return;
        m_active = true;
    }
    catch (...)
    {
        if (!m_virtual_machine) lua_settop(engineLua, initial_top);
        m_active = false;
    }
}

CScriptThread::~CScriptThread() { scriptEngine->DestroyScriptThread(this); }
bool CScriptThread::update()
{
    if (!m_active || !lua()) return false;
    try
    {
        scriptEngine->current_thread(this);
        int l_iErrorCode = lua_resume(lua(), 0);
        if (l_iErrorCode && l_iErrorCode != LUA_YIELD)
        {
            CScriptEngine::print_output(lua(), m_script_name.c_str(), l_iErrorCode);
            CScriptEngine::on_error(lua());
#ifdef DEBUG
            print_stack(lua());
#endif
            m_active = false;
        }
        else
        {
            if (l_iErrorCode != LUA_YIELD)
            {
#ifdef DEBUG
                if (m_current_stack_level)
                {
                    CScriptEngine::print_output(lua(), m_script_name.c_str(), l_iErrorCode);
                    CScriptEngine::on_error(scriptEngine->lua());
                    // print_stack(lua());
                }
#endif
                m_active = false;
#ifdef DEBUG
                scriptEngine->script_log(LuaMessageType::Info, "Script %s is finished!", m_script_name.c_str());
#endif
            }
            else
                VERIFY2(!lua_gettop(lua()), "Do not pass any value to coroutine.yield()!");
        }
        scriptEngine->current_thread(nullptr);
    }
    catch (...)
    {
        scriptEngine->current_thread(nullptr);
        scriptEngine->script_log(LuaMessageType::Error, "Script thread failed: %s", m_script_name.c_str());
        m_active = false;
    }
    return m_active;
}
