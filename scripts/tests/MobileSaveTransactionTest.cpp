#include "src/xrCore/Memory/MobileAtomicSave.h"
#include "src/xrGame/mobile_save_policy.h"
#include <cassert>
#include <filesystem>
#include <fstream>
#include <vector>
#include <iterator>
#include <iostream>
using Bytes=std::vector<std::uint8_t>;
void word(Bytes& b, std::uint32_t n) { for(unsigned i=0;i<4;++i)b.push_back((n>>(i*8))&255); }
void chunk(Bytes& b, std::uint32_t id, const Bytes& v) { word(b,id);word(b,v.size());b.insert(b.end(),v.begin(),v.end()); }
Bytes content(const std::string& p) { std::ifstream f(p,std::ios::binary);return Bytes(std::istreambuf_iterator<char>(f),{}); }
int main() {
    using namespace MobileSavePolicy;
    Bytes header;word(header,10);
    Bytes spawn,info{'a',0};info.resize(18);chunk(spawn,0,info);chunk(spawn,1,{});
    Bytes objects;word(objects,1);objects.insert(objects.end(),{4,0,1,0,'a',0,2,0,2,0});
    Bytes b;chunk(b,0,header);chunk(b,5,Bytes(16));chunk(b,1,spawn);chunk(b,2,objects);chunk(b,9,{0});
    auto valid=[](const Bytes& bytes){return Structure({bytes.data(),bytes.size()},10,16,1024,1,2,true);};
    assert(valid(b));
    auto bad=b;bad.pop_back();assert(!valid(bad));
    bad=b;bad[4]=255;assert(!valid(bad));
    bad=b;bad[8]=9;assert(!valid(bad));
    assert(!ObjectPackets({objects.data(),objects.size()},3,1,2,true));
    auto corrupt=objects;corrupt[6]=9;assert(!ObjectPackets({corrupt.data(),corrupt.size()},1024,1,2,true));
    corrupt=objects;corrupt[0]=255;assert(!ObjectPackets({corrupt.data(),corrupt.size()},1024,1,2,true));
    char dir[]="/tmp/xray-save-test-XXXXXX";assert(::mkdtemp(dir));
    const std::string path=std::string(dir)+"/save";
    const Bytes old{1,2,3}, fresh{4,5,6};
    assert(MobileAtomicSave::Write(path.c_str(),old.data(),1,old.data()+1,2));
    assert(content(path)==old);
    assert(!MobileAtomicSave::Write(path.c_str(),fresh.data(),1,nullptr,2));
    assert(content(path)==old);
    assert(MobileAtomicSave::Write(path.c_str(),fresh.data(),1,fresh.data()+1,2));
    assert(content(path)==fresh);
    const auto blocked=std::string(dir)+"/blocked";
    std::filesystem::create_directory(blocked);
    assert(!MobileAtomicSave::Write(blocked.c_str(),fresh.data(),1,fresh.data()+1,2));
    assert(std::filesystem::is_directory(blocked));
    assert(std::distance(std::filesystem::directory_iterator(dir),std::filesystem::directory_iterator{})==2);
    std::filesystem::remove_all(dir);
    std::cout<<"Save transaction and framing: 17 checks passed\n";
}
