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

import org.jspecify.annotations.Nullable;

/**
 * Runs Geyser for MultiCrossPlay++. Two implementations, one per jar:
 * <ul>
 *   <li>{@code geyser.mod.ModGeyserHost}: the patched Geyser-Fabric runs inside the server and calls back through
 *   its hooks (Minecraft 26.4, the version that Geyser-Fabric build targets).</li>
 *   <li>{@code geyser.embedded.EmbeddedGeyserHost}: MultiCrossPlay++ runs Geyser's Minecraft-independent core
 *   itself and connects it to the server like a LAN player, with ViaFabric bridging Geyser's Java protocol to the
 *   version being played (1.21.11, 26.1, 26.2, 26.3).</li>
 * </ul>
 * The interface never names Minecraft types, so it can be loaded in the pre-launch phase.
 */
public interface GeyserHost {
    /** Pre-launch: wires Geyser's lifecycle to MultiCrossPlay++ (Minecraft classes are not loaded yet). */
    void preLaunch(boolean dedicatedServer);

    /** Main initialization: Minecraft and Fabric API are available. */
    default void initialize(boolean dedicatedServer) {
    }

    /** @return the Minecraft server whose world Geyser serves (a {@code MinecraftServer}), or null when not running */
    @Nullable Object server();

    /** @return true while Geyser accepts Bedrock players */
    boolean running();

    /** The game (or dedicated server process) is exiting. */
    default void shutdown() {
    }
}
