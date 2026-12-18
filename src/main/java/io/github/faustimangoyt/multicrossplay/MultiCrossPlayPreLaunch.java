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

import io.github.faustimangoyt.multicrossplay.config.McpConfig;
import io.github.faustimangoyt.multicrossplay.geyser.FloodgateConfigPatcher;
import io.github.faustimangoyt.multicrossplay.geyser.GeyserSetup;
import io.github.faustimangoyt.multicrossplay.geyser.FloodgateKeyGuard;
import io.github.faustimangoyt.multicrossplay.xbox.TokenVault;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.nio.file.Path;

/**
 * Runs before any mod initializes, so Geyser and Floodgate read the settings MultiCrossPlay++ needs when they load.
 * Must not touch Minecraft classes.
 */
public final class MultiCrossPlayPreLaunch implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        try {
            McpConfig config = MultiCrossPlay.config().load();
            boolean dedicated = FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER;
            GeyserSetup.applyOverrides(config, dedicated);
            Path floodgate = MultiCrossPlay.CONFIG_DIR.resolve("floodgate");
            FloodgateConfigPatcher.disableMetrics(floodgate.resolve("config.yml"));
            if (!dedicated) {
                FloodgateKeyGuard.check(floodgate.resolve("key.pem"), TokenVault.defaultDirectory().resolve("floodgate-key.sha256"));
            }
        } catch (Throwable t) {
            // Never block the game from starting: crossplay just stays with Geyser's defaults
            MultiCrossPlay.LOGGER.error("[MultiCrossPlay++] Early setup failed; crossplay will use default settings", t);
        }
    }
}
