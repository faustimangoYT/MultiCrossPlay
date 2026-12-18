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
import io.github.faustimangoyt.multicrossplay.config.McpConfig;
import io.github.faustimangoyt.multicrossplay.net.PortUtil;
import org.geysermc.geyser.configuration.GeyserConfigOverrides;

/**
 * Configures the bundled Geyser through in-memory overrides (never by rewriting the user's Geyser config file) and
 * connects Geyser's lifecycle to MultiCrossPlay++ through the {@link GeyserHost} of this jar.
 * <p>
 * Singleplayer worlds opened to LAN get the full MultiCrossPlay++ setup. On a dedicated server the admin's own Geyser
 * config is respected: only privacy settings (and, where MultiCrossPlay++ runs Geyser itself, the connection to the
 * server) are forced there.
 */
public final class GeyserSetup {
    //? if embedded {
    /*private static final GeyserHost HOST = new io.github.faustimangoyt.multicrossplay.geyser.embedded.EmbeddedGeyserHost();
    *///?} else {
    private static final GeyserHost HOST = new io.github.faustimangoyt.multicrossplay.geyser.mod.ModGeyserHost();
    //?}

    private static volatile int bedrockPort = McpConfig.DEFAULT_BEDROCK_PORT;
    private static volatile int webRtcPort = McpConfig.DEFAULT_BEDROCK_PORT + 1;
    private static volatile boolean hooksAvailable = true;

    private GeyserSetup() {
    }

    public static GeyserHost host() {
        return HOST;
    }

    /** @return the Bedrock port Geyser uses (UDP RakNet + TCP signaling); WebRTC uses this + 1 */
    public static int bedrockPort() {
        return bedrockPort;
    }

    public static int webRtcPort() {
        return webRtcPort;
    }

    /** Called with the ports Geyser really uses (read back from Geyser after it started). */
    public static void portsInUse(int bedrock, int webRtc) {
        if (bedrock > 0) {
            bedrockPort = bedrock;
        }
        if (webRtc > 0) {
            webRtcPort = webRtc;
        }
    }

    /**
     * @return false if the bundled, patched Geyser is not the one that loaded (for example an official Geyser jar in
     * the mods folder replaced it); crossplay hosting then cannot be managed by MultiCrossPlay++.
     */
    public static boolean hooksAvailable() {
        return hooksAvailable;
    }

    public static void applyOverrides(McpConfig config, boolean dedicatedServer) {
        try {
            Class.forName("org.geysermc.geyser.configuration.GeyserConfigOverrides", false, GeyserSetup.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            hooksAvailable = false;
            MultiCrossPlay.LOGGER.error("[MultiCrossPlay++] Another Geyser build replaced the one bundled with MultiCrossPlay++. "
                + "Remove Geyser and Floodgate jars from the mods folder: MultiCrossPlay++ already includes them.");
            return;
        }

        // Privacy, everywhere: no telemetry, no IP logging, no update nags in chat
        GeyserConfigOverrides.set("GEYSER_ENABLE_METRICS", "false");
        GeyserConfigOverrides.set("GEYSER_LOG_PLAYER_IP_ADDRESSES", "false");
        GeyserConfigOverrides.set("GEYSER_NOTIFY_ON_NEW_BEDROCK_UPDATE", "false");

        // Bedrock players keep earning their Xbox achievements in these worlds, like in a Bedrock world without cheats:
        // decided per player when they join, and off for players in Creative (Bedrock's own rule)
        // The config value stays on; the live setting and the player's game mode decide, so the switch applies without a
        // restart (to players who join after the change)
        GeyserConfigOverrides.set("GEYSER_GAMEPLAY_XBOX_ACHIEVEMENTS_ENABLED", "true");
        GeyserConfigOverrides.achievementsPolicy = (session, configured) ->
            MultiCrossPlay.config().get().bedrockAchievements && !"CREATIVE".equals(String.valueOf(session.getGameMode()));

        try {
            HOST.preLaunch(dedicatedServer);
        } catch (LinkageError e) {
            hooksAvailable = false;
            MultiCrossPlay.LOGGER.error("[MultiCrossPlay++] The bundled Geyser could not be set up ({}). "
                + "Remove other Geyser and Floodgate jars from the mods folder: MultiCrossPlay++ already includes them.", e.toString());
            return;
        }

        if (dedicatedServer) {
            return;
        }

        // Identity: Bedrock players sign in with their Xbox account through Floodgate, no Java account needed.
        // Their Xbox login is always verified, so nobody can join with a made-up name.
        GeyserConfigOverrides.set("GEYSER_JAVA_AUTH_TYPE", "floodgate");
        GeyserConfigOverrides.set("GEYSER_ADVANCED_BEDROCK_VALIDATE_BEDROCK_LOGIN", "true");

        // Network: NetherNet (Friends tab, all consoles and phones) + RakNet (LAN games list, direct IP)
        GeyserConfigOverrides.set("GEYSER_BEDROCK_ADDRESS", "0.0.0.0");
        GeyserConfigOverrides.set("GEYSER_BEDROCK_TRANSPORT", "both");
        GeyserConfigOverrides.set("GEYSER_BEDROCK_SIGNALING_MODE", "builtin");
        GeyserConfigOverrides.set("GEYSER_BEDROCK_SIGNALING_STUN_DISCOVERY", "true");
        // No third-party relay: joins go straight to this PC (privacy)
        GeyserConfigOverrides.set("GEYSER_ADVANCED_NXS_ASSISTED_JOINS", "false");

        // Same game for everyone: Bedrock players play the Java world by Java's rules, with as much of Java as Bedrock
        // can show. Bedrock-only advantages are turned off, Java-only content is shown.
        GeyserConfigOverrides.set("GEYSER_GAMEPLAY_DISABLE_BEDROCK_SCAFFOLDING", "true"); // no Bedrock-only fast bridging
        GeyserConfigOverrides.set("GEYSER_GAMEPLAY_NETHER_ROOF_WORKAROUND", "true"); // build above Y127 in the Nether, like Java
        GeyserConfigOverrides.set("GEYSER_GAMEPLAY_COOLDOWN_TYPE", "crosshair"); // Java attack cooldown, visible
        GeyserConfigOverrides.set("GEYSER_GAMEPLAY_COMMAND_SUGGESTIONS", "true"); // every Java command, with suggestions
        GeyserConfigOverrides.set("GEYSER_GAMEPLAY_ENABLE_CUSTOM_CONTENT", "true"); // Java-only blocks and items
        GeyserConfigOverrides.set("GEYSER_GAMEPLAY_ENABLE_INTEGRATED_PACK", "true"); // needed by several of the above
        GeyserConfigOverrides.set("GEYSER_GAMEPLAY_SHOW_COORDINATES", "true"); // like F3 on Java
    }

    /**
     * A world is being opened to LAN: decides whether Geyser starts and picks a free Bedrock port pair for it.
     *
     * @return false when crossplay is switched off in the settings
     */
    public static boolean prepareLanStart() {
        McpConfig current = MultiCrossPlay.config().get();
        if (!current.crossplayEnabled) {
            return false;
        }
        int port = PortUtil.findBedrockPortPair(current.bedrockPort);
        if (port == -1) {
            MultiCrossPlay.LOGGER.warn("[MultiCrossPlay++] No free Bedrock port pair found from {}; trying it anyway", current.bedrockPort);
            port = current.bedrockPort;
        } else if (port != current.bedrockPort) {
            MultiCrossPlay.LOGGER.info("[MultiCrossPlay++] Bedrock port {} is busy, using {} instead", current.bedrockPort, port);
        }
        bedrockPort = port;
        webRtcPort = port + 1;
        GeyserConfigOverrides.set("GEYSER_BEDROCK_PORT", Integer.toString(port));
        GeyserConfigOverrides.set("GEYSER_BEDROCK_WEBRTC_PORT", Integer.toString(port + 1));
        return true;
    }
}
