package org.openxray;

/** Pure layout policy. All coordinates here are pixels within the safe overlay. */
final class MobileResponsivePolicy {
    private MobileResponsivePolicy() {}

    static final class Rect {
        final float l, t, r, b;
        Rect(float l, float t, float r, float b) {
            this.l = l; this.t = t; this.r = r; this.b = b;
        }
        boolean overlaps(float x, float y, float radius) {
            float cx = Math.max(l, Math.min(r, x));
            float cy = Math.max(t, Math.min(b, y));
            float dx = x - cx, dy = y - cy;
            return dx * dx + dy * dy < radius * radius;
        }
    }

    static Rect[] gameplayRegions(MobileUiPolicy.SafeArea a) {
        // Conservative bounds of stock upper-left minimap and bottom-right status panel.
        return new Rect[] {
            new Rect(a.x(0), a.y(0), a.x(.20f), a.y(.29f)),
            new Rect(a.x(.76f), a.y(.81f), a.x(1), a.y(1))
        };
    }

    static float dialogRadius(MobileUiPolicy.SafeArea a, float radius) {
        return a.radius(Math.min(radius, a.height() * .055f));
    }

    static boolean free(float x, float y, float radius, Rect[] regions) {
        for (Rect region : regions)
            if (region.overlaps(x, y, radius)) return false;
        return true;
    }

    // Pick the nearest feasible point, retaining the original if the screen is too crowded.
    static float[] nearest(MobileUiPolicy.SafeArea a, float x, float y, float radius, Rect[] regions) {
        x = a.fitX(x, radius); y = a.fitY(y, radius);
        if (free(x, y, radius, regions)) return new float[]{x, y};
        float bx = x, by = y, best = Float.POSITIVE_INFINITY;
        for (int iy = 0; iy <= 20; iy++) {
            float cy = a.fitY(a.y(iy / 20f), radius);
            for (int ix = 0; ix <= 32; ix++) {
                float cx = a.fitX(a.x(ix / 32f), radius);
                if (!free(cx, cy, radius, regions)) continue;
                float dx = cx - x, dy = cy - y, d = dx * dx + dy * dy;
                if (d < best) { best = d; bx = cx; by = cy; }
            }
        }
        return new float[]{bx, by};
    }
}
