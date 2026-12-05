package org.openxray;

import java.io.InputStream;
import java.io.IOException;

final class PerformancePolicy {
    private PerformancePolicy() {}

    static final class Profile {
        final String id;
        final int gameFps, menuFps;
        Profile(String id, int gameFps, int menuFps) {
            this.id = id; this.gameFps = gameFps; this.menuFps = menuFps;
        }
        boolean managed() { return gameFps > 0; }
    }

    private static final Profile[] PROFILES = {
        new Profile("game", 0, 0),
        new Profile("battery", 30, 30),
        new Profile("balanced", 45, 30),
        new Profile("smooth", 60, 30),
        new Profile("high_refresh", 90, 60),
        new Profile("maximum", 501, 60)
    };

    static final String[] LABELS = {
        "Keep current (game settings)", "Battery saver (30 / 30)",
        "Balanced (45 / 30)", "Smooth (60 / 30)", "High refresh (90 / 60)",
        "Engine maximum (501 / 60)"
    };

    static Profile profile(int index) {
        return PROFILES[index >= 0 && index < PROFILES.length ? index : 0];
    }

    static int profileIndex(String id) {
        for (int i = 0; i < PROFILES.length; i++) if (PROFILES[i].id.equals(id)) return i;
        return 0;
    }

    static boolean isLimitCommand(String line) {
        if (line == null) return false;
        String t = line.trim();
        for (String key : new String[]{"rs_fps_limit", "rs_fps_limit_in_menu"}) {
            if (t.equals(key) || t.startsWith(key + " ") || t.startsWith(key + "\t")) return true;
        }
        return false;
    }

    static long toMiB(long bytes) { return Math.max(0, bytes) / (1024L * 1024L); }

    interface Check { void run() throws IOException; }

    /** Compare streams with bounded memory, handling uneven short reads. */
    static boolean sameContent(InputStream a, InputStream b, Check check) throws IOException {
        byte[] left = new byte[8192], right = new byte[8192];
        while (true) {
            check.run();
            int x = fill(a, left), y = fill(b, right);
            if (x != y) return false;
            if (x == 0) return true;
            for (int i = 0; i < x; i++) if (left[i] != right[i]) return false;
        }
    }

    private static int fill(InputStream in, byte[] buffer) throws IOException {
        int count = 0;
        while (count < buffer.length) {
            int read = in.read(buffer, count, buffer.length - count);
            if (read < 0) break;
            if (read == 0) {
                int next = in.read();
                if (next < 0) break;
                buffer[count++] = (byte)next;
            } else count += read;
        }
        return count;
    }
}
