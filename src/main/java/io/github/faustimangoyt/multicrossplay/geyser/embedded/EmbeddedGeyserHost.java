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

import io.github.faustimangoyt.multicrossplay.MultiCrossPlay;
import io.github.faustimangoyt.multicrossplay.geyser.GeyserHost;
import io.github.faustimangoyt.multicrossplay.geyser.GeyserSetup;
import net.fabricmc.loader.api.FabricLoader;
import org.geysermc.geyser.configuration.GeyserConfigOverrides;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Minecraft 1.21.11, 26.1, 26.2 and 26.3: MultiCrossPlay++ runs Geyser's core itself (see {@link EmbeddedBootstrap})
 * when a world is opened to LAN or a dedicated server has started, and stops it with the world.
 * <p>
 * Geyser starts and stops on its own thread, so opening LAN never freezes the game while Geyser loads its mappings.
 * The world and server are only passed through (as {@code Object}): Minecraft-specific code lives in the mixins and
 * {@link EmbeddedServerBridge}.
 */
public final class EmbeddedGeyserHost implements GeyserHost {
    private static final long STOP_WAIT_MS = 5000;

    private final ExecutorService worker = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "MultiCrossPlay Geyser");
        thread.setDaemon(true);
        return thread;
    });
    private volatile @Nullable Object server;
    private volatile @Nullable EmbeddedBootstrap bootstrap;

    @Override
    public void preLaunch(boolean dedicatedServer) {
        ViaFabricDefaults.apply(MultiCrossPlay.CONFIG_DIR, !dedicatedServer);
    }

    @Override
    public void initialize(boolean dedicatedServer) {
        EmbeddedServerBridge.register(this, dedicatedServer);
    }

    @Override
    public @Nullable Object server() {
        return running() ? server : null;
    }

    @Override
    public boolean running() {
        EmbeddedBootstrap current = bootstrap;
        return current != null && current.running();
    }

    // ------------------------------------------------------------------ events (any thread)

    /** A singleplayer world was opened to LAN on {@code port}. */
    public void worldOpenedToLan(Object server, int port, String minecraftVersion) {
        if (!GeyserSetup.hooksAvailable() || !GeyserSetup.prepareLanStart()) {
            return;
        }
        start(server, "127.0.0.1", port, minecraftVersion);
    }

    /** The world stopped being shared (Java 26.2+ can stop hosting without closing the world). */
    public void worldClosedToLan(Object server) {
        if (this.server == server) {
            stop(false);
        }
    }

    /** A dedicated server finished starting. */
    public void dedicatedServerStarted(Object server, String bindAddress, int port, String minecraftVersion) {
        if (!GeyserSetup.hooksAvailable() || !MultiCrossPlay.config().get().crossplayEnabled) {
            return;
        }
        start(server, bindAddress, port, minecraftVersion);
    }

    /** A server (integrated or dedicated) is stopping: Bedrock players get a proper goodbye before it goes away. */
    public void serverStopping(Object server) {
        if (this.server == server) {
            stop(true);
        }
    }

    /** The game or the dedicated server process is exiting. */
    @Override
    public void shutdown() {
        Future<?> done = worker.submit(() -> {
            EmbeddedBootstrap current = bootstrap;
            if (current != null) {
                current.shutdownForGood();
            }
        });
        await(done);
        worker.shutdownNow();
    }

    // ------------------------------------------------------------------ internals

    private void start(Object server, String javaAddress, int javaPort, String minecraftVersion) {
        // Geyser joins this server like a LAN player; ViaFabric on the server speaks Geyser's Java protocol and
        // Floodgate accepts Geyser's signed Bedrock logins (no Java account needed)
        GeyserConfigOverrides.set("GEYSER_JAVA_ADDRESS", javaAddress);
        GeyserConfigOverrides.set("GEYSER_JAVA_PORT", Integer.toString(javaPort));
        GeyserConfigOverrides.set("GEYSER_JAVA_AUTH_TYPE", "floodgate");
        this.server = server;
        worker.execute(() -> {
            EmbeddedBootstrap current = bootstrap(minecraftVersion);
            try {
                if (current.running()) {
                    // Should not happen (the previous world stops first); never run two Geysers
                    current.onGeyserDisable();
                }
                current.onGeyserEnable();
            } catch (Throwable t) {
                MultiCrossPlay.LOGGER.error("[MultiCrossPlay++] Geyser failed to start", t);
                MultiCrossPlay.runtime().onGeyserStartFailed();
            }
        });
    }

    private void stop(boolean wait) {
        Future<?> done = worker.submit(() -> {
            EmbeddedBootstrap current = bootstrap;
            if (current != null) {
                try {
                    current.onGeyserDisable();
                } catch (Throwable t) {
                    MultiCrossPlay.LOGGER.warn("[MultiCrossPlay++] Geyser did not stop cleanly", t);
                }
            }
            server = null;
        });
        if (wait) {
            await(done);
        }
    }

    private EmbeddedBootstrap bootstrap(String minecraftVersion) {
        EmbeddedBootstrap current = bootstrap;
        if (current == null) {
            Path gameDir = FabricLoader.getInstance().getGameDir();
            current = new EmbeddedBootstrap(
                MultiCrossPlay.CONFIG_DIR.resolve("multicrossplay").resolve("geyser"),
                MultiCrossPlay.CONFIG_DIR.resolve("floodgate").resolve("key.pem"),
                gameDir.resolve("logs").resolve("latest.log"),
                minecraftVersion,
                new EmbeddedBootstrap.Callbacks() {
                    @Override
                    public void started() {
                        MultiCrossPlay.runtime().onGeyserStarted();
                    }

                    @Override
                    public void stopped() {
                        MultiCrossPlay.runtime().onGeyserStopped();
                    }

                    @Override
                    public void startFailed() {
                        MultiCrossPlay.runtime().onGeyserStartFailed();
                    }
                });
            bootstrap = current;
        }
        return current;
    }

    private static void await(Future<?> future) {
        try {
            future.get(STOP_WAIT_MS, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            MultiCrossPlay.LOGGER.debug("[MultiCrossPlay++] Geyser took too long to stop", e);
        }
    }
}
