#include "mobile_export_policy.h"
#include <cassert>
#include <iostream>

static void first(int*) {}
static void second(int*) {}
static void third(int*) {}

int main()
{
    using Callback = void(*)(int*);
    MobileExportPolicy::Once<Callback> a;
    assert(a.accept(first));
    assert(!a.accept(first));
    assert(a.accept(second));
    assert(!a.accept(second));
    assert(!a.accept(nullptr));
    assert(a.accept(third));
    MobileExportPolicy::Once<Callback> fresh_vm;
    assert(fresh_vm.accept(first));
    assert(fresh_vm.accept(second));
    assert(!fresh_vm.accept(first));
    std::cout << "Native script exporter policy: 9 tests passed\n";
}
