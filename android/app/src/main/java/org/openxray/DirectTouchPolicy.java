package org.openxray;

/** Keep action IDs in sync with xrEngine/MobileDirectTouch.h. */
final class DirectTouchPolicy {
    static final int BEGIN = 0, MOVE = 1, PRESS = 2, DRAG_MOVE = 3,
            RELEASE = 4, TAP = 5, CANCEL = 6, WHEEL_UP = 7, WHEEL_DOWN = 8;
    private DirectTouchPolicy() {}
    static float normalize(float pixel, int extent) {
        if (!Float.isFinite(pixel) || extent <= 0) return 0f;
        return Math.max(0f, Math.min(1f, pixel / extent));
    }
}
