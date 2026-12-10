#include "src/xrCore/Memory/MobileResourcePolicy.h"
#include <cassert>
#include <iostream>
#include <vector>
int main() {
    using namespace MobileResourcePolicy;
    std::size_t bytes=0;
    assert(RgbaBytes(1920,1080,bytes)&&bytes==8294400);
    assert(!RgbaBytes(0,1080,bytes)&&bytes==0);
    assert(!RgbaBytes(1,0,bytes));
    assert(!RgbaBytes(UINT32_MAX,UINT32_MAX,bytes));
    assert(SaturatingAdd(10,20)==30);
    assert(SaturatingAdd(UINT32_MAX-1,2)==UINT32_MAX);
    assert(SaturatingAdd(UINT32_MAX,0)==UINT32_MAX);
    assert(PixelIndex(0,0,5)==0);
    assert(PixelIndex(2,1,5)==7);
    std::vector<unsigned> pixels(10,0xdeadbeefu);
    for(unsigned y=0;y<2;++y)for(unsigned x=0;x<3;++x) pixels[PixelIndex(x,y,5)]=1;
    assert(pixels[0]==1&&pixels[7]==1);
    assert(pixels[3]==0xdeadbeefu&&pixels[4]==0xdeadbeefu&&pixels[8]==0xdeadbeefu&&pixels[9]==0xdeadbeefu);
    assert(!ReleaseVideoScratch(4u*1024u*1024u));
    assert(ReleaseVideoScratch(4u*1024u*1024u+1));
    std::cout<<"Resource policy: 13 checks passed\n";
}
