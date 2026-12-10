package org.openxray;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.LinkedHashMap;
import java.util.Map;

public class TouchLayoutConfig {

    public static final String PREFS_NAME = "openxray_touch_layout";
    private static final String KEY_LAYOUT_JSON = "layout_json";

    public static class ButtonPos {
        public String id;
        public float relX; // 0.0 to 1.0 (relative to screen width)
        public float relY; // 0.0 to 1.0 (relative to screen height)
        public float relRadius; // relative to screen height
        public float customRadius = 0; // if > 0, overrides default radius
        public float opacity = 1f;
        public boolean enabled = true;
        public float radius() { return customRadius > 0 ? customRadius : relRadius; }

        public ButtonPos(String id, float relX, float relY, float relRadius) {
            this.id = id;
            this.relX = relX;
            this.relY = relY;
            this.relRadius = relRadius;
        }

        public ButtonPos copy() {
            ButtonPos cp = new ButtonPos(id, relX, relY, relRadius);
            cp.customRadius = this.customRadius;
            cp.opacity = opacity;
            cp.enabled = enabled;
            return cp;
        }
    }

    public static class LayoutData {
        public float joyRelX;
        public float joyRelY;
        public float joyRelRadius;
        public float joyDeadzone = 0.18f;
        public float joyOpacity = 1f;
        public boolean floatingJoystick = false;
        public boolean invertLookY = false;
        public boolean haptics = true;
        public final Map<String, ButtonPos> buttons = new LinkedHashMap<>();

        public LayoutData copy() {
            LayoutData cp = new LayoutData();
            cp.joyRelX = this.joyRelX;
            cp.joyRelY = this.joyRelY;
            cp.joyRelRadius = this.joyRelRadius;
            cp.joyDeadzone = this.joyDeadzone;
            cp.joyOpacity = joyOpacity;
            cp.floatingJoystick = floatingJoystick;
            cp.invertLookY = invertLookY;
            cp.haptics = haptics;
            for (Map.Entry<String, ButtonPos> entry : this.buttons.entrySet()) {
                cp.buttons.put(entry.getKey(), entry.getValue().copy());
            }
            return cp;
        }
    }

    /**
     * Default positions calculated proportionally for landscape screens.
     */
    private static LayoutData classicLayout() {
        LayoutData ld = new LayoutData();

        // 1. Movement Joystick
        ld.joyRelX = 0.14f;
        ld.joyRelY = 0.78f;
        ld.joyRelRadius = 0.145f;

        float baseRadius = 0.073f;
        float smallRadius = 0.050f;

        // 2. Primary Fire & Aim
        ld.buttons.put("lmb_main", new ButtonPos("lmb_main", 0.91f, 0.73f, baseRadius * 1.35f));
        ld.buttons.put("rmb_main", new ButtonPos("rmb_main", 0.81f, 0.73f, baseRadius * 1.15f));
        ld.buttons.put("lmb_left", new ButtonPos("lmb_left", 0.09f, 0.43f, smallRadius * 1.30f));

        // 3. Q and E (Camera Turn / Lean)
        ld.buttons.put("q", new ButtonPos("q", 0.06f, 0.27f, smallRadius * 1.15f));
        ld.buttons.put("e", new ButtonPos("e", 0.16f, 0.27f, smallRadius * 1.15f));

        // 4. Action buttons (Right side)
        ld.buttons.put("r", new ButtonPos("r", 0.93f, 0.48f, baseRadius * 0.90f));
        ld.buttons.put("f", new ButtonPos("f", 0.82f, 0.48f, baseRadius * 0.90f));
        // Переключение типа патронов (wpn_next, клавиша Y) и подствола (wpn_func, клавиша V)
        ld.buttons.put("ammo", new ButtonPos("ammo", 0.68f, 0.74f, smallRadius * 1.10f));
        ld.buttons.put("gl", new ButtonPos("gl", 0.6f, 0.74f, smallRadius * 1.10f));
        ld.buttons.put("jump", new ButtonPos("jump", 0.94f, 0.91f, baseRadius * 0.95f));
        ld.buttons.put("crouch", new ButtonPos("crouch", 0.83f, 0.91f, baseRadius * 0.95f));
        ld.buttons.put("shift", new ButtonPos("shift", 0.72f, 0.91f, baseRadius * 0.95f));
        ld.buttons.put("sprint", new ButtonPos("sprint", 0.27f, 0.79f, smallRadius * 1.15f));

        // 5. Quick Medical Items (Medkit & Bandage)
        ld.buttons.put("medkit", new ButtonPos("medkit", 0.28f, 0.56f, smallRadius * 1.10f));
        ld.buttons.put("bandage", new ButtonPos("bandage", 0.37f, 0.56f, smallRadius * 1.10f));

        // 6. Weapon Selection 1-6 (Bottom Center)
        ld.buttons.put("wpn_1", new ButtonPos("wpn_1", 0.32f, 0.94f, smallRadius * 0.92f));
        ld.buttons.put("wpn_2", new ButtonPos("wpn_2", 0.39f, 0.94f, smallRadius * 0.92f));
        ld.buttons.put("wpn_3", new ButtonPos("wpn_3", 0.46f, 0.94f, smallRadius * 0.92f));
        ld.buttons.put("wpn_4", new ButtonPos("wpn_4", 0.53f, 0.94f, smallRadius * 0.92f));
        ld.buttons.put("wpn_5", new ButtonPos("wpn_5", 0.6f, 0.94f, smallRadius * 0.92f));
        ld.buttons.put("wpn_6", new ButtonPos("wpn_6", 0.67f, 0.94f, smallRadius * 0.92f));

        // 7. Top Bar System / UI Buttons
        float topY = smallRadius * 1.6f;
        ld.buttons.put("esc", new ButtonPos("esc", 0.05f, topY, smallRadius));
        ld.buttons.put("inv", new ButtonPos("inv", 0.35f, topY, smallRadius));
        ld.buttons.put("pda", new ButtonPos("pda", 0.48f, topY, smallRadius));
        ld.buttons.put("torch", new ButtonPos("torch", 0.61f, topY, smallRadius));
        // Детектор артефактов — видна только в CoP/CS (см. TouchOverlayView.setDetectorEnabled).
        ld.buttons.put("detector", new ButtonPos("detector", 0.72f, topY, smallRadius));
        ld.buttons.put("qsave", new ButtonPos("qsave", 0.85f, topY, smallRadius));
        ld.buttons.put("qload", new ButtonPos("qload", 0.95f, topY, smallRadius));

        ld.buttons.put("zoom_in", new ButtonPos("zoom_in", .73f, .29f, .047f));
        ld.buttons.put("zoom_out", new ButtonPos("zoom_out", .82f, .29f, .047f));
        ld.buttons.put("map", new ButtonPos("map", .48f, .22f, .047f));
        ld.buttons.put("contacts", new ButtonPos("contacts", .57f, .22f, .047f));
        ld.buttons.put("night", new ButtonPos("night", .66f, .22f, .047f));
        ld.buttons.put("menu_scroll_up", new ButtonPos("menu_scroll_up", .95f, .32f, .055f));
        ld.buttons.put("menu_scroll_down", new ButtonPos("menu_scroll_down", .95f, .48f, .055f));
        ld.buttons.put("menu_accept", new ButtonPos("menu_accept", .80f, .90f, .065f));
        ld.buttons.put("menu_back", new ButtonPos("menu_back", .10f, .90f, .075f));
        ld.buttons.put("menu_inv", new ButtonPos("menu_inv", .30f, .90f, .075f));
        ld.buttons.put("menu_pda", new ButtonPos("menu_pda", .50f, .90f, .075f));
        ld.buttons.put("menu_alt", new ButtonPos("menu_alt", .70f, .90f, .075f));
        ld.buttons.put("menu_select", new ButtonPos("menu_select", .90f, .90f, .075f));
        // Keep advanced actions available in the editor without crowding the default HUD.
        for (String id : new String[]{"lmb_left", "q", "e", "ammo", "gl", "shift", "qsave", "qload", "map", "contacts", "night", "menu_accept"})
            ld.buttons.get(id).enabled = false;
        return ld;
    }

    public static LayoutData getDefaultLayout() {
        LayoutData ld = classicLayout();
        ld.joyRelX = .13f;
        ld.joyRelY = .76f;
        ld.joyRelRadius = .135f;
        ld.joyOpacity = .85f;
        place(ld, "lmb_main", .92f, .66f, .095f);
        place(ld, "rmb_main", .82f, .64f, .073f);
        place(ld, "r", .93f, .40f, .060f);
        place(ld, "f", .84f, .42f, .066f);
        place(ld, "jump", .93f, .87f, .064f);
        place(ld, "crouch", .84f, .87f, .064f);
        place(ld, "sprint", .25f, .77f, .060f);
        place(ld, "medkit", .27f, .52f, .050f);
        place(ld, "bandage", .34f, .52f, .050f);
        // Keep the central view open; reserve the upper right for native FPS.
        place(ld, "inv", .34f, .10f, .050f);
        place(ld, "pda", .42f, .10f, .050f);
        place(ld, "torch", .50f, .10f, .050f);
        place(ld, "detector", .58f, .10f, .050f);
        for (int i = 1; i <= 6; i++)
            place(ld, "wpn_" + i, .32f + (i - 1) * .075f, .92f, .045f);
        return ld;
    }

    private static void place(LayoutData layout, String id, float x, float y, float radius) {
        ButtonPos b = layout.buttons.get(id);
        b.relX = x; b.relY = y; b.relRadius = radius;
    }

    public static LayoutData preset(String name) {
        LayoutData ld = "classic".equals(name) ? classicLayout() : getDefaultLayout();
        if ("minimal".equals(name)) {
            for (String id : new String[]{"zoom_in", "zoom_out", "menu_scroll_up", "menu_scroll_down"})
                ld.buttons.get(id).enabled = false;
        } else if ("full".equals(name)) {
            for (ButtonPos bp : ld.buttons.values()) bp.enabled = true;
        } else if ("left".equals(name)) {
            ld.joyRelX = 1f - ld.joyRelX;
            for (ButtonPos bp : ld.buttons.values()) bp.relX = 1f - bp.relX;
        }
        return ld;
    }

    public static LayoutData loadLayout(Context context) {
        return loadLayout(context, "soc");
    }

    public static LayoutData loadLayout(Context context, String mode) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String jsonStr = prefs.getString(KEY_LAYOUT_JSON + "_" + TouchMath.mode(mode),
                prefs.getString(KEY_LAYOUT_JSON, null));

        return decodeLayout(jsonStr);
    }

    public static LayoutData loadProfile(Context context, String mode, int slot) {
        String value = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(profileKey(mode, slot), null);
        return value == null ? null : decodeLayout(value);
    }

    public static void saveProfile(Context context, String mode, int slot, LayoutData layout) {
        writeLayout(context, profileKey(mode, slot), layout);
    }

    private static String profileKey(String mode, int slot) {
        return KEY_LAYOUT_JSON + "_profile_" + TouchMath.mode(mode) + "_" + Math.max(1, Math.min(3, slot));
    }

    private static LayoutData decodeLayout(String jsonStr) {
        LayoutData ld = getDefaultLayout();
        if (jsonStr == null || jsonStr.trim().isEmpty()) {
            return ld;
        }

        try {
            JSONObject root = new JSONObject(jsonStr);
            ld.joyRelX = TouchMath.clamp((float) root.optDouble("joy_x", ld.joyRelX), 0f, 1f, ld.joyRelX);
            ld.joyRelY = TouchMath.clamp((float) root.optDouble("joy_y", ld.joyRelY), 0f, 1f, ld.joyRelY);
            ld.joyRelRadius = TouchMath.clamp((float) root.optDouble("joy_radius", ld.joyRelRadius), 0.08f, 0.24f, ld.joyRelRadius);
            ld.joyDeadzone = TouchMath.clamp((float) root.optDouble("joy_deadzone", ld.joyDeadzone), 0.1f, 0.4f, ld.joyDeadzone);
            ld.joyOpacity = TouchMath.clamp((float) root.optDouble("joy_opacity", 1), .2f, 1f, 1f);
            ld.floatingJoystick = root.optBoolean("floating_joystick", false);
            ld.invertLookY = root.optBoolean("invert_look_y", false);
            ld.haptics = root.optBoolean("haptics", true);
            if (root.has("buttons")) {
                JSONObject btns = root.getJSONObject("buttons");
                for (String id : ld.buttons.keySet()) {
                    if (btns.has(id)) {
                        JSONObject bObj = btns.optJSONObject(id);
                        if (bObj == null) continue;
                        ButtonPos bp = ld.buttons.get(id);
                        if (bp != null) {
                            bp.relX = TouchMath.clamp((float) bObj.optDouble("x", bp.relX), 0f, 1f, bp.relX);
                            bp.relY = TouchMath.clamp((float) bObj.optDouble("y", bp.relY), 0f, 1f, bp.relY);
                            bp.customRadius = TouchMath.clamp((float) bObj.optDouble("radius", bp.radius()), .035f, .18f, bp.radius());
                            bp.opacity = TouchMath.clamp((float) bObj.optDouble("opacity", 1), .2f, 1f, 1f);
                            bp.enabled = bObj.optBoolean("enabled", true);
                        }
                    }
                }
            }
        } catch (Exception e) {
            AppLog.e("TouchLayoutConfig", "Failed to parse saved touch layout json: " + e.getMessage(), e);
        }

        return ld;
    }

    public static void saveLayout(Context context, LayoutData layout) {
        saveLayout(context, "soc", layout);
    }

    public static void saveLayout(Context context, String mode, LayoutData layout) {
        writeLayout(context, KEY_LAYOUT_JSON + "_" + TouchMath.mode(mode), layout);
    }

    private static void writeLayout(Context context, String key, LayoutData layout) {
        try {
            JSONObject root = new JSONObject();
            root.put("joy_x", (double) layout.joyRelX);
            root.put("joy_y", (double) layout.joyRelY);
            root.put("joy_radius", (double) layout.joyRelRadius);
            root.put("joy_deadzone", (double) layout.joyDeadzone);
            root.put("joy_opacity", (double) layout.joyOpacity);
            root.put("floating_joystick", layout.floatingJoystick);
            root.put("invert_look_y", layout.invertLookY);
            root.put("haptics", layout.haptics);

            JSONObject btns = new JSONObject();
            for (Map.Entry<String, ButtonPos> entry : layout.buttons.entrySet()) {
                JSONObject bObj = new JSONObject();
                bObj.put("x", (double) entry.getValue().relX);
                bObj.put("y", (double) entry.getValue().relY);
                bObj.put("radius", (double) entry.getValue().radius());
                bObj.put("opacity", (double) entry.getValue().opacity);
                bObj.put("enabled", entry.getValue().enabled);
                btns.put(entry.getKey(), bObj);
            }
            root.put("buttons", btns);

            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            prefs.edit().putString(key, root.toString()).apply();
            AppLog.i("TouchLayoutConfig", "Saved custom touch layout successfully");
        } catch (Exception e) {
            AppLog.e("TouchLayoutConfig", "Failed to save touch layout: " + e.getMessage(), e);
        }
    }

    public static void resetLayout(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().remove(KEY_LAYOUT_JSON).apply();
        AppLog.i("TouchLayoutConfig", "Reset touch layout to defaults");
    }
}
