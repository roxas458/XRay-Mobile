package org.openxray;

/** Density-independent gesture thresholds; the caller owns the touch context. */
final class DirectTouchPolishPolicy {
    static final long FEEDBACK_MS = 180L;
    private DirectTouchPolishPolicy() {}

    static boolean listScrollAllowed(int context) {
        return context == TouchMath.CONTEXT_MAIN_MENU || context == TouchMath.CONTEXT_DIALOG
                || context == TouchMath.CONTEXT_INVENTORY;
    }

    static float feedbackAlpha(long elapsed) {
        if (elapsed < 0L || elapsed >= FEEDBACK_MS) return 0f;
        return 1f - (float) elapsed / FEEDBACK_MS;
    }

    static final class ListScroll {
        private float startX, startY, previousY, remainder;
        private boolean active, scrolling;

        void begin(float x, float y) {
            active = Float.isFinite(x) && Float.isFinite(y);
            scrolling = false;
            startX = x; startY = previousY = y; remainder = 0f;
        }

        int move(float x, float y, float density) {
            if (!active || !Float.isFinite(x) || !Float.isFinite(y)) return 0;
            float dp = Float.isFinite(density) ? Math.max(.5f, density) : 1f;
            float step = 18f * dp;
            if (!scrolling) {
                float dx = Math.abs(x - startX), dy = Math.abs(y - startY);
                if (dy < 14f * dp || dy < dx * 1.25f) return 0;
                scrolling = true;
                previousY = startY;
            }
            float delta = y - previousY;
            previousY = y;
            if (!Float.isFinite(delta)) { remainder = 0f; return 0; }
            // Bound catch-up to avoid a large jump after a delayed event.
            remainder = Math.max(-step * 4f, Math.min(step * 4f, remainder + delta));
            int ticks = (int) (remainder / step);
            remainder -= ticks * step;
            return ticks;
        }

        boolean isScrolling() { return scrolling; }
        void reset() { active = false; scrolling = false; remainder = 0f; }
    }
}
