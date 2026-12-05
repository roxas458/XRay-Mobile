package org.openxray;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;

public final class GameDataLayoutTest {
    private static int cases;
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("CoP data case " + (cases + 1));
        cases++;
    }
    interface Checked { void run() throws IOException; }
    private static void rejects(Checked task) throws IOException {
        try { task.run(); } catch (IOException expected) { cases++; return; }
        throw new AssertionError("Expected IOException");
    }

    public static void main(String[] args) throws IOException {
        check(GameDataLayout.isArchiveName("gamedata.db0"));
        check(GameDataLayout.isArchiveName("resources.db"));
        check(GameDataLayout.isArchiveName("gamedata.xdb1"));
        check(!GameDataLayout.isArchiveName("Thumbs.db"));
        check(!GameDataLayout.isArchiveName("index.VC.db"));
        check(!GameDataLayout.isArchiveName("gamedata.db.bak"));
        check(GameDataLayout.isAutoLoadCommand("load_last_save"));
        check(GameDataLayout.isAutoLoadCommand("load_last_save\told"));
        check(!GameDataLayout.isAutoLoadCommand("load_last_save_extra"));
        Path root = Files.createTempDirectory("cop-data");
        try {
            for (String group : new String[]{"levels", "resources", "localization"}) {
                Files.createDirectory(root.resolve(group));
                Files.write(root.resolve(group).resolve(group + ".db"), new byte[]{1,2});
            }
            Files.write(root.resolve("extra.xdb"), new byte[]{1});
            Files.write(root.resolve("Thumbs.db"), new byte[]{1});
            Files.createDirectory(root.resolve("fake.db"));
            File dir = root.toFile();
            check(GameDataLayout.collectArchives(dir).length == 4);
            check(GameDataLayout.inspectCop(dir).warnings.isEmpty());
            GameDataLayout.ensureCopStorage(dir);
            check(root.resolve("_appdata_/savedgames").toFile().isDirectory());
            check(root.resolve("_appdata_/logs").toFile().isDirectory());
            Path saves = root.resolve("_appdata_/savedgames");
            Files.write(saves.resolve("valid.scop"), new byte[]{1});
            Files.createFile(saves.resolve("empty.scop"));
            Files.write(saves.resolve("old.sav"), new byte[]{1});
            check(GameDataLayout.inspectCop(dir).saves == 1);
            Files.createDirectories(root.resolve("savedgames"));
            Files.write(root.resolve("savedgames/legacy.scop"), new byte[]{1});
            check(GameDataLayout.inspectCop(dir).warnings.size() == 1);
            check(GameDataLayout.inspectCop(dir).saves == 1);
            check(Files.exists(root.resolve("savedgames/legacy.scop")));
            Files.delete(root.resolve("resources/resources.db"));
            check(GameDataLayout.inspectCop(dir).warnings.size() == 2);
            String cfg = new String(Files.readAllBytes(new File("res/cop/fsgame.ltx").toPath()), StandardCharsets.UTF_8);
            GameDataLayout.validateCopFilesystem(cfg);
            cases++;
            rejects(() -> GameDataLayout.validateCopFilesystem(cfg.replace("savedgames", "wrong")));
            rejects(() -> GameDataLayout.validateCopFilesystem(cfg.replace("$arch_dir_resources$", "$wrong$")));
            rejects(() -> GameDataLayout.validateCopFilesystem(""));
        } finally {
            try (java.util.stream.Stream<Path> stream = Files.walk(root)) {
                for (Path path : (Iterable<Path>)stream.sorted(Comparator.reverseOrder())::iterator) Files.deleteIfExists(path);
            }
        }
        System.out.println("Call of Pripyat data layout: " + cases + " tests passed");
    }
}
