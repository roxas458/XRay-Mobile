package org.openxray;

import java.io.File;
import java.io.IOException;

/** Pure Java checks shared by the launcher and the native-start gate. */
final class RuntimePreflight {
    private RuntimePreflight() {}

    static int validateGameDirectory(File dir, File[] archives) throws IOException {
        if (dir == null || !dir.isDirectory() || !dir.canRead() || !dir.canWrite()) {
            throw new IOException("Game directory missing or not readable/writable: " + dir);
        }
        int count = 0;
        if (archives != null) {
            for (File archive : archives) {
                requireReadableFile(archive);
                count++;
            }
        }
        if (count == 0) throw new IOException("No game archives in " + dir);
        return count;
    }

    static void requireReadableFile(File file) throws IOException {
        if (file == null || !file.isFile() || !file.canRead() || file.length() == 0) {
            throw new IOException("Missing, empty or unreadable file: " + file);
        }
    }
}
