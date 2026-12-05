package org.openxray;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Host-testable filesystem checks. This is not a decoder for X-Ray archives or saves. */
final class GameDataLayout {
    private static final String[] GROUPS = {"levels", "resources", "localization", "patches", "mp"};

    private GameDataLayout() {}

    static boolean isArchiveName(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.equals("thumbs.db") || lower.endsWith(".vc.db")) return false;
        return lower.matches(".+\\.(?:db|xdb)[0-9]*") || lower.matches("gamedata(?:_mp)?\\.db[a-z]");
    }

    private static void collect(File dir, List<File> out) {
        if (dir == null || !dir.isDirectory()) return;
        File[] files = dir.listFiles((d, name) -> isArchiveName(name));
        if (files != null) {
            for (File file : files) {
                if (file.isFile()) out.add(file);
            }
        }
    }

    static File[] collectArchives(File dir) {
        if (dir == null || !dir.isDirectory()) return new File[0];
        List<File> result = new ArrayList<>();
        collect(dir, result);
        for (String name : GROUPS) collect(new File(dir, name), result);
        result.sort(Comparator.comparing(File::getAbsolutePath));
        return result.toArray(new File[0]);
    }

    static boolean isAutoLoadCommand(String line) {
        if (line == null) return false;
        String text = line.trim();
        return text.equals("load_last_save") || text.startsWith("load_last_save ") || text.startsWith("load_last_save\t");
    }

    static final class Report {
        final String mode;
        final String saveExtension;
        final int archives;
        final int saves;
        final long archiveBytes;
        final List<String> warnings;
        Report(String mode, String saveExtension, int archives, int saves, long bytes, List<String> warnings) {
            this.mode = mode;
            this.saveExtension = saveExtension;
            this.archives = archives;
            this.saves = saves;
            this.archiveBytes = bytes;
            this.warnings = Collections.unmodifiableList(new ArrayList<>(warnings));
        }
        String summary() {
            String result = ("soc".equals(mode) ? "Shadow of Chernobyl" : "cs".equals(mode) ? "Clear Sky" : "CoP") + ": " + archives + " archives (" + archiveBytes / (1024 * 1024) + " MiB), " + saves + " nonempty " + saveExtension + " saves";
            if (!warnings.isEmpty()) result += "\nCheck: " + String.join("; ", warnings);
            return result;
        }
    }

    static Report inspectCop(File root) {
        return inspectModern(root, "cop");
    }

    static Report inspectClearSky(File root) {
        return inspectModern(root, "cs");
    }

    static Report inspectSoc(File root) {
        return inspectModern(root, "soc");
    }

    static Report inspect(File root, String mode) {
        if ("soc".equals(mode)) return inspectSoc(root);
        if ("cs".equals(mode)) return inspectClearSky(root);
        return inspectCop(root);
    }

    private static Report inspectModern(File root, String mode) {
        String extension = "cop".equals(mode) ? ".scop" : ".sav";
        List<String> warnings = new ArrayList<>();
        File[] archives = collectArchives(root);
        long bytes = 0;
        for (File file : archives) bytes += file.length();
        if (root == null || !root.isDirectory()) {
            warnings.add("game directory not found");
            return new Report(mode, extension, 0, 0, 0, warnings);
        }
        if ("soc".equals(mode)) {
            boolean hasRootArchives = false;
            for (File file : archives) {
                if (root.equals(file.getParentFile()) && file.getName().toLowerCase(Locale.ROOT).startsWith("gamedata.db")) hasRootArchives = true;
            }
            if (!hasRootArchives) warnings.add("no root gamedata.db parts (check original SoC installation; alternate layouts may work)");
            if (new File(root, "gamedata/configs").isDirectory()) warnings.add("gamedata/configs exists; SoC uses gamedata/config (not moved)");
        } else {
            for (String name : new String[]{"levels", "resources", "localization"}) {
                List<File> group = new ArrayList<>();
                collect(new File(root, name), group);
                if (group.isEmpty()) warnings.add("no " + name + " archives (may be a flat/repacked install)");
            }
        }
        File saves = new File(root, "_appdata_/savedgames");
        File[] valid = saves.listFiles(file -> file.isFile() && file.canRead()
                && file.length() > 0 && file.getName().endsWith(extension));
        for (String legacy : new String[]{"savedgames", "appdata/savedgames"}) {
            File dir = new File(root, legacy);
            File[] files = dir.listFiles(file -> file.isFile() && file.getName().endsWith(extension));
            if (files != null && files.length > 0) warnings.add("legacy saves in " + legacy + " (not auto-moved)");
        }
        if (!"cop".equals(mode)) {
            File[] other = saves.listFiles(file -> file.isFile() && file.getName().endsWith(".scop"));
            if (other != null && other.length > 0) warnings.add(".scop saves present; " + ("soc".equals(mode) ? "Shadow of Chernobyl" : "Clear Sky") + " normally writes .sav (not converted)");
            if (valid != null) {
                int unusual = 0;
                for (File file : valid) if (!ClearSkyCompatibility.hasEngineSaveHeader(file)) unusual++;
                if (unusual > 0) warnings.add(unusual + " .sav files have an unrecognized engine header; actual load not tested");
            }
        }
        return new Report(mode, extension, archives.length, valid == null ? 0 : valid.length, bytes, warnings);
    }

    static void ensureCopStorage(File root) throws IOException {
        ensureModernStorage(root, "CoP");
    }

    static void ensureClearSkyStorage(File root) throws IOException {
        ensureModernStorage(root, "Clear Sky");
    }

    static void ensureSocStorage(File root) throws IOException {
        ensureModernStorage(root, "Shadow of Chernobyl");
    }

    private static void ensureModernStorage(File root, String title) throws IOException {
        for (String rel : new String[]{"_appdata_", "_appdata_/savedgames", "_appdata_/logs", "_appdata_/screenshots"}) {
            File dir = new File(root, rel);
            if ((!dir.isDirectory() && !dir.mkdirs()) || !dir.canRead() || !dir.canWrite()) {
                throw new IOException(title + " data directory not writable: " + dir);
            }
        }
    }

    static void validateCopFilesystem(String text) throws IOException {
        validateModernFilesystem(text, "CoP", "configs");
    }

    static void validateClearSkyFilesystem(String text) throws IOException {
        validateModernFilesystem(text, "Clear Sky", "configs");
    }

    static void validateSocFilesystem(String text) throws IOException {
        validateModernFilesystem(text, "Shadow of Chernobyl", "config");
    }

    private static void validateModernFilesystem(String text, String title, String configFolder) throws IOException {
        Map<String, String[]> aliases = new HashMap<>();
        for (String line : text.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith(";") || trimmed.startsWith("#")) continue;
            int eq = trimmed.indexOf('=');
            if (eq < 0) continue;
            String name = trimmed.substring(0, eq).trim();
            String[] parts = trimmed.substring(eq + 1).split("\\|", -1);
            for (int i = 0; i < parts.length; i++) parts[i] = parts[i].trim().replace('\\', '/');
            aliases.put(name, parts);
        }
        requireAlias(title, aliases, "$app_data_root$", "$fs_root$", "_appdata_");
        requireAlias(title, aliases, "$arch_dir$", "$fs_root$", "");
        requireAlias(title, aliases, "$arch_dir_levels$", "$fs_root$", "levels");
        requireAlias(title, aliases, "$arch_dir_resources$", "$fs_root$", "resources");
        requireAlias(title, aliases, "$arch_dir_localization$", "$fs_root$", "localization");
        requireAlias(title, aliases, "$arch_dir_patches$", "$fs_root$", "patches");
        requireAlias(title, aliases, "$game_arch_mp$", "$fs_root$", "mp");
        requireAlias(title, aliases, "$game_data$", "$fs_root$", "gamedata");
        requireAlias(title, aliases, "$game_config$", "$game_data$", configFolder);
        requireAlias(title, aliases, "$game_scripts$", "$game_data$", "scripts");
        requireAlias(title, aliases, "$game_saves$", "$app_data_root$", "savedgames");
    }

    private static void requireAlias(String title, Map<String, String[]> aliases, String name, String parent, String folder) throws IOException {
        String[] parts = aliases.get(name);
        String location = parts == null || parts.length < 4 ? "" : parts[3].replaceAll("/+$", "");
        if (parts == null || parts.length < 3 || !parent.equals(parts[2]) || !folder.equals(location)) {
            throw new IOException("Missing or incorrect " + title + " filesystem alias: " + name);
        }
    }
}
