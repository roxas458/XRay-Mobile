package org.openxray;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class ModLayout {
    private ModLayout() {}
    static final int MAX_FILES = 50000;
    static final int MAX_DEPTH = 24;
    interface Check { void run() throws IOException; }

    static boolean validName(String name) {
        return name != null && name.matches("[A-Za-z0-9_-]{1,48}");
    }

    static boolean validRelative(String path, String mode) {
        if (path == null || path.isEmpty() || path.length() >= 240) return false;
        String[] parts = path.split("/", -1);
        for (String part : parts) {
            if (!part.matches("[A-Za-z0-9_][A-Za-z0-9_. -]*") || part.endsWith(".") || part.endsWith(" ")) return false;
        }
        String lower = path.toLowerCase(Locale.ROOT);
        if (lower.equals("config/openxray.ltx") || lower.equals("configs/openxray.ltx")) return false;
        if ("soc".equals(mode) && (lower.equals("configs") || lower.startsWith("configs/"))) return false;
        if (!"soc".equals(mode) && (lower.equals("config") || lower.startsWith("config/"))) return false;
        String leaf = parts[parts.length - 1].toLowerCase(Locale.ROOT);
        return !leaf.matches(".*\\.(db|xdb)[a-z0-9]*") && !leaf.endsWith(".so")
                && !leaf.endsWith(".dll") && !leaf.endsWith(".exe") && !leaf.endsWith(".apk");
    }

    static File validateSelection(File gameDir, String name) throws IOException {
        if (name == null || name.trim().isEmpty()) return null;
        if (!validName(name)) throw new IOException("Invalid mod folder name (letters, digits, underscore or hyphen only)");
        File base = gameDir.getCanonicalFile();
        File root = new File(base, "mods/" + name + "/gamedata");
        if (!root.isDirectory() || !root.canRead()) throw new IOException("Mod gamedata folder not found: " + root);
        if (!root.getCanonicalFile().equals(root)) throw new IOException("Mod folder must not be a symbolic link");
        return root;
    }

    static final class Selection {
        final File root;
        final List<String> paths;
        final int looseConflicts;
        Selection(File root, List<String> paths, int looseConflicts) {
            this.root = root; this.paths = Collections.unmodifiableList(new ArrayList<>(paths)); this.looseConflicts = looseConflicts;
        }
    }

    static Selection scan(File gameDir, String mode, String name, Check check) throws IOException {
        File root = validateSelection(gameDir, name);
        if (root == null) return null;
        File base = new File(gameDir.getCanonicalFile(), "gamedata");
        List<String> files = new ArrayList<>();
        Set<String> normalized = new HashSet<>();
        scanDir(root, "", base, mode, files, normalized, 0, check);
        if (files.isEmpty()) throw new IOException("Mod contains no supported files");
        Collections.sort(files);
        int overlaps = 0;
        for (String path : files) {
            check.run();
            if (new File(base, path.toLowerCase(Locale.ROOT)).exists() || new File(base, path).exists()) overlaps++;
        }
        return new Selection(root, files, overlaps);
    }

    private static void scanDir(File dir, String prefix, File base, String mode, List<String> files,
            Set<String> normalized, int depth, Check check) throws IOException {
        check.run();
        if (depth > MAX_DEPTH) throw new IOException("Mod directory nesting too deep");
        File[] children = dir.listFiles();
        if (children == null) throw new IOException("Cannot list " + dir);
        for (File child : children) {
            check.run();
            if (!child.getCanonicalFile().equals(child.getAbsoluteFile())) throw new IOException("Mod links are not supported: " + child);
            String relative = prefix + child.getName();
            if (!validRelative(relative, mode)) throw new IOException("Unsupported or protected mod path: " + relative);
            // Register directories as well: case-folded file/directory collisions
            // cannot be represented in the native virtual filesystem.
            if (!normalized.add(relative.toLowerCase(Locale.ROOT))) throw new IOException("Case-insensitive mod path conflict: " + relative);
            if (child.isDirectory()) {
                scanDir(child, relative + "/", base, mode, files, normalized, depth + 1, check);
            } else if (child.isFile() && child.canRead()) {
                if (files.size() >= MAX_FILES) throw new IOException("Mod exceeds file count limit");
                if (child.length() > Integer.MAX_VALUE) throw new IOException("Mod file too large: " + relative);
                if (new File(base, relative).getAbsolutePath().getBytes(StandardCharsets.UTF_8).length >= 256)
                    throw new IOException("Mod virtual path exceeds engine limit: " + relative);
                if (child.getAbsolutePath().getBytes(StandardCharsets.UTF_8).length >= 256)
                    throw new IOException("Mod physical path exceeds engine limit: " + relative);
                files.add(relative);
            } else throw new IOException("Unsupported mod entry: " + child);
        }
    }
}
