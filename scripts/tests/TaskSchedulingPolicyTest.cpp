#include "src/xrCore/Threading/TaskSchedulingPolicy.hpp"
#include <cassert>
#include <atomic>
#include <thread>
#include <vector>
#include <iostream>
using namespace TaskSchedulingPolicy;
int main(){
    assert(WorkerCount(0)==1 && WorkerCount(1)==1 && WorkerCount(8)==8);
    assert(IdleDelayUs(0)==0 && IdleDelayUs(16)==50 && IdleDelayUs(64)==200);
    BoundedQueue<int,2> q; int a=1,b=2,c=3;
    assert(q.empty() && q.pop()==nullptr);
    assert(q.push(&a)&&q.push(&b)&&!q.push(&c));
    assert(q.size()==2 && q.pop()==&a);
    assert(q.push(&c)&&q.pop()==&b&&q.pop()==&c&&q.empty());
    WorkSignal signal; auto seen=signal.snapshot(); signal.notify();
    signal.wait(seen,[]{return false;});
    std::atomic<bool> stop{false};
    seen=signal.snapshot();
    std::thread sleeper([&]{signal.wait(seen,[&]{return stop.load();});});
    stop.store(true); signal.notify(true); sleeper.join();
    constexpr int n=20000;
    BoundedQueue<int,128> work;
    std::vector<int> values(n);
    std::vector<std::atomic<int>> counts(n);
    for(auto& x:counts)x.store(0);
    std::atomic<int> done{0};
    std::vector<std::thread> threads;
    for(int producer=0;producer<2;++producer)threads.emplace_back([&,producer]{
        for(int i=producer;i<n;i+=2){
            values[i]=i;
            while(!work.push(&values[i]))std::this_thread::yield();
        }
    });
    for(int consumer=0;consumer<4;++consumer)threads.emplace_back([&]{
        while(done.load()<n){
            if(auto* value=work.pop()){counts[*value].fetch_add(1);done.fetch_add(1);}
            else std::this_thread::yield();
        }
    });
    for(auto& thread:threads)thread.join();
    assert(work.empty()&&done.load()==n);
    for(auto& count:counts)assert(count.load()==1);
    std::cout<<"Task policy: FIFO, wakeup, 20000-item concurrent stress passed\n";
}
