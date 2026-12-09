#include "xrCore/mobile_log_throttle.h"
#include <cassert>
#include <cstdint>
int main()
{
    MobileLogThrottle throttle;
    assert(throttle.allow("hud", "missing", 0));
    assert(!throttle.allow("hud", "missing", 1));
    assert(!throttle.allow("hud", "missing", 29999));
    assert(throttle.allow("hud", "missing", 30000));
    assert(!throttle.allow("hud", "missing", 30001));
    assert(throttle.allow("hud", "another", 30001));
    MobileLogThrottle wrap;
    assert(wrap.allow(nullptr, "texture", UINT32_MAX - 100, 500));
    assert(!wrap.allow(nullptr, "texture", 0, 500));
    assert(wrap.allow(nullptr, "texture", 500, 500));
    return 0;
}
