package org.openxray;

public final class MobileUiPolicyTest {
    private static int cases;
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Mobile UI case " + (cases + 1));
        cases++;
    }
    public static void main(String[] args) {
        MobileUiPolicy.SafeArea area = new MobileUiPolicy.SafeArea(2400, 1080, 100, 0, 80, 20);
        check(area.width() == 2220);
        check(area.height() == 1060);
        check(area.x(0) == 100);
        check(area.x(1) == 2320);
        check(area.y(1) == 1060);
        check(area.fitX(0, 50) == 150);
        check(area.fitX(2400, 50) == 2270);
        check(area.fitY(0, 50) == 50);
        check(area.fitY(1080, 50) == 1010);
        check(area.radius(10000) == 477);
        check(area.x(-1) == 100);
        check(area.x(2) == 2320);
        MobileUiPolicy.SafeArea bad = new MobileUiPolicy.SafeArea(100, 50, 90, 45, 90, 45);
        check(bad.width() == 100 && bad.height() == 50);
        check(MobileUiPolicy.fitText(20, 100, 50) == 10);
        check(MobileUiPolicy.fitText(20, 30, 50) == 20);
        check(MobileUiPolicy.pointerScale(false, true, 2f, 720, 600) == 2f);
        check(MobileUiPolicy.pointerScale(false, false, 2f, 720, 600) == 2f);
        check(MobileUiPolicy.pointerScale(true, true, 2f, 720, 720) == 1f);
        check(MobileUiPolicy.pointerScale(true, true, 8f, 720, 720) == 1f);
        check(MobileUiPolicy.pointerScale(true, false, 2f, 720, 720) == 2f);
        check(Math.abs(MobileUiPolicy.pointerScale(true, false, 2f, 720, 600) - 2.4f) < .001f);
        check(MobileUiPolicy.pointerScale(true, true, 2f, 720, Float.NaN) == 1f);
        check("USE".equals(MobileUiPolicy.controlCaption("f")));
        check("BAG".equals(MobileUiPolicy.controlCaption("menu_inv")));
        check(MobileUiPolicy.controlCaption("wpn_1") == null);
        MobileUiPolicy.MenuGesture gesture = new MobileUiPolicy.MenuGesture();
        gesture.begin(100, 100, 1000, 10);
        check(!gesture.move(104, 104));
        check(gesture.isTap(104, 104, 1200));
        check(!gesture.isTap(104, 104, 1400));
        check(gesture.move(120, 100));
        check(!gesture.isTap(100, 100, 1250));
        gesture.reset();
        check(!gesture.isTap(100, 100, 1250));
        gesture.begin(0, 0, 500, 10);
        check(!gesture.isTap(0, 0, 499));
        check(!gesture.isTap(20, 0, 550));
        MobileUiPolicy.DialogWheel wheel = new MobileUiPolicy.DialogWheel();
        check(wheel.move(100, 20) == 0);
        wheel.begin(100);
        check(wheel.move(109, 20) == 0);
        check(wheel.move(121, 20) == 1);
        check(wheel.move(99, 20) == -1);
        check(wheel.move(300, 20) == 3);
        check(wheel.move(300, 20) == 0);
        check(wheel.move(Float.NaN, 20) == 0);
        wheel.reset();
        check(wheel.move(0, 20) == 0);
        wheel.begin(50);
        check(wheel.move(40, 0) == 0);
        check(wheel.move(29, 20) == -1);
        System.out.println("Mobile interface policy: " + cases + " tests passed");
    }
}
