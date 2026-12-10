#pragma once
#include <array>
#include <cstdint>
#include <algorithm>
namespace MobileFrameMetrics {
struct Histogram {
    std::array<std::uint64_t,257> bins{};
    std::uint64_t count{};
    void add(std::uint64_t ms) { ++bins[std::min<std::uint64_t>(ms,256)]; ++count; }
    unsigned percentile(unsigned p) const {
        if (!count) return 0;
        p=std::max(1u,std::min(p,100u));
        auto rank=(count*p+99)/100;
        std::uint64_t seen=0;
        for(unsigned i=0;i<bins.size();++i) { seen+=bins[i]; if(seen>=rank) return i; }
        return 256;
    }
    void reset(){bins.fill(0);count=0;}
};
// Cadence uses intervals between completed gameplay frames, including frame pacing.
struct CadenceRate {
    std::uint64_t intervals{}, elapsedMs{};
    void add(std::uint64_t ms) { ++intervals; elapsedMs += ms; }
    double fps() const { return elapsedMs ? 1000.0 * double(intervals) / double(elapsedMs) : 0.0; }
    void reset() { intervals = elapsedMs = 0; }
};
inline bool ValidSurface(int w,int h){return w>0&&h>0;}
}
