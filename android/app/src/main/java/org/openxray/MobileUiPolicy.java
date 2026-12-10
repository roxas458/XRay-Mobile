package org.openxray;

/** Pure Java geometry and gesture rules for the Android overlay. */
final class MobileUiPolicy {
    private MobileUiPolicy() {}

    /** Keep legacy sensitivity exactly when the optional mobile mode is disabled. */
    static float pointerScale(boolean nativeMobile, boolean menu, float sensitivity, float height, float safeHeight) {
        if (!nativeMobile) return sensitivity * 720f / Math.max(1f, height);
        // Menu cursor is independent of gameplay sensitivity. Account for cutouts.
        float viewport = Float.isFinite(safeHeight) ? Math.max(1f, safeHeight) : Math.max(1f, height);
        float gain = menu ? 1f : sensitivity;
        return gain * 720f / viewport;
    }

    /** Short labels distinguish visually similar icons and remain inside the target. */
    static String controlCaption(String id) {
        switch (id) {
            case "lmb_main": case "lmb_left": return "FIRE";
            case "rmb_main": return "AIM";
            case "r": return "LOAD";
            case "f": return "USE";
            case "jump": return "JUMP";
            case "crouch": return "DUCK";
            case "sprint": return "RUN";
            case "shift": return "WALK";
            case "inv": case "menu_inv": return "BAG";
            case "pda": case "menu_pda": return "PDA";
            case "menu_back": return "BACK";
            case "menu_select": return "OK";
            case "menu_scroll_up": return "UP";
            case "menu_scroll_down": return "DOWN";
            default: return null;
        }
    }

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

    /** Convert a two-finger gesture into discrete, bounded wheel steps. */
    static final class DialogWheel {
        private float previous, remainder;
        private boolean active;
        void begin(float value) {
            active = Float.isFinite(value);
            previous = value;
            remainder = 0f;
        }
        int move(float value, float step) {
            if (!active || !Float.isFinite(value) || !Float.isFinite(step) || step <= 0f) return 0;
            float delta = value - previous;
            previous = value;
            if (!Float.isFinite(delta)) { remainder = 0f; return 0; }
            remainder += delta;
            int ticks = (int) (remainder / step);
            remainder %= step;
            return Math.max(-3, Math.min(3, ticks));
        }
        void reset() { active = false; remainder = 0f; }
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
