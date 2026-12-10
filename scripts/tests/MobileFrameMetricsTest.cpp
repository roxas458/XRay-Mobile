#include "src/xrEngine/MobileFrameMetrics.h"
#include <cassert>
#include <iostream>
int main(){
    using namespace MobileFrameMetrics;
    Histogram h;
    assert(h.percentile(95)==0);
    for(int n=0;n<95;++n)h.add(16);
    for(int n=0;n<4;++n)h.add(33);
    h.add(500);
    assert(h.count==100);
    assert(h.percentile(50)==16);
    assert(h.percentile(95)==16);
    assert(h.percentile(96)==33);
    assert(h.percentile(99)==33);
    assert(h.percentile(100)==256);
    assert(h.percentile(0)==16);
    h.reset();
    assert(h.count==0 && h.percentile(99)==0);
    h.add(0);
    assert(h.percentile(99)==0);
    assert(ValidSurface(1920,1080));
    assert(!ValidSurface(0,1080));
    assert(!ValidSurface(1920,-1));
    CadenceRate rate;
    assert(rate.fps()==0.0);
    rate.add(16); rate.add(17); rate.add(17);
    assert(rate.intervals==3 && rate.elapsedMs==50);
    assert(rate.fps()==60.0);
    rate.reset();
    assert(rate.intervals==0 && rate.elapsedMs==0 && rate.fps()==0.0);
    rate.add(0);
    assert(rate.fps()==0.0);
    rate.add(20);
    assert(rate.fps()==100.0);
    std::cout<<"RC9/RC9.8 frame metrics: 19 checks passed\n";
}
