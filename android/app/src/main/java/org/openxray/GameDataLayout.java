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
        return lower.matches(".+\\.(?:db|xdb)[0-9]*");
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
        final int archives;
        final int saves;
        final long archiveBytes;
        final List<String> warnings;
        Report(int archives, int saves, long bytes, List<String> warnings) {
            this.archives = archives;
            this.saves = saves;
            this.archiveBytes = bytes;
            this.warnings = Collections.unmodifiableList(new ArrayList<>(warnings));
        }
        String summary() {
            String result = "CoP: " + archives + " archives (" + archiveBytes / (1024 * 1024) + " MiB), " + saves + " native .scop saves";
            if (!warnings.isEmpty()) result += "\nCheck: " + String.join("; ", warnings);
            return result;
        }
    }

    static Report inspectCop(File root) {
        List<String> warnings = new ArrayList<>();
        File[] archives = collectArchives(root);
        long bytes = 0;
        for (File file : archives) bytes += file.length();
        if (root == null || !root.isDirectory()) {
            warnings.add("game directory not found");
            return new Report(0, 0, 0, warnings);
        }
        for (String name : new String[]{"levels", "resources", "localization"}) {
            List<File> group = new ArrayList<>();
            collect(new File(root, name), group);
            if (group.isEmpty()) warnings.add("no " + name + " archives (may be a flat/repacked install)");
        }
        File saves = new File(root, "_appdata_/savedgames");
        File[] valid = saves.listFiles(file -> file.isFile() && file.canRead()
                && file.length() > 0 && file.getName().endsWith(".scop"));
        for (String legacy : new String[]{"savedgames", "appdata/savedgames"}) {
            File dir = new File(root, legacy);
            File[] files = dir.listFiles(file -> file.isFile() && file.getName().endsWith(".scop"));
            if (files != null && files.length > 0) warnings.add("legacy saves in " + legacy + " (not auto-moved)");
        }
        return new Report(archives.length, valid == null ? 0 : valid.length, bytes, warnings);
    }

    static void ensureCopStorage(File root) throws IOException {
        for (String rel : new String[]{"_appdata_", "_appdata_/savedgames", "_appdata_/logs", "_appdata_/screenshots"}) {
            File dir = new File(root, rel);
            if ((!dir.isDirectory() && !dir.mkdirs()) || !dir.canRead() || !dir.canWrite()) {
                throw new IOException("CoP data directory not writable: " + dir);
            }
        }
    }

    static void validateCopFilesystem(String text) throws IOException {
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
        requireAlias(aliases, "$app_data_root$", "$fs_root$", "_appdata_");
        requireAlias(aliases, "$arch_dir$", "$fs_root$", "");
        requireAlias(aliases, "$arch_dir_levels$", "$fs_root$", "levels");
        requireAlias(aliases, "$arch_dir_resources$", "$fs_root$", "resources");
        requireAlias(aliases, "$arch_dir_localization$", "$fs_root$", "localization");
        requireAlias(aliases, "$arch_dir_patches$", "$fs_root$", "patches");
        requireAlias(aliases, "$game_arch_mp$", "$fs_root$", "mp");
        requireAlias(aliases, "$game_data$", "$fs_root$", "gamedata");
        requireAlias(aliases, "$game_config$", "$game_data$", "configs");
        requireAlias(aliases, "$game_scripts$", "$game_data$", "scripts");
        requireAlias(aliases, "$game_saves$", "$app_data_root$", "savedgames");
    }

    private static void requireAlias(Map<String, String[]> aliases, String name, String parent, String folder) throws IOException {
        String[] parts = aliases.get(name);
        String location = parts == null || parts.length < 4 ? "" : parts[3].replaceAll("/+$", "");
        if (parts == null || parts.length < 3 || !parent.equals(parts[2]) || !folder.equals(location)) {
            throw new IOException("Missing or incorrect CoP filesystem alias: " + name);
        }
    }
}
