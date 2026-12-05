#include "mobile_save_policy.h"
#include <cassert>
#include <iostream>

int main()
{
    using namespace MobileSavePolicy;
    assert(!hasPayload(0));
    assert(!hasPayload(8));
    assert(!hasPayload(12));
    assert(hasPayload(13));
    assert(validHeader(32, 0xffffffffu, 7, 7, 1024, true));
    assert(!validHeader(8, 0xffffffffu, 7, 7, 1024, true));
    assert(!validHeader(32, 0u, 7, 7, 1024, true));
    assert(!validHeader(32, 0xffffffffu, 6, 7, 1024, true));
    assert(validHeader(32, 0xffffffffu, 8, 7, 1024, true));
    assert(!validHeader(32, 0xffffffffu, 7, 7, 0, true));
    assert(validHeader(32, 0xffffffffu, 7, 7, MaxMobileUnpackedBytes, true));
    assert(!validHeader(32, 0xffffffffu, 7, 7, MaxMobileUnpackedBytes + 1, true));
    assert(validHeader(32, 0xffffffffu, 7, 7, MaxMobileUnpackedBytes + 1, false));
    std::cout << "Native save header policy: 13 tests passed\n";
}
