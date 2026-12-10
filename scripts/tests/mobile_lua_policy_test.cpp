#include "mobile_lua_policy.h"
#include <cassert>
#include <iostream>
#include <string>

int main()
{
    using namespace MobileLuaPolicy;
    assert(cacheable(1, 128));
    assert(cacheable(127, 128));
    assert(!cacheable(128, 128));
    assert(!cacheable(0, 128));
    std::size_t total = 0;
    assert(combinedSize(10, 0, total) && total == 10);
    assert(combinedSize(10, 20, total) && total == 30);
    assert(!combinedSize(10, std::numeric_limits<std::size_t>::max(), total));
    assert(!combinedSize(std::numeric_limits<std::size_t>::max(), 0, total));
    assert(namespaceFits("ui_main_menu", 256, 512, 512));
    assert(namespaceFits("some.module", 256, 512, 512));
    assert(!namespaceFits("", 256, 512, 512));
    assert(!namespaceFits(".module", 256, 512, 512));
    assert(!namespaceFits("module.", 256, 512, 512));
    assert(!namespaceFits("some..module", 256, 512, 512));
    assert(!namespaceFits(std::string(256, 'x'), 256, 512, 512));
    assert(!namespaceFits("a.b.c", 256, 6, 512));
    assert(!namespaceFits("a.b.c", 256, 512, 2));
    assert(callbackFits("main", 256));
    assert(callbackFits("dialogs.actor.check", 256));
    assert(callbackFits(std::string(255, 'x'), 256));
    assert(!callbackFits(std::string(256, 'x'), 256));
    assert(!callbackFits(std::string(256, 'x') + ".main", 256));
    assert(!callbackFits("", 256));
    assert(!callbackFits(".main", 256));
    assert(!callbackFits("module.", 256));
    assert(!callbackFits("module..main", 256));
    std::cout << "Native Lua loading policy: 26 tests passed\n";
}
