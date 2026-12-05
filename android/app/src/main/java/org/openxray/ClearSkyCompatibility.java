package org.openxray;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Mirrors selected legacy-mode invariants without decoding game content. */
final class ClearSkyCompatibility {
    private ClearSkyCompatibility() {}

    // Mirrors CSavedGameWrapper::valid_saved_game: unsigned marker and ALIFE_VERSION >= 7.
    // Header only: a match does not imply a compatible or intact save.
    static boolean hasEngineSaveHeader(File file) {
        try (FileInputStream in = new FileInputStream(file)) {
            long marker = readU32(in), version = readU32(in);
            return marker == 0xffffffffL && version >= 7;
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    private static long readU32(FileInputStream in) throws IOException {
        long value = 0;
        for (int i = 0; i < 4; i++) {
            int b = in.read();
            if (b < 0) throw new IOException("Short save header");
            value |= (long)b << (i * 8);
        }
        return value;
    }

    private static String uncomment(String line) {
        int comment = line.indexOf(';');
        return (comment < 0 ? line : line.substring(0, comment)).trim();
    }

    private static String key(String line) {
        String value = uncomment(line);
        int eq = value.indexOf('=');
        return eq < 0 ? "" : value.substring(0, eq).trim().toLowerCase(Locale.ROOT);
    }

    private static String value(String line) {
        String text = uncomment(line);
        int eq = text.indexOf('=');
        return eq < 0 ? "" : text.substring(eq + 1).trim().toLowerCase(Locale.ROOT);
    }

    static String prepareConfig(String original) {
        String eol = original.contains("\r\n") ? "\r\n" : "\n";
        List<String> out = new ArrayList<>();
        boolean found = false, inCompat = false, mode = false, slots = false;
        String[] lines = original.split("\\r?\\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (i == lines.length - 1 && line.isEmpty()) continue;
            String trimmed = uncomment(line);
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                if (inCompat) {
                    if (!mode) out.add("game_mode = cs");
                    if (!slots) out.add("minus_one_slot_ordering = true");
                }
                inCompat = "[compatibility]".equalsIgnoreCase(trimmed);
                if (inCompat) { found = true; mode = false; slots = false; }
            } else if (inCompat) {
                String k = key(line);
                if ("game_mode".equals(k) || "minus_one_slot_ordering".equals(k)) {
                    String target = "game_mode".equals(k) ? "cs" : "true";
                    if ("game_mode".equals(k)) mode = true; else slots = true;
                    if (!target.equals(value(line))) {
                        int comment = line.indexOf(';');
                        line = k + " = " + target + (comment < 0 ? "" : " " + line.substring(comment));
                    }
                }
            }
            out.add(line);
        }
        if (!found) {
            out.add("[compatibility]");
            out.add("game_mode = cs");
            out.add("minus_one_slot_ordering = true");
        } else if (inCompat) {
            if (!mode) out.add("game_mode = cs");
            if (!slots) out.add("minus_one_slot_ordering = true");
        }
        return String.join(eol, out) + eol;
    }

    static boolean hasRecommendedLuaConfig(String text) {
        boolean lua = false, nil = false, escapes = false;
        for (String line : text.split("\\r?\\n")) {
            String trimmed = uncomment(line);
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                lua = "[lua_scripting]".equalsIgnoreCase(trimmed);
            } else if (lua) {
                if ("allow_nil_conversion".equals(key(line))) nil = "true".equals(value(line));
                if ("allow_escape_sequences".equals(key(line))) escapes = "false".equals(value(line));
            }
        }
        return nil && escapes;
    }
}
