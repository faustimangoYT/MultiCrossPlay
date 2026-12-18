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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * ViaFabric is bundled only so the server understands Geyser (whose Java protocol is 26.4). It should stay invisible:
 * on first launch this writes ViaFabric's settings with its multiplayer-menu button hidden, its client-side version
 * switching off and ViaVersion's update check off. Existing files are never touched, so anyone who set ViaFabric up
 * on purpose keeps their settings.
 */
final class ViaFabricDefaults {
    private ViaFabricDefaults() {
    }

    static void apply(Path configDir, boolean client) {
        Path dir = configDir.resolve("ViaFabric");
        if (client) {
            writeIfMissing(dir.resolve("viafabric.yml"), """
                # Written by MultiCrossPlay++, which bundles ViaFabric so Bedrock players (through Geyser) can join this game.
                # These are ViaFabric's defaults with its multiplayer-menu button hidden. Change them freely: this file is
                # never overwritten.
                enable-client-side: false
                client-side-version: -1
                hide-button: true
                client-side-force-disable: [ "hypixel.net", "*.hypixel.net", "minemen.club", "*.minemen.club" ]
                ignore-registry-sync-errors: false
                """);
        }
        writeIfMissing(dir.resolve("viaversion.yml"), """
            # Written by MultiCrossPlay++ (bundles ViaFabric/ViaVersion for Geyser). ViaVersion adds its other settings here.
            checkforupdates: false
            """);
    }

    private static void writeIfMissing(Path file, String content) {
        if (Files.exists(file)) {
            return;
        }
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            MultiCrossPlay.LOGGER.debug("[MultiCrossPlay++] Could not write {}", file, e);
        }
    }
}
