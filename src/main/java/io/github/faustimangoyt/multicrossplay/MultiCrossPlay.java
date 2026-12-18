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

import io.github.faustimangoyt.multicrossplay.config.ConfigStore;
import io.github.faustimangoyt.multicrossplay.geyser.GeyserSetup;
import io.github.faustimangoyt.multicrossplay.net.UpnpPortMapper;
import io.github.faustimangoyt.multicrossplay.xbox.TokenVault;
import io.github.faustimangoyt.multicrossplay.xbox.XboxService;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/**
 * MultiCrossPlay++ entry point (both client and dedicated server).
 */
public final class MultiCrossPlay implements ModInitializer {
    public static final String MOD_ID = "multicrossplay";
    public static final Logger LOGGER = LoggerFactory.getLogger("MultiCrossPlay++");
    public static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir();

    private static final ConfigStore CONFIG = new ConfigStore(CONFIG_DIR.resolve("multicrossplay.json"), LOGGER);
    private static volatile CrossplayRuntime runtime;

    public static ConfigStore config() {
        return CONFIG;
    }

    /** The runtime is created lazily so the pre-launch phase never loads Minecraft classes. */
    public static CrossplayRuntime runtime() {
        CrossplayRuntime current = runtime;
        if (current == null) {
            synchronized (MultiCrossPlay.class) {
                current = runtime;
                if (current == null) {
                    XboxService xbox = new XboxService(LOGGER, xboxDataDirectory());
                    current = new CrossplayRuntime(xbox, new UpnpPortMapper(LOGGER));
                    runtime = current;
                }
            }
        }
        return current;
    }

    /**
     * Players: one encrypted sign-in per OS user, shared by every launcher and instance. Dedicated servers: the
     * server's own folder, so several servers on one machine can use different Xbox accounts.
     */
    private static Path xboxDataDirectory() {
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER) {
            return FabricLoader.getInstance().getGameDir().resolve("multicrossplay-xbox");
        }
        return TokenVault.defaultDirectory();
    }

    public static String version() {
        return FabricLoader.getInstance().getModContainer(MOD_ID)
            .map(container -> container.getMetadata().getVersion().getFriendlyString())
            .orElse("dev");
    }

    @Override
    public void onInitialize() {
        CrossplayRuntime runtime = runtime();
        boolean dedicated = FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER;
        if (GeyserSetup.hooksAvailable()) {
            GeyserSetup.host().initialize(dedicated);
        }
        if (dedicated) {
            DedicatedServerSupport.install(runtime);
            ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
                GeyserSetup.host().shutdown();
                runtime.shutdown();
            });
        }
        LOGGER.info("[MultiCrossPlay++] {} ready (Java {} <-> Bedrock crossplay)", version(), net.minecraft.SharedConstants.getCurrentVersion().name());
    }
}
