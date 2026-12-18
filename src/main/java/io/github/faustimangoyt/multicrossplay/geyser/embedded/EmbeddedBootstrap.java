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

import org.geysermc.geyser.GeyserBootstrap;
import org.geysermc.geyser.GeyserImpl;
import org.geysermc.geyser.GeyserLogger;
import org.geysermc.geyser.api.util.PlatformType;
import org.geysermc.geyser.command.CommandRegistry;
import org.geysermc.geyser.command.standalone.StandaloneCloudCommandManager;
import org.geysermc.geyser.configuration.ConfigLoader;
import org.geysermc.geyser.configuration.GeyserConfig;
import org.geysermc.geyser.configuration.GeyserRemoteConfig;
import org.geysermc.geyser.dump.BootstrapDumpInfo;
import org.geysermc.geyser.ping.GeyserLegacyPingPassthrough;
import org.geysermc.geyser.ping.IGeyserPingPassthrough;
import org.geysermc.geyser.text.GeyserLocale;
import org.jspecify.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Geyser's bootstrap for Minecraft versions without a matching Geyser-Fabric. It runs Geyser's platform-independent
 * core the way Geyser Standalone does: Geyser joins the Java server over the network like a LAN player (through the
 * server's own port, where ViaFabric speaks Geyser's Java protocol), and Floodgate on the server accepts Geyser's
 * signed Bedrock logins. Nothing here touches Minecraft classes; the host passes in what it needs.
 * <p>
 * Lifecycle, mirroring Geyser-Fabric: {@link #onGeyserInitialize()} once per game, {@link #onGeyserEnable()} each
 * time a world is opened to LAN (or the dedicated server starts), {@link #onGeyserDisable()} when it closes, and
 * {@link #onGeyserShutdown()} only when the game exits.
 */
final class EmbeddedBootstrap implements GeyserBootstrap {
    /** Called on Geyser's state changes (from the thread that caused them). */
    interface Callbacks {
        void started();

        void stopped();

        void startFailed();
    }

    /** Mod id of the bundled Geyser core (scripts/make-geyser-core.py) */
    private static final String CORE_MOD_ID = "multicrossplay-geyser-core";

    private final Path dataFolder;
    private final Path floodgateKey;
    private final Path logsPath;
    private final String serverVersion;
    private final Callbacks callbacks;
    private final EmbeddedLogger logger = new EmbeddedLogger();

    private @Nullable GeyserImpl geyser;
    private @Nullable GeyserRemoteConfig config;
    private @Nullable StandaloneCloudCommandManager cloud;
    private @Nullable CommandRegistry commandRegistry;
    private @Nullable IGeyserPingPassthrough pingPassthrough;
    private boolean permissionsRegistered;
    private volatile boolean shutDown;

    EmbeddedBootstrap(Path dataFolder, Path floodgateKey, Path logsPath, String serverVersion, Callbacks callbacks) {
        this.dataFolder = dataFolder;
        this.floodgateKey = floodgateKey;
        this.logsPath = logsPath;
        this.serverVersion = serverVersion;
        this.callbacks = callbacks;
    }

    boolean running() {
        GeyserImpl current = geyser;
        return current != null && current.isEnabled();
    }

    @Override
    public void onGeyserInitialize() {
        if (geyser != null) {
            return;
        }
        try {
            Files.createDirectories(dataFolder);
        } catch (Exception e) {
            logger.error("Could not create Geyser's folder " + dataFolder, e);
            return;
        }
        GeyserLocale.init(this);
        config = loadConfig(GeyserRemoteConfig.class);
        if (config == null) {
            return;
        }
        geyser = GeyserImpl.load(this);
        cloud = new StandaloneCloudCommandManager(geyser);
        commandRegistry = new CommandRegistry(geyser, cloud);
    }

    @Override
    public void onGeyserEnable() {
        if (shutDown) {
            return;
        }
        onGeyserInitialize();
        GeyserImpl current = geyser;
        if (current == null) {
            callbacks.startFailed();
            return;
        }
        boolean reloading = current.isReloading();
        // Read again every time: the host has just set the Bedrock port and the server's address for this world
        GeyserRemoteConfig fresh = loadConfig(GeyserRemoteConfig.class);
        if (fresh == null) {
            if (reloading) {
                current.setReloading(false);
            }
            callbacks.startFailed();
            return;
        }
        config = fresh;
        logger.setDebug(fresh.debugMode());

        GeyserImpl.start();
        if (!permissionsRegistered && cloud != null) {
            // After the CommandRegistry subscribed its listener, like Geyser Standalone
            cloud.fireRegisterPermissionsEvent();
            permissionsRegistered = true;
        }
        if (reloading) {
            current.setReloading(false);
        }
        pingPassthrough = GeyserLegacyPingPassthrough.init(current);

        if (current.isEnabled()) {
            callbacks.started();
        } else {
            callbacks.startFailed();
        }
    }

    @Override
    public void onGeyserDisable() {
        GeyserImpl current = geyser;
        if (current != null && current.isEnabled()) {
            current.disable();
            callbacks.stopped();
        }
    }

    /**
     * Geyser's own "stop" command lands here: it stops Geyser for this world only. The game itself is never closed,
     * and the next world opened to LAN starts Geyser again.
     */
    @Override
    public void onGeyserShutdown() {
        onGeyserDisable();
    }

    /** The game is exiting: Geyser shuts down for good (extensions disabled, shutdown event fired). */
    void shutdownForGood() {
        shutDown = true;
        GeyserImpl current = geyser;
        if (current != null) {
            boolean wasEnabled = current.isEnabled();
            current.shutdown();
            if (wasEnabled) {
                callbacks.stopped();
            }
        }
    }

    @Override
    public <T extends GeyserConfig> T loadConfig(Class<T> configClass) {
        return new ConfigLoader(this).configFile(dataFolder.resolve("config.yml").toFile()).load(configClass);
    }

    @Override
    public PlatformType platformType() {
        // Geyser connects to the server over the network, with its own Java settings: Standalone's behaviour
        return PlatformType.STANDALONE;
    }

    @Override
    public GeyserConfig config() {
        return config;
    }

    @Override
    public GeyserLogger getGeyserLogger() {
        return logger;
    }

    @Override
    public CommandRegistry getCommandRegistry() {
        return commandRegistry;
    }

    @Override
    public @Nullable IGeyserPingPassthrough getGeyserPingPassthrough() {
        return pingPassthrough;
    }

    @Override
    public Path getConfigFolder() {
        return dataFolder;
    }

    @Override
    public BootstrapDumpInfo getDumpInfo() {
        return new BootstrapDumpInfo();
    }

    @Override
    public String getMinecraftServerVersion() {
        return serverVersion;
    }

    @Override
    public Path getLogsPath() {
        return logsPath;
    }

    @Override
    public String getServerPlatform() {
        return "Fabric (MultiCrossPlay++)";
    }

    @Override
    public String getServerBindAddress() {
        GeyserRemoteConfig current = config;
        return current == null ? "127.0.0.1" : current.java().address();
    }

    @Override
    public int getServerPort() {
        GeyserRemoteConfig current = config;
        return current == null ? 25565 : current.java().port();
    }

    @Override
    public boolean testFloodgatePluginPresent() {
        // Floodgate is bundled with MultiCrossPlay++ and runs on this very server
        return true;
    }

    @Override
    public Path getFloodgateKeyPath() {
        return floodgateKey;
    }

    /**
     * Geyser's own files (texts, mappings, packs) come from its own jar. A plain classpath lookup could return another
     * mod's file with the same name first (Floodgate also ships languages/texts/*.properties, with different keys).
     */
    @Override
    public java.io.@Nullable InputStream getResourceOrNull(String resource) {
        try {
            var container = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(CORE_MOD_ID);
            if (container.isPresent()) {
                var path = container.get().findPath(resource);
                if (path.isPresent()) {
                    return Files.newInputStream(path.get());
                }
                return null;
            }
        } catch (Exception e) {
            logger.debug("Could not read " + resource + " from Geyser's jar: " + e);
        }
        return GeyserBootstrap.super.getResourceOrNull(resource);
    }
}
