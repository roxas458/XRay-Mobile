#include "src/xrGame/ui/MobileTypographyPolicy.h"
#include <cassert>
#include <limits>
#include <iostream>

int main()
{
    using namespace MobileTypographyPolicy;
    assert(CanPromote(16.f, 18.f, 32.f));
    assert(CanPromote(18.f, 25.f, 32.f));
    assert(!CanPromote(18.f, 18.f, 32.f));
    assert(!CanPromote(10.f, 30.f, 32.f));
    assert(!CanPromote(25.f, 33.f, 32.f));
    assert(!CanPromote(0.f, 18.f, 32.f));
    assert(!CanPromote(16.f, std::numeric_limits<float>::quiet_NaN(), 32.f));
    assert(QuestionHeight(13.f) == 34.f);
    assert(QuestionHeight(48.f) == 48.f);
    assert(QuestionHeight(std::numeric_limits<float>::infinity()) == 34.f);
    assert(PromptTop(700.f, 64.f, 768.f) < 700.f);
    assert(PromptTop(100.f, 64.f, 768.f) == 100.f);
    assert(PromptTop(700.f, 900.f, 768.f) == 0.f);
    assert(PromptTop(700.f, 64.f, 0.f) == 700.f);
    std::cout << "Mobile typography: 14 checks passed\n";
}
