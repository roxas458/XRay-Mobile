#include "src/xrScriptEngine/mobile_lua_policy.h"
#include <cassert>
#include <limits>
#include <iostream>
int main()
{
    using MobileLuaPolicy::budgetTicks;
    assert(budgetTicks(2.f,1000000)==2000);
    assert(budgetTicks(0.f,1000000)==0);
    assert(budgetTicks(.5f,1000000)==500);
    assert(budgetTicks(-1.f,1000000)==2000);
    assert(budgetTicks(std::numeric_limits<float>::quiet_NaN(),1000000)==2000);
    assert(budgetTicks(std::numeric_limits<float>::infinity(),1000000)==2000);
    assert(budgetTicks(2.f,0)==0);
    assert(budgetTicks(std::numeric_limits<float>::max(),1000000)==UINT64_MAX);
    assert(budgetTicks(1000.f,UINT64_MAX)==UINT64_MAX);
    std::cout<<"Lua time-budget policy: 9 checks passed\n";
}
