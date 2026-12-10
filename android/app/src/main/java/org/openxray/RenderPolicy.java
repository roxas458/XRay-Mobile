package org.openxray;

import java.io.File;

/** Pure Java selection policy. A selected backend is not a GPU validation result. */
final class RenderPolicy {
    static final String NATIVE = "native";
    static final String ANGLE_VULKAN = "angle_vulkan";
    static final String ANGLE_GLES = "angle_gles";

    private RenderPolicy() {}

    static boolean isAngle(String backend) {
        return ANGLE_VULKAN.equals(backend) || ANGLE_GLES.equals(backend);
    }

    static boolean hasAnglePair(File dir) {
        if (dir == null || !dir.isDirectory()) return false;
        for (String name : new String[]{"libEGL_angle.so", "libGLESv2_angle.so"}) {
            File lib = new File(dir, name);
            if (!lib.isFile() || !lib.canRead() || lib.length() == 0) return false;
        }
        return true;
    }

    static String resolve(String requested, boolean anglePair, boolean vulkanFeature) {
        if (!anglePair) return NATIVE;
        if (ANGLE_VULKAN.equals(requested) && vulkanFeature) return ANGLE_VULKAN;
        if (ANGLE_GLES.equals(requested)) return ANGLE_GLES;
        return NATIVE;
    }

    static String graphicsPresetOrDefault(String saved) {
        if (saved == null) return "none";
        switch (saved) {
            case "none": case "potato": case "minimum": case "low":
            case "balanced": case "high": case "extreme": case "ultra_low":
                return saved;
            default: return "none";
        }
    }

    /** Ultra Low never increases resolution above the display or chosen height. */
    static int[] lowEndResolution(int screenW, int screenH, int selectedW, int selectedH) {
        if (screenW <= 0 || screenH <= 0) { screenW = 854; screenH = 480; }
        int height = Math.min(screenH, 480);
        if (selectedW > 0 && selectedH > 0) {
            if (selectedH <= height && selectedW <= screenW)
                return new int[]{selectedW, selectedH};
            height = Math.min(height, selectedH);
        }
        return new int[]{Math.min(screenW, widthForHeight(screenW, screenH, height)), height};
    }

    static int widthForHeight(int width, int height, int targetHeight) {
        if (width <= 0 || height <= 0 || targetHeight <= 0) throw new IllegalArgumentException("Invalid display dimensions");
        return Math.max(2, 2 * (int)Math.round((double)width * targetHeight / height / 2.0));
    }
}
