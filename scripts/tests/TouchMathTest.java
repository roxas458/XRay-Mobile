package org.openxray;

public final class TouchMathTest {
    private static int cases;
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Touch case " + (cases + 1));
        cases++;
    }
    public static void main(String[] args) {
        check("soc".equals(TouchMath.mode(null)));
        check("soc".equals(TouchMath.mode("invalid")));
        check("cs".equals(TouchMath.mode("cs")));
        check("cop".equals(TouchMath.mode("cop")));
        check(TouchMath.clamp(Float.NaN, 0, 1, .5f) == .5f);
        check(TouchMath.clamp(2, 0, 1, .5f) == 1);
        check(!TouchMath.direction(.20f, .25f, false));
        check(TouchMath.direction(.20f, .25f, true));
        check(TouchMath.direction(.30f, .25f, false));
        check(!TouchMath.direction(-.30f, .25f, true));
        check(!TouchMath.direction(.10f, .25f, true));
        check(TouchMath.updateMask(1, 2, true) == 3);
        check(TouchMath.updateMask(3, 1, false) == 2);
        check(TouchMath.updateMask(1, 1, true) == 1);
        check(TouchMath.insideCircle(10, 10, 10, 10, 5));
        check(TouchMath.insideCircle(15, 10, 10, 10, 5));
        check(!TouchMath.insideCircle(15, 15, 10, 10, 5));
        check(!TouchMath.insideCircle(10, 10, 10, 10, 0));
        check(!TouchMath.insideCircle(Float.NaN, 10, 10, 10, 5));
        check(TouchMath.context(0) == TouchMath.CONTEXT_GAME);
        check(TouchMath.context(1) == TouchMath.CONTEXT_MAIN_MENU);
        check(TouchMath.context(2) == TouchMath.CONTEXT_DIALOG);
        check(TouchMath.context(-1) == TouchMath.CONTEXT_GAME);
        check(TouchMath.context(3) == TouchMath.CONTEXT_INVENTORY);
        check(TouchMath.context(4) == TouchMath.CONTEXT_PDA);
        check(TouchMath.context(5) == TouchMath.CONTEXT_GAME);
        check(TouchMath.effectiveContext(3, false) == TouchMath.CONTEXT_DIALOG);
        check(TouchMath.effectiveContext(4, false) == TouchMath.CONTEXT_DIALOG);
        check(TouchMath.effectiveContext(3, true) == TouchMath.CONTEXT_INVENTORY);
        check(TouchMath.effectiveContext(4, true) == TouchMath.CONTEXT_PDA);
        check(!TouchMath.isItemDialog(TouchMath.CONTEXT_DIALOG));
        check(TouchMath.distanceSquared(3, 4, 0, 0) == 25f);
        check(TouchMath.distanceSquared(1, 1, 1, 1) == 0f);
        TouchMath.MotionAccumulator motion = new TouchMath.MotionAccumulator();
        motion.add(.5f, -.5f);
        check(motion.takeX() == 0 && motion.takeY() == 0);
        motion.add(.5f, -.5f);
        check(motion.takeX() == 1 && motion.takeY() == -1);
        motion.add(2f, 3f);
        motion.reset();
        check(motion.takeX() == 0 && motion.takeY() == 0);
        System.out.println("Touch math: " + cases + " tests passed");
    }
}
