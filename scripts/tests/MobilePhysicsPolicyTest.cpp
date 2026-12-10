#include "src/xrPhysics/MobilePhysicsPolicy.h"
#include <cassert>
#include <iostream>
int main() {
    using namespace MobilePhysicsPolicy;
    auto p=Plan(0.f,.005f,.01f,4);
    assert(p.valid && p.count==0 && p.remainder==.005f);
    p=Plan(.005f,.005f,.01f,4);
    assert(p.valid && p.count==1 && p.remainder==0.f);
    p=Plan(0.f,.125f,.03125f,2);
    assert(p.valid && p.count==2 && p.remainder==0.f);
    p=Plan(0.f,.125f,.03125f,0);
    assert(p.valid && p.count==4);
    p=Plan(0.f,1e30f,.01f,8);
    assert(p.valid && p.count==8 && p.remainder>=0.f && p.remainder<.01f);
    assert(!Plan(0.f,1e30f,.01f,0).valid);
    assert(!Plan(-1.f,.01f,.01f,4).valid);
    assert(!Plan(0.f,-1.f,.01f,4).valid);
    assert(!Plan(0.f,.01f,0.f,4).valid);
    assert(!Plan(0.f,std::numeric_limits<float>::quiet_NaN(),.01f,4).valid);
    assert(!Plan(std::numeric_limits<float>::max(),std::numeric_limits<float>::max(),.01f,4).valid);
    assert(Estimate(125,0.f,.03125f)==4);
    assert(Estimate(1,.01f,.01f)==0);
    assert(Estimate(UINT32_MAX,0.f,.000001f)==UINT32_MAX);
    assert(ValidMagnitude(1.f,.001f) && !ValidMagnitude(0.f,.001f));
    assert(!ValidMagnitude(std::numeric_limits<float>::infinity(),.001f));
    assert(Finite3(0.f,-1.f,1.f));
    assert(!Finite3(0.f,std::numeric_limits<float>::quiet_NaN(),1.f));
    assert(Estimate(10,0.f,.01f)==1);
    assert(Estimate(1000,0.f,.01f)==100);
    assert(Plan(0.f,.03f,.01f,4).count==3);
    std::cout<<"Physics policy: 21 checks passed\n";
}
