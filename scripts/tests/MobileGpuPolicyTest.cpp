#include "src/Layers/xrRenderGL/MobileGpuPolicy.h"
#include <cassert>
#include <limits>
#include <iostream>
int main() {
    using namespace MobileGpuPolicy;
    assert(!ValidFormatCount(0) && !ValidFormatCount(-1) && ValidFormatCount(4096) && !ValidFormatCount(4097));
    std::vector<int> formats{0x83F3, 0x8DBB, 0x83F3};
    NormalizeFormats(formats);
    assert(formats.size() == 2 && formats.front() == 0x83F3);
    assert(NativeCompressed(0x9270, false, {}));
    assert(NativeCompressed(0x9279, false, {}));
    assert(!NativeCompressed(0x927A, false, {}));
    assert(NativeCompressed(0x83F0, true, {}));
    assert(!NativeCompressed(0x83F0, false, {}));
    assert(NativeCompressed(0x83F3, false, formats));
    assert(NativeCompressed(0x8DBB, false, formats));
    assert(!NativeCompressed(0x8058, true, formats));
    assert(Anisotropy(16.f, 8.f) == 8.f);
    assert(Anisotropy(0.f, 8.f) == 1.f);
    assert(Anisotropy(4.f, 8.f) == 4.f);
    assert(Anisotropy(4.f, std::numeric_limits<float>::quiet_NaN()) == 1.f);
    assert(ValidRange(8, 8, 16));
    assert(ValidRange(16, 0, 16));
    assert(!ValidRange(17, 0, 16));
    assert(!ValidRange(8, std::numeric_limits<size_t>::max(), 16));
    std::cout << "GPU policy: 18 checks passed\n";
}
