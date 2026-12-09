#pragma once
#include <unordered_set>

namespace MobileExportPolicy
{
// Only exact callback identity is deduplicated. Different registrars remain
// distinct, even if they happen to expose similarly named Lua classes.
template<class Callback>
class Once
{
    std::unordered_set<Callback> seen;
public:
    bool accept(Callback callback) { return callback && seen.insert(callback).second; }
};
}
