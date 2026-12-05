package org.openxray;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Preserve SoC-specific configuration; only normalize the selected game mode. */
final class SocCompatibility {
    private SocCompatibility() {}

    static String prepareConfig(String original) {
        String eol = original.contains("\r\n") ? "\r\n" : "\n";
        String[] lines = original.split("\\r?\\n", -1);
        List<String> out = new ArrayList<>();
        boolean found = false, inCompat = false, modeSet = false;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (i == lines.length - 1 && line.isEmpty()) continue;
            int comment = line.indexOf(';');
            String body = (comment < 0 ? line : line.substring(0, comment)).trim();
            if (body.startsWith("[") && body.endsWith("]")) {
                if (inCompat && !modeSet) out.add("game_mode = soc");
                inCompat = "[compatibility]".equalsIgnoreCase(body);
                if (inCompat) { found = true; modeSet = false; }
            } else if (inCompat) {
                int eq = body.indexOf('=');
                if (eq >= 0 && "game_mode".equals(body.substring(0, eq).trim().toLowerCase(Locale.ROOT))) {
                    modeSet = true;
                    if (!"soc".equals(body.substring(eq + 1).trim())) {
                        line = "game_mode = soc" + (comment < 0 ? "" : " " + line.substring(comment));
                    }
                }
            }
            out.add(line);
        }
        if (!found) {
            out.add("[compatibility]");
            out.add("game_mode = soc");
        } else if (inCompat && !modeSet) out.add("game_mode = soc");
        return String.join(eol, out) + eol;
    }
}
