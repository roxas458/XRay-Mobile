package org.openxray;
public final class LifecyclePolicyTest {
    private static int cases;
    private static void check(boolean value) {
        if (!value) throw new AssertionError("Lifecycle case " + (cases + 1));
        cases++;
    }
    public static void main(String[] args) {
        LifecyclePolicy p = new LifecyclePolicy();
        check(!p.canInput());
        p.resumed = true;
        p.focused = true;
        check(!p.canInput());
        p.prepared = true;
        check(!p.canInput());
        p.nativeResumed = true;
        check(p.canInput());
        p.focused = false;
        check(!p.canInput());
        p.focused = true;
        check(p.canInput());
        p.resumed = false;
        check(!p.canInput());
        p.nativeResumed = false;
        p.resumed = true;
        check(!p.canInput());
        p.nativeResumed = true;
        check(p.canInput());
        p.failed = true;
        check(!p.canInput());
        p.failed = false;
        p.destroyed = true;
        check(!p.canInput());
        p.resumed = true;
        p.focused = true;
        check(!p.canInput());
        LifecyclePolicy q = new LifecyclePolicy();
        q.prepared = true;
        q.nativeResumed = true;
        check(!q.canInput());
        System.out.println("Mobile lifecycle policy: " + cases + " tests passed");
    }
}
