package org.openxray;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;

public final class ClearSkyCompatibilityTest {
    private static int cases;
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Clear Sky case " + (cases + 1));
        cases++;
    }
    interface Checked { void run() throws IOException; }
    private static void rejects(Checked task) throws IOException {
        try { task.run(); } catch (IOException expected) { cases++; return; }
        throw new AssertionError("Expected IOException");
    }

    public static void main(String[] args) throws IOException {
        String cfg = new String(Files.readAllBytes(new File("res/cs/gamedata/configs/openxray.ltx").toPath()), StandardCharsets.UTF_8);
        check(ClearSkyCompatibility.prepareConfig(cfg).equals(cfg));
        check(ClearSkyCompatibility.hasRecommendedLuaConfig(cfg));
        check(!ClearSkyCompatibility.hasRecommendedLuaConfig(cfg.replace("allow_nil_conversion = true", "allow_nil_conversion = false")));
        String stale = "[compatibility]\ngame_mode = cop ; old\nminus_one_slot_ordering = false\n[custom]\nvalue = 42\n";
        String fixed = ClearSkyCompatibility.prepareConfig(stale);
        check(fixed.contains("game_mode = cs ; old"));
        check(fixed.contains("minus_one_slot_ordering = true"));
        check(fixed.contains("[custom]\nvalue = 42\n"));
        check(fixed.equals(ClearSkyCompatibility.prepareConfig(fixed)));
        check(ClearSkyCompatibility.prepareConfig("[other]\nx=1\n").contains("[compatibility]\ngame_mode = cs\nminus_one_slot_ordering = true"));
        check(ClearSkyCompatibility.prepareConfig("[compatibility]\r\ngame_mode = cs\r\n[other]\r\nx=1\r\n").contains("minus_one_slot_ordering = true\r\n[other]"));
        String fs = new String(Files.readAllBytes(new File("res/cs/fsgame.ltx").toPath()), StandardCharsets.UTF_8);
        GameDataLayout.validateClearSkyFilesystem(fs);
        cases++;
        rejects(() -> GameDataLayout.validateClearSkyFilesystem(fs.replace("configs", "config")));
        rejects(() -> GameDataLayout.validateClearSkyFilesystem(fs.replace("$game_saves$", "$wrong$")));
        Path root = Files.createTempDirectory("cs-data");
        try {
            for (String group : new String[]{"levels", "resources", "localization"}) {
                Files.createDirectory(root.resolve(group));
                Files.write(root.resolve(group).resolve(group + ".db"), new byte[]{1});
            }
            File dir = root.toFile();
            check(GameDataLayout.inspectClearSky(dir).warnings.isEmpty());
            GameDataLayout.ensureClearSkyStorage(dir);
            check(root.resolve("_appdata_/savedgames").toFile().isDirectory());
            Path saves = root.resolve("_appdata_/savedgames");
            byte[] header = {(byte)255,(byte)255,(byte)255,(byte)255,7,0,0,0};
            Path valid = Files.write(saves.resolve("valid.sav"), header);
            Path invalid = Files.write(saves.resolve("invalid.sav"), new byte[]{1});
            Files.createFile(saves.resolve("empty.sav"));
            check(ClearSkyCompatibility.hasEngineSaveHeader(valid.toFile()));
            check(!ClearSkyCompatibility.hasEngineSaveHeader(invalid.toFile()));
            check(!ClearSkyCompatibility.hasEngineSaveHeader(saves.resolve("empty.sav").toFile()));
            check(GameDataLayout.inspectClearSky(dir).saves == 2);
            check(GameDataLayout.inspectClearSky(dir).warnings.size() == 1);
            Files.write(saves.resolve("foreign.scop"), header);
            check(GameDataLayout.inspectClearSky(dir).warnings.size() == 2);
            check(GameDataLayout.inspectCop(dir).saves == 1);
            Files.createDirectories(root.resolve("appdata/savedgames"));
            Files.write(root.resolve("appdata/savedgames/legacy.sav"), header);
            check(GameDataLayout.inspectClearSky(dir).warnings.size() == 3);
            check(Files.exists(root.resolve("appdata/savedgames/legacy.sav")));
            check(GameDataLayout.inspectClearSky(dir).summary().contains("2 nonempty .sav saves"));
        } finally {
            try (java.util.stream.Stream<Path> stream = Files.walk(root)) {
                for (Path path : (Iterable<Path>)stream.sorted(Comparator.reverseOrder())::iterator) Files.deleteIfExists(path);
            }
        }
        System.out.println("Clear Sky compatibility: " + cases + " tests passed");
    }
}
