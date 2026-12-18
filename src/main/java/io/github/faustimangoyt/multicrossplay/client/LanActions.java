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
package io.github.faustimangoyt.multicrossplay.client;

import io.github.faustimangoyt.multicrossplay.MultiCrossPlay;
import io.github.faustimangoyt.multicrossplay.client.screen.XboxLinkScreen;
import io.github.faustimangoyt.multicrossplay.config.McpConfig;
import io.github.faustimangoyt.multicrossplay.xbox.XboxService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.HttpUtil;

/**
 * One-click "Open to LAN" for Java 26.4+, which otherwise hides LAN hosting inside "World Options...".
 * Uses exactly the vanilla publish path, so World Options, /publish and this button always agree.
 */
public final class LanActions {
    private static boolean askedToLinkThisLaunch;
    private static boolean askedAfterExpiry;

    private LanActions() {
    }

    public static boolean canHost(Minecraft mc) {
        return mc.hasSingleplayerServer() && !mc.isDemo() && mc.getSingleplayerServer() != null;
    }

    public static boolean isOpen(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        return server != null && server.isPublished();
    }

    /**
     * Opens the world to LAN (and, through Geyser, to Bedrock). Returns to the game, or shows the one-time Xbox
     * link screen the first time.
     */
    public static void openLan(Minecraft mc, Screen current) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null || server.isPublished()) {
            return;
        }
        int port = HttpUtil.getAvailablePort();
        //? if >=26.2 {
        boolean ok = server.publishServer(MinecraftServer.MultiplayerScope.LAN, port);
        //?} else {
        /*boolean ok = server.publishServer(server.getDefaultGameType(), false, port);
        *///?}
        if (ok) {
            Component portText = ComponentUtils.copyOnClickText(String.valueOf(port));
            //? if >=26.2 {
            Mc.message(mc, Component.translatable("menu.multiplayerOptions.publish.started.lan", portText));
            //?} else {
            /*Mc.message(mc, Component.translatable("commands.publish.started", portText));
            *///?}
        } else {
            Mc.message(mc, Component.translatable("commands.publish.failed"));
        }
        mc.updateTitle();

        // Back to the game; the one-time Xbox link screen (if needed) is opened by MultiCrossPlayClient for every way of
        // opening LAN (this button, World Options or /publish)
        Mc.setScreen(mc, null);
    }

    /** Called once crossplay hosting started, however LAN was opened. */
    static void onHostingStarted(Minecraft mc) {
        McpConfig config = MultiCrossPlay.config().get();
        XboxService xbox = MultiCrossPlay.runtime().xbox();
        if (config.crossplayEnabled && config.xboxBroadcast && shouldAskToLink(xbox)) {
            // A tick later, so it opens after World Options or the pause menu has closed itself
            mc.execute(() -> mc.execute(() -> Mc.setScreen(mc, new XboxLinkScreen(null, true))));
        }
    }

    /**
     * The Xbox account is linked once for Minecraft, never per world or server. It is asked for again only when it is
     * missing (once per launch, so "Not now" is respected) or when Microsoft invalidated it (once per expiry).
     */
    public static boolean shouldAskToLink(XboxService xbox) {
        if (xbox.state() != XboxService.State.SIGNED_OUT) {
            return false;
        }
        if (xbox.errorKind() == XboxService.ErrorKind.LINK_EXPIRED) {
            if (askedAfterExpiry) {
                return false;
            }
            askedAfterExpiry = true;
            askedToLinkThisLaunch = true;
            return true;
        }
        if (askedToLinkThisLaunch) {
            return false;
        }
        askedToLinkThisLaunch = true;
        return true;
    }

    /** A fresh link: a future expiry may be asked about again. */
    static void linkRenewed() {
        askedAfterExpiry = false;
    }

    public static void closeLan(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null || !server.isPublished()) {
            return;
        }
        //? if >=26.2 {
        if (server.unpublishServer()) {
            Mc.message(mc, Component.translatable("menu.multiplayerOptions.publish.stopped"));
        }
        //?}
        mc.updateTitle();
        Mc.setScreen(mc, null);
    }
}
