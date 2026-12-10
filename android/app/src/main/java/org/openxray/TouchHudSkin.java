package org.openxray;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;

/** Shared vector skin: no bitmaps, per-frame allocations, or additional render surface. */
final class TouchHudSkin {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean nativeMobileExperience;

    void setNativeMobileExperience(boolean enabled) { nativeMobileExperience = enabled; }

    TouchHudSkin() {
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
    }

    private void color(int rgb, int alpha, float opacity, Paint.Style style, float width) {
        paint.setColor((Math.round(alpha * TouchMath.clamp(opacity, 0f, 1f, 1f)) << 24) | rgb);
        paint.setStyle(style);
        paint.setStrokeWidth(width);
    }

    void drawButton(Canvas c, String id, String label, float x, float y, float r,
                    float opacity, boolean pressed, boolean selected) {
        if (!(r > 0)) return;
        c.save();
        c.translate(x, y);
        c.scale(r, r);
        final int accent = pressed || selected ? 0xE1BE78 : 0xE6E7DB;
        color(pressed ? 0x79613B : 0x151B18, pressed ? 195 : 105, opacity, Paint.Style.FILL, 0);
        c.drawCircle(0, 0, .94f, paint);
        color(accent, pressed || selected ? 245 : 140, opacity, Paint.Style.STROKE, selected ? .075f : .042f);
        c.drawCircle(0, 0, .94f, paint);
        color(accent, 240, opacity, Paint.Style.STROKE, .085f);
        String caption = nativeMobileExperience ? MobileUiPolicy.controlCaption(id) : null;
        if (caption != null) {
            // Reserve room inside the same circular touch target for a short label.
            c.save();
            c.translate(0, -.18f);
            c.scale(.72f, .72f);
            drawIcon(c, id, label);
            c.restore();
            color(accent, 245, opacity, Paint.Style.FILL, 0);
            paint.setTextSize(.29f);
            paint.setTextSize(MobileUiPolicy.fitText(.29f, paint.measureText(caption), 1.36f));
            c.drawText(caption, 0, .52f, paint);
        } else {
            drawIcon(c, id, label);
        }
        c.restore();
    }

    void drawJoystick(Canvas c, float x, float y, float tx, float ty, float r, float opacity, boolean active) {
        if (!(r > 0)) return;
        color(0x151B18, 75, opacity, Paint.Style.FILL, 0);
        c.drawCircle(x, y, r, paint);
        color(0xE6E7DB, 125, opacity, Paint.Style.STROKE, Math.max(1f, r * .025f));
        c.drawCircle(x, y, r * .96f, paint);
        c.drawCircle(x, y, r * .65f, paint);
        for (int i = 0; i < 4; i++) {
            c.save(); c.rotate(i * 90f, x, y);
            c.drawLine(x, y - r * .83f, x, y - r * .94f, paint); c.restore();
        }
        color(active ? 0xE1BE78 : 0xD5D8CD, active ? 145 : 85, opacity, Paint.Style.FILL, 0);
        c.drawCircle(tx, ty, r * .38f, paint);
        color(active ? 0xE1BE78 : 0xE6E7DB, 190, opacity, Paint.Style.STROKE, Math.max(1f, r * .035f));
        c.drawCircle(tx, ty, r * .38f, paint);
    }

    private void line(Canvas c, float x, float y, float x2, float y2) {
        c.drawLine(x, y, x2, y2, paint);
    }
    private void arrow(Canvas c, boolean up) {
        float d = up ? -1f : 1f;
        line(c, 0, -d*.45f, 0, d*.44f);
        line(c, 0, d*.44f, -.30f, d*.12f);
        line(c, 0, d*.44f, .30f, d*.12f);
    }
    private void cross(Canvas c) {
        line(c, -.43f, 0, .43f, 0); line(c, 0, -.43f, 0, .43f);
    }
    private void box(Canvas c, float l, float t, float r, float b) {
        c.drawRoundRect(l,t,r,b,.08f,.08f,paint);
    }

    private void drawIcon(Canvas c, String id, String fallback) {
        switch (id) {
            case "lmb_main": case "lmb_left": case "rmb_main":
                c.drawCircle(0,0,.32f,paint);
                line(c,-.52f,0,-.22f,0); line(c,.22f,0,.52f,0);
                line(c,0,-.52f,0,-.22f); line(c,0,.22f,0,.52f); break;
            case "r":
                c.drawArc(-.43f,-.43f,.43f,.43f,-75,285,false,paint);
                line(c,.10f,-.49f,.42f,-.40f); line(c,.42f,-.40f,.38f,-.10f); break;
            case "f": case "menu_select": case "menu_accept":
                line(c,-.44f,.02f,-.13f,.34f); line(c,-.13f,.34f,.45f,-.37f); break;
            case "jump": case "menu_scroll_up": arrow(c,true); break;
            case "crouch": case "menu_scroll_down": arrow(c,false); break;
            case "sprint": case "shift":
                line(c,-.45f,-.25f,-.10f,0); line(c,-.10f,0,-.45f,.25f);
                line(c,.02f,-.25f,.37f,0); line(c,.37f,0,.02f,.25f); break;
            case "q": case "e":
                c.save(); c.rotate("q".equals(id) ? -90 : 90); arrow(c,true); c.restore(); break;
            case "medkit": cross(c); break;
            case "bandage":
                c.save(); c.rotate(-45); box(c,-.47f,-.24f,.47f,.24f);
                line(c,-.13f,-.20f,-.13f,.20f); line(c,.13f,-.20f,.13f,.20f); c.restore(); break;
            case "inv": case "menu_inv":
                box(c,-.38f,-.34f,.38f,.46f); c.drawArc(-.18f,-.56f,.18f,-.18f,180,180,false,paint);
                line(c,-.30f,.04f,.30f,.04f); break;
            case "pda": case "menu_pda":
                box(c,-.32f,-.48f,.32f,.48f); line(c,-.22f,.20f,.22f,.20f); line(c,-.08f,.34f,.08f,.34f); break;
            case "torch":
                box(c,-.18f,-.05f,.18f,.48f); line(c,-.18f,-.05f,-.32f,-.28f);
                line(c,.18f,-.05f,.32f,-.28f); line(c,-.32f,-.28f,.32f,-.28f); line(c,0,-.39f,0,-.54f); break;
            case "detector":
                c.drawCircle(0,0,.45f,paint); c.drawCircle(0,0,.23f,paint); line(c,0,0,.32f,-.32f); break;
            case "esc":
                line(c,-.18f,-.42f,-.18f,.42f); line(c,.18f,-.42f,.18f,.42f); break;
            case "menu_back":
                c.save(); c.rotate(-90); arrow(c,true); c.restore(); break;
            case "zoom_in": case "zoom_out":
                c.drawCircle(-.09f,-.09f,.31f,paint); line(c,.13f,.13f,.43f,.43f);
                line(c,-.27f,-.09f,.09f,-.09f); if ("zoom_in".equals(id)) line(c,-.09f,-.27f,-.09f,.09f); break;
            case "map":
                line(c,-.48f,-.35f,-.16f,-.45f); line(c,-.16f,-.45f,.16f,-.25f);
                line(c,.16f,-.25f,.48f,-.35f); line(c,.48f,-.35f,.48f,.35f);
                line(c,.48f,.35f,.16f,.45f); line(c,.16f,.45f,-.16f,.25f);
                line(c,-.16f,.25f,-.48f,.35f); line(c,-.48f,.35f,-.48f,-.35f);
                line(c,-.16f,-.45f,-.16f,.25f); line(c,.16f,-.25f,.16f,.45f); break;
            case "contacts":
                c.drawCircle(0,-.24f,.18f,paint); c.drawArc(-.38f,-.03f,.38f,.60f,180,180,false,paint); break;
            case "night":
                c.drawArc(-.44f,-.44f,.44f,.44f,55,250,false,paint);
                c.drawArc(-.06f,-.45f,.64f,.25f,85,155,false,paint); break;
            case "qsave": case "qload":
                box(c,-.42f,-.42f,.42f,.42f); c.save(); c.scale(.62f,.62f); arrow(c,"qload".equals(id)); c.restore(); break;
            default:
                // Numbered slots and uncommon actions retain concise labels.
                paint.setStyle(Paint.Style.FILL);
                paint.setTextSize(fallback.length() > 4 ? .35f : .60f);
                if (paint.measureText(fallback) > 1.35f)
                    paint.setTextSize(paint.getTextSize() * 1.35f / paint.measureText(fallback));
                c.drawText(fallback, 0, -(paint.ascent()+paint.descent())*.5f, paint); break;
        }
    }
}
