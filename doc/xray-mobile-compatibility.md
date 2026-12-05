# Compatibility Update 0.11.0

Base 0.10.0 built successfully; 170 host checks. This update changes the common native Lua engine, not the launcher or gameplay scripts.

Coroutine construction now checks module loading success and registers the Lua state before compiling the entry chunk, so error reporting can find its engine. Failed console chunk compilation/execution restores the prior stack; console source and entry chunks use dynamically sized strings. Inactive coroutines return false instead of asserting. The inherited LUABIND_HAS_BUGS_WITH_LUA_THREADS root retention workaround is intentionally left in place; this is not a comprehensive coroutine memory-leak fix.

Module loading checks fixed buffer boundaries, including namespace header formatting, size arithmetic with trailing-byte capacity, and the 128-byte missing-file cache. Explicit reload bypasses the negative cache. Reinitialization destroys processes before closing the old VM and frees the previous script buffer. Shutdown unregisters the VM. No changes to LuaJIT flags, per-game compatibility settings, original quests, NPC behavior, spawn parsing or level transition semantics.

17 new host C++ policy checks; expected 187 total. Tests cover buffer limits, namespace structure and arithmetic, not execution against real game scripts. Verify all three games on device: new game, original scripts, inventory and dialogues, quest triggers, NPC updates, saving/reloading, level transitions, repeated sessions and Lua errors. Android ARM64 only.
