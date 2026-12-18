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

import com.rtm516.mcxboxbroadcast.core.ping.PingUtil;
import io.github.faustimangoyt.multicrossplay.CrossplayRuntime;
import io.github.faustimangoyt.multicrossplay.MultiCrossPlay;
import io.github.faustimangoyt.multicrossplay.config.McpConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

import java.net.InetSocketAddress;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * When the player joins a server that runs Geyser with NetherNet signaling, shows it in their friends' Bedrock Friends
 * tab so friends can follow. Detection is a single, short NetherNet status probe per candidate port; nothing is sent
 * to servers without Geyser beyond that probe.
 */
final class RemoteServerWatcher {
    private static final AtomicInteger GENERATION = new AtomicInteger();

    private RemoteServerWatcher() {
    }

    static void onJoin(Minecraft mc) {
        int generation = GENERATION.incrementAndGet();
        McpConfig config = MultiCrossPlay.config().get();
        CrossplayRuntime runtime = MultiCrossPlay.runtime();
        if (mc.hasSingleplayerServer() || !config.broadcastServers || !config.xboxBroadcast || !runtime.xbox().isSignedIn()) {
            return;
        }
        ServerData server = mc.getCurrentServer();
        if (server == null || server.isLan() || server.ip == null || server.ip.isBlank()) {
            return;
        }
        ServerAddress address = ServerAddress.parseString(server.ip);
        String host = address.getHost();
        int javaPort = address.getPort();
        String displayName = server.name != null && !server.name.isBlank() ? server.name : host;

        Set<Integer> candidates = new LinkedHashSet<>();
        Integer configured = config.serverBedrockPorts.get(host.toLowerCase(Locale.ROOT) + ":" + javaPort);
        if (configured == null) {
            configured = config.serverBedrockPorts.get(host.toLowerCase(Locale.ROOT));
        }
        if (configured != null) {
            candidates.add(configured);
        }
        candidates.add(19132);
        candidates.add(javaPort);

        Thread.ofVirtual().name("MultiCrossPlay server probe").start(() -> {
            for (int port : candidates) {
                if (GENERATION.get() != generation) {
                    return; // The player already left
                }
                try {
                    var pong = PingUtil.ping(new InetSocketAddress(host, port), 3, TimeUnit.SECONDS).join();
                    if (GENERATION.get() != generation) {
                        return;
                    }
                    int pinged = Math.max(1, pong.playerCount());
                    // Live count from the player list this client already receives (no extra traffic to the server)
                    runtime.followServer(host, port, displayName, pong.maxPlayerCount(), () -> {
                        var connection = mc.getConnection();
                        return connection != null ? Math.max(1, connection.getOnlinePlayers().size()) : pinged;
                    });
                    ClientUi.chat(Component.translatable("multicrossplay.chat.following", displayName));
                    return;
                } catch (Exception ignored) {
                    // Not a Geyser NetherNet port, try the next candidate
                }
            }
            MultiCrossPlay.LOGGER.debug("[MultiCrossPlay++] {} does not accept Bedrock players over NetherNet", host);
        });
    }

    static void onDisconnect() {
        GENERATION.incrementAndGet();
        MultiCrossPlay.runtime().stopFollowingServer();
    }
}
