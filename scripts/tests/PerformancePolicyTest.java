package org.openxray;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;

public final class PerformancePolicyTest {
    private static int cases;
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Performance case " + (cases + 1));
        cases++;
    }
    private static boolean same(byte[] a, byte[] b) throws IOException {
        return PerformancePolicy.sameContent(new ByteArrayInputStream(a), new ByteArrayInputStream(b), () -> {});
    }
    public static void main(String[] args) throws IOException {
        check(!PerformancePolicy.profile(0).managed());
        check(PerformancePolicy.profile(1).gameFps == 30);
        check(PerformancePolicy.profile(2).gameFps == 45);
        check(PerformancePolicy.profile(3).gameFps == 60);
        check(PerformancePolicy.profile(4).gameFps == 90);
        check(PerformancePolicy.profile(5).gameFps == 501);
        check(PerformancePolicy.profile(3).menuFps == 30);
        check(PerformancePolicy.profileIndex("battery") == 1);
        check(PerformancePolicy.profileIndex(null) == 0);
        check(!PerformancePolicy.profile(-1).managed());
        check(!PerformancePolicy.profile(100).managed());
        check(PerformancePolicy.isLimitCommand("rs_fps_limit 30"));
        check(PerformancePolicy.isLimitCommand("  rs_fps_limit_in_menu\t60"));
        check(!PerformancePolicy.isLimitCommand("rs_fps_limit_extra 30"));
        check(!PerformancePolicy.isLimitCommand(";rs_fps_limit 30"));
        check(PerformancePolicy.toMiB(10485760) == 10);
        check(PerformancePolicy.toMiB(-1) == 0);
        check(same(new byte[0], new byte[0]));
        byte[] bytes = new byte[20001];
        Arrays.fill(bytes, (byte)42);
        check(same(bytes, bytes.clone()));
        byte[] altered = bytes.clone();
        altered[19999] = 3;
        check(!same(bytes, altered));
        check(!same(bytes, Arrays.copyOf(bytes, bytes.length - 1)));
        check(PerformancePolicy.sameContent(new ByteArrayInputStream(bytes), new ByteArrayInputStream(bytes) {
            @Override public synchronized int read(byte[] b, int off, int len) {
                return super.read(b, off, Math.min(7, len));
            }
        }, () -> {}));
        boolean cancelled = false;
        try {
            PerformancePolicy.sameContent(new ByteArrayInputStream(bytes), new ByteArrayInputStream(bytes),
                    () -> { throw new IOException("cancelled"); });
        } catch (IOException expected) { cancelled = true; }
        check(cancelled);
        System.out.println("Mobile performance policy: " + cases + " tests passed");
    }
}
