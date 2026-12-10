#include "src/xrEngine/MobileDirectTouch.h"
#include <cassert>
#include <limits>
#include <iostream>
int main()
{
    using namespace MobileDirectTouch;
    assert(Valid(1, Begin, 0.f, 1.f));
    assert(Valid(4, WheelDown, 1.f, 0.f));
    assert(!Valid(0, Tap, .5f, .5f));
    assert(!Valid(5, Tap, .5f, .5f));
    assert(!Valid(2, 9, .5f, .5f));
    assert(!Valid(2, Tap, -1.f, .5f));
    assert(!Valid(2, Tap, .5f, 1.01f));
    assert(!Valid(2, Tap, std::numeric_limits<float>::quiet_NaN(), .5f));
    assert(IsTagged(Tag | 3u));
    assert(!IsTagged(0xffffffffu));
    assert(Held(Press) && Held(DragMove) && Held(Tap));
    assert(!Held(Release) && !Held(Cancel) && !Held(Move));
    std::cout << "Direct touch C++: 12 checks passed\n";
}
