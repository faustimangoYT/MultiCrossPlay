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
package io.github.faustimangoyt.multicrossplay;

import com.rtm516.mcxboxbroadcast.core.configs.CoreConfig;
import io.github.faustimangoyt.multicrossplay.config.McpConfig;
import io.github.faustimangoyt.multicrossplay.geyser.GeyserSetup;
import io.github.faustimangoyt.multicrossplay.net.UpnpPortMapper;
import io.github.faustimangoyt.multicrossplay.xbox.XboxService;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameType;
import org.geysermc.geyser.api.GeyserApi;
import org.geysermc.geyser.api.event.EventRegistrar;
import org.geysermc.geyser.api.event.bedrock.SessionDisconnectEvent;
import org.geysermc.geyser.api.event.bedrock.SessionJoinEvent;
import org.geysermc.geyser.platform.mod.GeyserModBootstrap;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.IntSupplier;

/**
 * Ties everything together: when Geyser starts (a world was opened to LAN, or a dedicated server started) it forwards
 * the Bedrock ports and publishes the game on Xbox; when Geyser stops it undoes all of it. On the client it also
 * follows the player to compatible servers. Nothing here blocks the game thread.
 */
public final class CrossplayRuntime {
    public enum Mode { IDLE, HOSTING, FOLLOWING_SERVER }

    /** UI hooks (implemented on the client). All calls may come from any thread. */
    public interface Listener {
        default void onStatusChanged() {
        }

        default void onBedrockPlayerJoined(String name) {
        }

        default void onBedrockPlayerLeft(String name) {
        }

        /** Geyser tried to start but is not running (for example the Bedrock port could not be opened). */
        default void onStartFailed() {
        }
    }

    private final XboxService xbox;
    private final UpnpPortMapper upnp;
    private final ScheduledExecutorService network;
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private volatile Mode mode = Mode.IDLE;
    private volatile @Nullable String externalIp;
    private volatile boolean geyserEventsRegistered;
    private @Nullable ScheduledFuture<?> upnpRenewal;

    CrossplayRuntime(XboxService xbox, UpnpPortMapper upnp) {
        this.xbox = xbox;
        this.upnp = upnp;
        this.network = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "MultiCrossPlay Network");
            thread.setDaemon(true);
            return thread;
        });
        xbox.addListener(this::fireStatus);
        MultiCrossPlay.config().addListener(this::onConfigChanged);
    }

    /** Settings changed while playing: switch things off (or on) right away instead of at the next world. */
    private void onConfigChanged(McpConfig old, McpConfig now) {
        if (mode == Mode.HOSTING) {
            if (old.xboxBroadcast && !now.xboxBroadcast) {
                xbox.stopBroadcast();
            } else if (!old.xboxBroadcast && now.xboxBroadcast) {
                publishHostedWorld();
            }
            if (old.upnp && !now.upnp) {
                stopUpnp();
            } else if (!old.upnp && now.upnp) {
                startUpnp();
            }
        }
        if (mode == Mode.FOLLOWING_SERVER && old.broadcastServers && !now.broadcastServers) {
            stopFollowingServer();
        }
        fireStatus();
    }

    public Mode mode() {
        return mode;
    }

    public XboxService xbox() {
        return xbox;
    }

    public @Nullable String externalIp() {
        return externalIp;
    }

    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    private void fireStatus() {
        for (Listener listener : listeners) {
            try {
                listener.onStatusChanged();
            } catch (Throwable t) {
                MultiCrossPlay.LOGGER.debug("[MultiCrossPlay++] Status listener failed", t);
            }
        }
    }

    // ------------------------------------------------------------------ hosting (Geyser lifecycle)

    /** Geyser started: this game is now reachable from Bedrock. */
    public void onGeyserStarted() {
        McpConfig config = MultiCrossPlay.config().get();
        registerGeyserEvents();
        boolean friendsTabReachable = true;
        try {
            // The ports Geyser really uses (on a dedicated server they come from the admin's Geyser config)
            org.geysermc.geyser.GeyserImpl geyser = org.geysermc.geyser.GeyserImpl.getInstance();
            GeyserSetup.portsInUse(GeyserApi.api().bedrockListener().port(), geyser.config().bedrock().webrtcPort());
            var netherNet = geyser.getNetherNetServer();
            friendsTabReachable = netherNet != null && netherNet.isBuiltinSignalingActive();
        } catch (Throwable t) {
            MultiCrossPlay.LOGGER.debug("[MultiCrossPlay++] Could not read Geyser's network state", t);
        }
        mode = Mode.HOSTING;
        if (config.upnp) {
            startUpnp();
        }
        if (!friendsTabReachable) {
            // Showing a game friends cannot join would only frustrate them
            MultiCrossPlay.LOGGER.warn("[MultiCrossPlay++] Geyser's NetherNet is not running, so the world is not shown in the "
                + "Bedrock Friends tab (see the Geyser messages above). Players on your network can still join from LAN Games.");
            for (Listener listener : listeners) {
                try {
                    listener.onStartFailed();
                } catch (Throwable t) {
                    MultiCrossPlay.LOGGER.debug("[MultiCrossPlay++] Listener failed", t);
                }
            }
        } else if (config.xboxBroadcast) {
            publishHostedWorld();
        }
        fireStatus();
    }

    /** Geyser did not come up: nothing is listening for Bedrock players. */
    public void onGeyserStartFailed() {
        MultiCrossPlay.LOGGER.warn("[MultiCrossPlay++] Geyser could not start, so Bedrock players cannot join this world. "
            + "Another program may be using the Bedrock port {}.", GeyserSetup.bedrockPort());
        for (Listener listener : listeners) {
            try {
                listener.onStartFailed();
            } catch (Throwable t) {
                MultiCrossPlay.LOGGER.debug("[MultiCrossPlay++] Listener failed", t);
            }
        }
    }

    private void publishHostedWorld() {
        MinecraftServer server = GeyserModBootstrap.getInstance().getServer();
        if (server == null) {
            return;
        }
        // World data is read on the server thread (this may be called from Geyser's or a settings thread)
        server.execute(() -> publishHostedWorld(server));
    }

    private void publishHostedWorld(MinecraftServer server) {
        if (mode != Mode.HOSTING) {
            return;
        }
        String worldName = sanitizeWorldName(server.isDedicatedServer() ? server.getMotd() : server.getWorldData().getLevelName());
        int maxPlayers = Math.max(2, server.getPlayerList().getMaxPlayers());
        CoreConfig.SessionConfig.SessionInfo.GameMode gameMode = toBroadcastMode(server.getDefaultGameType());
        // Dedicated servers sign in only when an operator runs /multicrossplay link (see DedicatedServerSupport)
        xbox.startBroadcast(new XboxService.Target("127.0.0.1", GeyserSetup.bedrockPort(), worldName, maxPlayers, gameMode,
            server::getPlayerCount));
    }

    private void startUpnp() {
        // Only the NetherNet/WebRTC port: a WebRTC connection needs credentials exchanged through the Xbox friends
        // relay, so this lets friends in through strict routers without exposing the RakNet port (which accepts
        // anyone who knows the IP) to the whole Internet. LAN players never need a forwarded port.
        int[] ports = {GeyserSetup.webRtcPort()};
        network.execute(() -> {
            externalIp = upnp.mapUdp(ports);
            fireStatus();
        });
        synchronized (this) {
            if (upnpRenewal != null) {
                upnpRenewal.cancel(false);
            }
            upnpRenewal = network.scheduleWithFixedDelay(upnp::renew, 30, 30, TimeUnit.MINUTES);
        }
    }

    private void stopUpnp() {
        synchronized (this) {
            if (upnpRenewal != null) {
                upnpRenewal.cancel(false);
                upnpRenewal = null;
            }
        }
        network.execute(() -> {
            upnp.unmapAll();
            externalIp = null;
            fireStatus();
        });
    }

    /** Geyser stopped: LAN closed, world closed or server stopping. */
    public void onGeyserStopped() {
        if (mode == Mode.HOSTING) {
            mode = Mode.IDLE;
            xbox.stopBroadcast();
        }
        stopUpnp();
        fireStatus();
    }

    // ------------------------------------------------------------------ following a server (client)

    /**
     * Shows a compatible server the player is on in their friends' Bedrock Friends tab, so friends can follow.
     */
    public void followServer(String host, int bedrockPort, String serverName, int maxPlayers, IntSupplier players) {
        if (mode == Mode.HOSTING) {
            return;
        }
        mode = Mode.FOLLOWING_SERVER;
        xbox.startBroadcast(new XboxService.Target(host, bedrockPort, sanitizeWorldName(serverName), Math.max(2, maxPlayers),
            CoreConfig.SessionConfig.SessionInfo.GameMode.Survival, players));
        fireStatus();
    }

    public void stopFollowingServer() {
        if (mode == Mode.FOLLOWING_SERVER) {
            mode = Mode.IDLE;
            xbox.stopBroadcast();
            fireStatus();
        }
    }

    // ------------------------------------------------------------------ Geyser events

    private void registerGeyserEvents() {
        if (geyserEventsRegistered) {
            return;
        }
        try {
            EventRegistrar owner = EventRegistrar.of(this);
            GeyserApi.api().eventBus().subscribe(owner, SessionJoinEvent.class, event -> {
                String name = event.connection().bedrockUsername();
                for (Listener listener : listeners) {
                    listener.onBedrockPlayerJoined(name);
                }
            });
            // Java's "swap item with offhand" (F) has no Bedrock key: any emote does it, like on Java (torch in the off hand)
            GeyserApi.api().eventBus().subscribe(owner, org.geysermc.geyser.api.event.bedrock.ClientEmoteEvent.class, event -> {
                if (MultiCrossPlay.config().get().emoteSwapsHands
                    && event.connection() instanceof org.geysermc.geyser.session.GeyserSession session) {
                    session.requestOffhandSwap();
                }
            });
            GeyserApi.api().eventBus().subscribe(owner, SessionDisconnectEvent.class, event -> {
                String name = event.connection().bedrockUsername();
                for (Listener listener : listeners) {
                    listener.onBedrockPlayerLeft(name);
                }
            });
            geyserEventsRegistered = true;
        } catch (Throwable t) {
            MultiCrossPlay.LOGGER.debug("[MultiCrossPlay++] Could not subscribe to Geyser events", t);
        }
    }

    // ------------------------------------------------------------------ shutdown

    /**
     * Closes the Xbox session and the router mappings in parallel, waiting at most about 2.5 s in total so quitting the
     * game never hangs. Anything not finished by then expires on its own (session within minutes, lease within an hour).
     */
    public void shutdown() {
        mode = Mode.IDLE;
        java.util.concurrent.Future<?> unmap = network.submit(upnp::unmapAll);
        Thread xboxClose = Thread.ofPlatform().daemon().name("MultiCrossPlay shutdown").start(xbox::shutdown);
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(2500);
        try {
            unmap.get(Math.max(1, deadline - System.nanoTime()), TimeUnit.NANOSECONDS);
        } catch (Exception ignored) {
            // Leases expire on their own
        }
        try {
            xboxClose.join(java.time.Duration.ofNanos(Math.max(1, deadline - System.nanoTime())));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        network.shutdownNow();
    }

    // ------------------------------------------------------------------ helpers

    static String sanitizeWorldName(@Nullable String name) {
        if (name == null) {
            return "Minecraft";
        }
        // Strip formatting codes and control characters; Xbox shows plain text
        String clean = name.replaceAll("§.", "").replaceAll("\\p{Cntrl}", " ").strip();
        if (clean.isEmpty()) {
            return "Minecraft";
        }
        return clean.length() > 64 ? clean.substring(0, 64) : clean;
    }

    static CoreConfig.SessionConfig.SessionInfo.GameMode toBroadcastMode(@Nullable GameType type) {
        if (type == GameType.CREATIVE) {
            return CoreConfig.SessionConfig.SessionInfo.GameMode.Creative;
        }
        if (type == GameType.ADVENTURE) {
            return CoreConfig.SessionConfig.SessionInfo.GameMode.Adventure;
        }
        return CoreConfig.SessionConfig.SessionInfo.GameMode.Survival;
    }
}
