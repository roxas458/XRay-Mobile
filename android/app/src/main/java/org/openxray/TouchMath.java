package org.openxray;

/** Platform-independent touch input rules used by the overlay and editor. */
final class TouchMath {
    private TouchMath() {}

    static final int CONTEXT_GAME = 0, CONTEXT_MAIN_MENU = 1, CONTEXT_DIALOG = 2,
            CONTEXT_INVENTORY = 3, CONTEXT_PDA = 4;

    static int context(int value) {
        return value >= CONTEXT_GAME && value <= CONTEXT_PDA ? value : CONTEXT_GAME;
    }

    // Standard Experience must preserve the RC7.4 three-context behavior.
    static int effectiveContext(int value, boolean nativeMobile) {
        int ctx = context(value);
        return !nativeMobile && isItemDialog(ctx) ? CONTEXT_DIALOG : ctx;
    }

    static boolean isItemDialog(int ctx) {
        return ctx == CONTEXT_INVENTORY || ctx == CONTEXT_PDA;
    }

    static float distanceSquared(float x, float y, float cx, float cy) {
        float dx = x - cx, dy = y - cy;
        return dx * dx + dy * dy;
    }

    static String mode(String value) {
        return "cs".equals(value) || "cop".equals(value) ? value : "soc";
    }

    static float clamp(float value, float min, float max, float fallback) {
        if (Float.isNaN(value) || Float.isInfinite(value)) value = fallback;
        return Math.max(min, Math.min(max, value));
    }

    static boolean insideCircle(float x, float y, float cx, float cy, float radius) {
        if (!(radius > 0f) || !Float.isFinite(radius)) return false;
        float dx = (x - cx) / radius, dy = (y - cy) / radius;
        return dx * dx + dy * dy <= 1f;
    }

    static boolean direction(float axis, float deadzone, boolean held) {
        float threshold = clamp(deadzone, 0.1f, 0.4f, 0.25f) * (held ? 0.75f : 1f);
        return axis > threshold;
    }

    static int updateMask(int current, int mask, boolean held) {
        return held ? current | mask : current & ~mask;
    }

    static final class MotionAccumulator {
        private float x, y;
        void add(float dx, float dy) {
            if (Float.isFinite(dx)) x += dx;
            if (Float.isFinite(dy)) y += dy;
        }
        int takeX() { int value = (int)x; x -= value; return value; }
        int takeY() { int value = (int)y; y -= value; return value; }
        void reset() { x = 0; y = 0; }
    }
}
