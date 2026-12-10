package org.openxray;

/** Pure Java geometry and gesture rules for the Android overlay. */
final class MobileUiPolicy {
    private MobileUiPolicy() {}

    static final class SafeArea {
        final float left, top, right, bottom;
        SafeArea(int width, int height, int leftInset, int topInset, int rightInset, int bottomInset) {
            float w = Math.max(1, width), h = Math.max(1, height);
            float l = Math.max(0, Math.min(w - 1, leftInset));
            float t = Math.max(0, Math.min(h - 1, topInset));
            float r = w - Math.max(0, Math.min(w - 1, rightInset));
            float b = h - Math.max(0, Math.min(h - 1, bottomInset));
            // Invalid combined insets must not collapse the interactive region.
            left = r > l ? l : 0; right = r > l ? r : w;
            top = b > t ? t : 0; bottom = b > t ? b : h;
        }
        float width() { return right - left; }
        float height() { return bottom - top; }
        float x(float relative) { return left + width() * clamp(relative, 0, 1); }
        float y(float relative) { return top + height() * clamp(relative, 0, 1); }
        float radius(float requested) { return clamp(requested, 0, Math.min(width(), height()) * 0.45f); }
        float fitX(float x, float r) { return clamp(x, left + radius(r), right - radius(r)); }
        float fitY(float y, float r) { return clamp(y, top + radius(r), bottom - radius(r)); }
    }

    private static float clamp(float value, float min, float max) {
        if (!Float.isFinite(value)) return (min + max) / 2;
        return Math.max(min, Math.min(max, value));
    }

    static float fitText(float size, float measured, float available) {
        if (size <= 0 || measured <= 0 || available <= 0) return 0;
        return size * Math.min(1f, available / measured);
    }

    static final class MenuGesture {
        private float startX, startY, slop;
        private long startTime;
        private boolean active, dragged;
        void begin(float x, float y, long time, float threshold) {
            startX = x; startY = y; startTime = time;
            slop = Float.isFinite(threshold) ? Math.max(1f, threshold) : 1f;
            active = true; dragged = false;
        }
        boolean move(float x, float y) {
            if (!active) return false;
            if (Math.hypot(x - startX, y - startY) > slop) dragged = true;
            return dragged;
        }
        boolean isTap(float x, float y, long time) {
            if (!active) return false;
            move(x, y);
            long elapsed = time - startTime;
            return !dragged && elapsed >= 0 && elapsed <= 350;
        }
        void reset() { active = false; dragged = false; }
    }
}
