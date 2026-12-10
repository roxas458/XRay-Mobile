package org.openxray;

import java.nio.file.Files;
import java.nio.file.Path;

public final class RenderPolicyTest {
    private static int cases;
    private static void check(boolean value) {
        if (!value) throw new AssertionError("Rendering policy case " + (cases + 1));
        cases++;
    }

    public static void main(String[] args) throws Exception {
        check(RenderPolicy.NATIVE.equals(RenderPolicy.resolve(null, true, true)));
        check(RenderPolicy.NATIVE.equals(RenderPolicy.resolve("unknown", true, true)));
        check(RenderPolicy.NATIVE.equals(RenderPolicy.resolve("native", true, true)));
        check(RenderPolicy.NATIVE.equals(RenderPolicy.resolve("angle_vulkan", false, true)));
        check(RenderPolicy.NATIVE.equals(RenderPolicy.resolve("angle_vulkan", true, false)));
        check(RenderPolicy.ANGLE_VULKAN.equals(RenderPolicy.resolve("angle_vulkan", true, true)));
        check(RenderPolicy.ANGLE_GLES.equals(RenderPolicy.resolve("angle_gles", true, false)));
        check(RenderPolicy.NATIVE.equals(RenderPolicy.resolve("angle_gles", false, false)));
        check(RenderPolicy.widthForHeight(1920, 1080, 480) == 854);
        check(RenderPolicy.widthForHeight(2400, 1080, 480) == 1066);
        check("none".equals(RenderPolicy.graphicsPresetOrDefault(null)));
        check("none".equals(RenderPolicy.graphicsPresetOrDefault("unknown")));
        check("high".equals(RenderPolicy.graphicsPresetOrDefault("high")));
        check("ultra_low".equals(RenderPolicy.graphicsPresetOrDefault("ultra_low")));
        check(java.util.Arrays.equals(RenderPolicy.lowEndResolution(1920, 1080, 0, 0), new int[]{854, 480}));
        check(java.util.Arrays.equals(RenderPolicy.lowEndResolution(1920, 1080, 640, 360), new int[]{640, 360}));
        check(java.util.Arrays.equals(RenderPolicy.lowEndResolution(640, 360, 0, 0), new int[]{640, 360}));
        check(java.util.Arrays.equals(RenderPolicy.lowEndResolution(2400, 1080, 1920, 1080), new int[]{1066, 480}));
        Path dir = Files.createTempDirectory("angle-test");
        Path egl = dir.resolve("libEGL_angle.so");
        Path gles = dir.resolve("libGLESv2_angle.so");
        try {
            check(!RenderPolicy.hasAnglePair(dir.toFile()));
            Files.write(egl, new byte[]{1});
            check(!RenderPolicy.hasAnglePair(dir.toFile()));
            Files.createFile(gles);
            check(!RenderPolicy.hasAnglePair(dir.toFile()));
            Files.write(gles, new byte[]{1});
            check(RenderPolicy.hasAnglePair(dir.toFile()));
        } finally {
            Files.deleteIfExists(egl);
            Files.deleteIfExists(gles);
            Files.deleteIfExists(dir);
        }
        System.out.println("Rendering policy: " + cases + " tests passed");
    }
}
