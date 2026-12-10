package org.openxray;
public final class DirectTouchPolicyTest {
    private static void check(boolean b) { if (!b) throw new AssertionError(); }
    public static void main(String[] args) {
        check(DirectTouchPolicy.normalize(0, 1920) == 0);
        check(DirectTouchPolicy.normalize(960, 1920) == .5f);
        check(DirectTouchPolicy.normalize(2400, 2400) == 1);
        check(DirectTouchPolicy.normalize(-4, 1920) == 0);
        check(DirectTouchPolicy.normalize(2500, 2400) == 1);
        check(DirectTouchPolicy.normalize(Float.NaN, 2400) == 0);
        check(DirectTouchPolicy.normalize(10, 0) == 0);
        check(DirectTouchPolicy.BEGIN == 0 && DirectTouchPolicy.WHEEL_DOWN == 8);
        System.out.println("Direct touch Java: 8 checks passed");
    }
}
