/*
 * MultiCrossPlay++ - Java <-> Bedrock crossplay for Minecraft.
 * Copyright (C) 2026 faustimangoYT
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, version 3.
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details: <https://www.gnu.org/licenses/>.
 */
package io.github.faustimangoyt.multicrossplay.geyser;

import io.github.faustimangoyt.multicrossplay.MultiCrossPlay;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns off Floodgate's anonymous metrics (bStats). Floodgate has no override mechanism, so its config file is either
 * created with metrics off (first launch) or minimally edited: only the {@code enabled} value inside {@code metrics:}.
 */
public final class FloodgateConfigPatcher {
    private static final Pattern METRICS_SECTION = Pattern.compile("metrics:\\s*(#.*)?");
    /** {@code   enabled: true   # comment} with the line ending kept in group 2 */
    private static final Pattern ENABLED_TRUE = Pattern.compile("([ \\t]+enabled:[ \\t]*)true(\\s*(?:#[^\\r\\n]*)?\\r?\\n?)", Pattern.DOTALL);

    private FloodgateConfigPatcher() {
    }

    public static void disableMetrics(Path config) {
        try {
            if (!Files.exists(config)) {
                Files.createDirectories(config.getParent());
                Files.writeString(config, defaultConfig(), StandardCharsets.UTF_8);
                return;
            }
            String content = Files.readString(config, StandardCharsets.UTF_8);
            String patched = withMetricsOff(content);
            if (!patched.equals(content)) {
                Path temp = config.resolveSibling("config.yml.tmp");
                Files.writeString(temp, patched, StandardCharsets.UTF_8);
                Files.move(temp, config, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            MultiCrossPlay.LOGGER.warn("[MultiCrossPlay++] Could not adjust Floodgate metrics setting: {}", e.getMessage());
        }
    }

    /**
     * Sets {@code enabled: false} inside the top-level {@code metrics:} section, keeping every other line (comments,
     * blank lines, inline comments, line endings) exactly as it was.
     */
    static String withMetricsOff(String content) {
        String[] lines = content.split("(?<=\\n)", -1);
        boolean inMetrics = false;
        StringBuilder out = new StringBuilder(content.length());
        for (String line : lines) {
            String body = line.stripTrailing();
            boolean topLevel = !body.isEmpty() && !Character.isWhitespace(body.charAt(0)) && !body.startsWith("#");
            if (topLevel) {
                inMetrics = METRICS_SECTION.matcher(body).matches();
            } else if (inMetrics) {
                Matcher matcher = ENABLED_TRUE.matcher(line);
                if (matcher.matches()) {
                    line = matcher.group(1) + "false" + matcher.group(2);
                }
            }
            out.append(line);
        }
        return out.toString();
    }

    /** Floodgate 2.2.x default config (config-version 3) with metrics disabled. */
    static String defaultConfig() {
        return String.join("\n", List.of(
            "# Created by MultiCrossPlay++ with Floodgate's defaults, except anonymous metrics are off.",
            "key-file-name: key.pem",
            "",
            "# Floodgate prepends a prefix to Bedrock usernames to avoid conflicts with Java usernames",
            "username-prefix: \".\"",
            "",
            "# Should spaces be replaced with '_' in Bedrock usernames?",
            "replace-spaces: true",
            "",
            "disconnect:",
            "  invalid-key: Please connect through the official Geyser",
            "  invalid-arguments-length: Expected {} arguments, got {}. Is Geyser up-to-date?",
            "",
            "player-link:",
            "  enabled: true",
            "  require-link: false",
            "  enable-own-linking: false",
            "  allowed: true",
            "  link-code-timeout: 300",
            "  type: sqlite",
            "  enable-global-linking: true",
            "",
            "metrics:",
            "  enabled: false",
            "  uuid: " + UUID.randomUUID(),
            "",
            "# Do not change this",
            "config-version: 3",
            ""));
    }
}
