package org.openxray;

/** Platform-independent touch input rules used by the overlay and editor. */
final class TouchMath {
    private TouchMath() {}

    static String mode(String value) {
        return "cs".equals(value) || "cop".equals(value) ? value : "soc";
    }

    static float clamp(float value, float min, float max, float fallback) {
        if (Float.isNaN(value) || Float.isInfinite(value)) value = fallback;
        return Math.max(min, Math.min(max, value));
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
