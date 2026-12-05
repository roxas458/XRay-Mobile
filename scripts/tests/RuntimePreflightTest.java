package org.openxray;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class RuntimePreflightTest {
    interface Checked { void run() throws IOException; }

    private static void rejects(Checked task) throws IOException {
        try {
            task.run();
            throw new AssertionError("Expected IOException");
        } catch (IOException expected) {}
    }

    public static void main(String[] args) throws IOException {
        Path root = Files.createTempDirectory("xray-runtime-test");
        File dir = root.toFile();
        File valid = root.resolve("gamedata.db0").toFile();
        File empty = root.resolve("gamedata.db1").toFile();
        File missing = root.resolve("missing.db").toFile();
        try {
            Files.write(valid.toPath(), new byte[]{1, 2, 3});
            Files.createFile(empty.toPath());
            if (RuntimePreflight.validateGameDirectory(dir, new File[]{valid}) != 1)
                throw new AssertionError("Valid archive rejected");
            rejects(() -> RuntimePreflight.validateGameDirectory(dir, new File[0]));
            rejects(() -> RuntimePreflight.validateGameDirectory(dir, new File[]{valid, empty}));
            rejects(() -> RuntimePreflight.validateGameDirectory(dir, new File[]{missing}));
            rejects(() -> RuntimePreflight.validateGameDirectory(missing, new File[]{valid}));
            rejects(() -> RuntimePreflight.requireReadableFile(dir));
            System.out.println("Runtime preflight: 6 tests passed");
        } finally {
            Files.deleteIfExists(empty.toPath());
            Files.deleteIfExists(valid.toPath());
            Files.deleteIfExists(root);
        }
    }
}
