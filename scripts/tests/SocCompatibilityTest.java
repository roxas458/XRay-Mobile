package org.openxray;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;

public final class SocCompatibilityTest {
    private static int cases;
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("SoC case " + (cases + 1));
        cases++;
    }
    interface Checked { void run() throws IOException; }
    private static void rejects(Checked task) throws IOException {
        try { task.run(); } catch (IOException expected) { cases++; return; }
        throw new AssertionError("Expected IOException");
    }

    public static void main(String[] args) throws IOException {
        check(GameDataLayout.isArchiveName("gamedata.db0"));
        check(GameDataLayout.isArchiveName("gamedata.dba"));
        check(GameDataLayout.isArchiveName("gamedata.DBb"));
        check(!GameDataLayout.isArchiveName("gamedata.db.bak"));
        String cfg = new String(Files.readAllBytes(new File("res/soc/gamedata/config/openxray.ltx").toPath()), StandardCharsets.UTF_8);
        check(SocCompatibility.prepareConfig(cfg).equals(cfg));
        String stale = "[compatibility]\ngame_mode = cs ; old\nminus_one_slot_ordering = false\n[lua_scripting]\nallow_nil_conversion = false\n";
        String fixed = SocCompatibility.prepareConfig(stale);
        check(fixed.contains("game_mode = soc ; old"));
        check(fixed.contains("minus_one_slot_ordering = false"));
        check(fixed.contains("allow_nil_conversion = false"));
        check(fixed.equals(SocCompatibility.prepareConfig(fixed)));
        check(SocCompatibility.prepareConfig("[custom]\nx=1\n").contains("[compatibility]\ngame_mode = soc"));
        check(SocCompatibility.prepareConfig("[compatibility]\r\nother=1\r\n[next]\r\n").contains("game_mode = soc\r\n[next]"));
        String fs = new String(Files.readAllBytes(new File("res/soc/fsgame.ltx").toPath()), StandardCharsets.UTF_8);
        GameDataLayout.validateSocFilesystem(fs);
        cases++;
        rejects(() -> GameDataLayout.validateSocFilesystem(fs.replace("config\\", "configs\\")));
        rejects(() -> GameDataLayout.validateSocFilesystem(fs.replace("$game_saves$", "$wrong$")));
        Path root = Files.createTempDirectory("soc-data");
        try {
            File dir = root.toFile();
            check(!GameDataLayout.inspectSoc(dir).warnings.isEmpty());
            Files.write(root.resolve("gamedata.db0"), new byte[]{1});
            Files.write(root.resolve("gamedata.dba"), new byte[]{1});
            check(GameDataLayout.collectArchives(dir).length == 2);
            check(GameDataLayout.inspectSoc(dir).warnings.isEmpty());
            GameDataLayout.ensureSocStorage(dir);
            check(root.resolve("_appdata_/savedgames").toFile().isDirectory());
            byte[] header = {(byte)255,(byte)255,(byte)255,(byte)255,7,0,0,0};
            Files.write(root.resolve("_appdata_/savedgames/valid.sav"), header);
            check(GameDataLayout.inspectSoc(dir).saves == 1);
            Files.write(root.resolve("_appdata_/savedgames/foreign.scop"), header);
            check(GameDataLayout.inspectSoc(dir).warnings.size() == 1);
            Files.createDirectories(root.resolve("gamedata/configs"));
            check(GameDataLayout.inspectSoc(dir).warnings.size() == 2);
            check(Files.exists(root.resolve("_appdata_/savedgames/foreign.scop")));
            check(GameDataLayout.inspectSoc(dir).summary().contains("1 nonempty .sav saves"));
        } finally {
            try (java.util.stream.Stream<Path> stream = Files.walk(root)) {
                for (Path path : (Iterable<Path>)stream.sorted(Comparator.reverseOrder())::iterator) Files.deleteIfExists(path);
            }
        }
        System.out.println("Shadow of Chernobyl compatibility: " + cases + " tests passed");
    }
}
