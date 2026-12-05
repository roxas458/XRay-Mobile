package org.openxray;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

public final class ModLayoutTest {
    private static int cases;
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Mod layout case " + (cases + 1));
        cases++;
    }
    interface Checked { void run() throws IOException; }
    private static void rejects(Checked task) throws IOException {
        try { task.run(); } catch (IOException expected) { cases++; return; }
        throw new AssertionError("Expected IOException");
    }
    public static void main(String[] args) throws IOException {
        check(ModLayout.validName("my-mod_01"));
        check(!ModLayout.validName("../bad"));
        check(!ModLayout.validName("a/b"));
        check(!ModLayout.validName(""));
        check(ModLayout.validRelative("textures/Example.dds", "soc"));
        check(!ModLayout.validRelative("../bad", "soc"));
        check(!ModLayout.validRelative("scripts/../bad", "soc"));
        check(!ModLayout.validRelative("scripts//a.script", "cs"));
        check(!ModLayout.validRelative("config/openxray.ltx", "soc"));
        check(!ModLayout.validRelative("configs/OpenXRay.ltx", "cop"));
        check(!ModLayout.validRelative("configs/test.ltx", "soc"));
        check(!ModLayout.validRelative("config/test.ltx", "cop"));
        check(!ModLayout.validRelative("textures/test.db0", "cop"));
        check(!ModLayout.validRelative("bin/test.so", "cop"));
        check(!ModLayout.validRelative("textures/a\n.dds", "cop"));
        Path root = Files.createTempDirectory("mods-test");
        try {
            check(ModLayout.scan(root.toFile(), "soc", "", () -> {}) == null);
            rejects(() -> ModLayout.scan(root.toFile(), "soc", "missing", () -> {}));
            Path mod = Files.createDirectories(root.resolve("mods/demo/gamedata/textures"));
            Path original = Files.createDirectories(root.resolve("gamedata/textures"));
            Files.write(mod.resolve("a.dds"), new byte[]{1,2});
            Files.write(original.resolve("a.dds"), new byte[]{3});
            Files.write(mod.resolve("b.dds"), new byte[]{4});
            ModLayout.Selection selected = ModLayout.scan(root.toFile(), "soc", "demo", () -> {});
            check(selected.paths.size() == 2);
            check(selected.looseConflicts == 1);
            check(Files.readAllBytes(original.resolve("a.dds"))[0] == 3);
            check(Files.readAllBytes(mod.resolve("a.dds"))[0] == 1);
            check(selected.paths.get(0).equals("textures/a.dds"));
            Files.write(mod.resolve("A.dds"), new byte[]{5});
            rejects(() -> ModLayout.scan(root.toFile(), "soc", "demo", () -> {}));
            Files.delete(mod.resolve("A.dds"));
            Files.createDirectory(mod.resolve("Folder"));
            Files.createDirectory(mod.resolve("folder"));
            rejects(() -> ModLayout.scan(root.toFile(), "soc", "demo", () -> {}));
            Files.delete(mod.resolve("Folder"));
            Files.delete(mod.resolve("folder"));
            rejects(() -> ModLayout.scan(root.toFile(), "soc", "demo", () -> {throw new IOException("cancelled");}));
            Files.createDirectories(root.resolve("mods/empty/gamedata"));
            rejects(() -> ModLayout.scan(root.toFile(), "soc", "empty", () -> {}));
        } finally {
            try (java.util.stream.Stream<Path> stream = Files.walk(root)) {
                for (Path path : (Iterable<Path>)stream.sorted(Comparator.reverseOrder())::iterator) Files.deleteIfExists(path);
            }
        }
        System.out.println("Mobile mod layout: " + cases + " tests passed");
    }
}
