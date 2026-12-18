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
package io.github.faustimangoyt.multicrossplay.config;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * User settings, stored as {@code config/multicrossplay.json}.
 * <p>
 * Every field has a safe default, so the mod works with no setup at all. {@link #sanitize()} repairs any value a user
 * (or a broken file) could set to something invalid, so the rest of the mod can trust these values.
 */
public final class McpConfig {
    public static final int CURRENT_VERSION = 1;
    public static final int DEFAULT_BEDROCK_PORT = 19132;
    public static final int MIN_PORT = 1024;
    public static final int MAX_PORT = 65535;
    /** The Bedrock port also uses the next one (WebRTC), so it can be at most 65534. */
    public static final int MAX_BEDROCK_PORT = MAX_PORT - 1;
    private static final Pattern HOST_KEY = Pattern.compile("^[a-z0-9.\\-:\\[\\]]{1,253}$");

    /** Schema version of this file. */
    public int configVersion = CURRENT_VERSION;

    /** Let Bedrock players join when a world is opened to LAN (and on a dedicated server). */
    public boolean crossplayEnabled = true;

    /** Preferred Bedrock port (UDP for RakNet, TCP for NetherNet signaling). The next free port is used if it is busy. */
    public int bedrockPort = DEFAULT_BEDROCK_PORT;

    /** Show your world in the Friends tab of Bedrock (all consoles and phones). Needs a one-time Xbox sign-in. */
    public boolean xboxBroadcast = true;

    /** Also show compatible (Geyser) servers you are playing on in the Friends tab, so Bedrock friends can follow you. */
    public boolean broadcastServers = true;

    /** Ask the router to forward the Bedrock ports automatically (UPnP), so friends outside your network can join. */
    public boolean upnp = true;

    /**
     * Keep Xbox achievements unlocking for Bedrock players in crossplay worlds (and on dedicated servers with this mod).
     * Geyser then tells their console or phone that cheats are off; Java commands still work for everyone allowed to use
     * them.
     */
    public boolean bedrockAchievements = true;

    /** Bedrock has no "swap with off hand" key (Java's F): any emote swaps the main-hand and off-hand items. */
    public boolean emoteSwapsHands = true;

    /** Add the "Open to LAN" button to the pause menu. */
    public boolean pauseMenuButton = true;

    /** Show a toast when a Bedrock player joins or leaves. */
    public boolean joinToasts = true;

    /** Advanced: Bedrock port of servers whose Bedrock port is not detected automatically ("host" or "host:javaPort" -> port). */
    public Map<String, Integer> serverBedrockPorts = new LinkedHashMap<>();

    /**
     * Repairs every invalid value in place.
     *
     * @return true if something had to be changed
     */
    public boolean sanitize() {
        boolean changed = false;
        if (configVersion != CURRENT_VERSION) {
            configVersion = CURRENT_VERSION;
            changed = true;
        }
        if (!isValidBedrockPort(bedrockPort)) {
            bedrockPort = DEFAULT_BEDROCK_PORT;
            changed = true;
        }
        if (serverBedrockPorts == null) {
            serverBedrockPorts = new LinkedHashMap<>();
            changed = true;
        } else {
            Map<String, Integer> clean = new LinkedHashMap<>();
            for (Map.Entry<String, Integer> entry : serverBedrockPorts.entrySet()) {
                String key = normalizeHostKey(entry.getKey());
                Integer port = entry.getValue();
                if (key != null && port != null && isValidPort(port) && clean.size() < 256) {
                    clean.put(key, port);
                }
            }
            if (!clean.equals(serverBedrockPorts)) {
                serverBedrockPorts = clean;
                changed = true;
            }
        }
        return changed;
    }

    public static boolean isValidPort(int port) {
        return port >= MIN_PORT && port <= MAX_PORT;
    }

    public static boolean isValidBedrockPort(int port) {
        return port >= MIN_PORT && port <= MAX_BEDROCK_PORT;
    }

    /**
     * @return a lower-case host key, or null if it is not a plausible host name, IP or host:port
     */
    public static String normalizeHostKey(String key) {
        if (key == null) {
            return null;
        }
        String normalized = key.trim().toLowerCase(Locale.ROOT);
        return HOST_KEY.matcher(normalized).matches() ? normalized : null;
    }

    public McpConfig copy() {
        McpConfig copy = new McpConfig();
        copy.configVersion = configVersion;
        copy.crossplayEnabled = crossplayEnabled;
        copy.bedrockPort = bedrockPort;
        copy.xboxBroadcast = xboxBroadcast;
        copy.broadcastServers = broadcastServers;
        copy.upnp = upnp;
        copy.bedrockAchievements = bedrockAchievements;
        copy.emoteSwapsHands = emoteSwapsHands;
        copy.pauseMenuButton = pauseMenuButton;
        copy.joinToasts = joinToasts;
        copy.serverBedrockPorts = new LinkedHashMap<>(serverBedrockPorts);
        return copy;
    }
}
