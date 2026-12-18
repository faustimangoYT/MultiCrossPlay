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
package io.github.faustimangoyt.multicrossplay.geyser.mod;

import io.github.faustimangoyt.multicrossplay.MultiCrossPlay;
import io.github.faustimangoyt.multicrossplay.geyser.GeyserHost;
import io.github.faustimangoyt.multicrossplay.geyser.GeyserSetup;
import org.geysermc.geyser.GeyserImpl;
import org.geysermc.geyser.platform.mod.GeyserModBootstrap;
import org.geysermc.geyser.platform.mod.GeyserModHooks;
import org.jspecify.annotations.Nullable;

/**
 * Minecraft 26.4: the bundled, patched Geyser-Fabric starts with the LAN world (or the dedicated server) and reports
 * its lifecycle through {@link GeyserModHooks}.
 */
public final class ModGeyserHost implements GeyserHost {
    @Override
    public void preLaunch(boolean dedicatedServer) {
        GeyserModHooks.afterStart = () -> MultiCrossPlay.runtime().onGeyserStarted();
        GeyserModHooks.afterStop = () -> MultiCrossPlay.runtime().onGeyserStopped();
        GeyserModHooks.startFailed = () -> MultiCrossPlay.runtime().onGeyserStartFailed();
        if (dedicatedServer) {
            // The admin's Geyser config decides ports, auth and gameplay
            GeyserModHooks.shouldStart = () -> MultiCrossPlay.config().get().crossplayEnabled;
            return;
        }
        // The port is chosen when the world is opened (not at game launch), so it is always free at that moment and
        // nothing listens on the network until the player opens the world
        GeyserModHooks.reloadConfigBeforeStart = true;
        GeyserModHooks.suppressIntegratedStartMessage = true;
        GeyserModHooks.shouldStart = GeyserSetup::prepareLanStart;
    }

    @Override
    public @Nullable Object server() {
        GeyserModBootstrap bootstrap = GeyserModBootstrap.getInstance();
        return bootstrap == null ? null : bootstrap.getServer();
    }

    @Override
    public boolean running() {
        GeyserImpl geyser = GeyserImpl.getInstance();
        return geyser != null && geyser.isEnabled();
    }
}
