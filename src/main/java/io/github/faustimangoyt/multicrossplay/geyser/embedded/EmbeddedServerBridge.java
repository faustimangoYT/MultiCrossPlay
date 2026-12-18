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
package io.github.faustimangoyt.multicrossplay.geyser.embedded;

import io.github.faustimangoyt.multicrossplay.geyser.GeyserSetup;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.SharedConstants;
import net.minecraft.server.MinecraftServer;

/** The Minecraft side of {@link EmbeddedGeyserHost}: server lifecycle and the server's own address. */
public final class EmbeddedServerBridge {
    private EmbeddedServerBridge() {
    }

    static void register(EmbeddedGeyserHost host, boolean dedicatedServer) {
        if (dedicatedServer) {
            ServerLifecycleEvents.SERVER_STARTED.register(server ->
                host.dedicatedServerStarted(server, bindAddress(server), server.getPort(), minecraftVersion()));
        }
        // Integrated servers too: closing the world ends crossplay for it
        ServerLifecycleEvents.SERVER_STOPPING.register(host::serverStopping);
    }

    /** Called by the integrated server mixin once a world is open to LAN. */
    public static void onPublished(MinecraftServer server, int port) {
        if (GeyserSetup.host() instanceof EmbeddedGeyserHost host) {
            host.worldOpenedToLan(server, port, minecraftVersion());
        }
    }

    /** Called by the integrated server mixin once a world stopped being shared (26.2+). */
    public static void onUnpublished(MinecraftServer server) {
        if (GeyserSetup.host() instanceof EmbeddedGeyserHost host) {
            host.worldClosedToLan(server);
        }
    }

    static String minecraftVersion() {
        return SharedConstants.getCurrentVersion().name();
    }

    /** Where Geyser reaches this server: the address it is bound to ("server-ip"), or this machine. */
    private static String bindAddress(MinecraftServer server) {
        String ip = server.getLocalIp();
        return ip == null || ip.isBlank() || "0.0.0.0".equals(ip) || "::".equals(ip) ? "127.0.0.1" : ip;
    }
}
