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

import io.github.faustimangoyt.multicrossplay.MultiCrossPlay;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Floodgate's {@code key.pem} lets whoever has it claim to be any Bedrock player on this world's Java port. It lives in
 * {@code config/}, which modpack exporters (CurseForge, Modrinth) include by default, so a shared modpack could carry
 * someone else's key. MultiCrossPlay++ therefore only trusts a key that was created on this computer: its fingerprint
 * is remembered in the per-user data folder, and any other key is replaced by a fresh random one.
 */
public final class FloodgateKeyGuard {
    /** Same size and format as Floodgate's own AesKeyProducer: 128-bit AES key, raw bytes. */
    private static final int KEY_BYTES = 16;

    private FloodgateKeyGuard() {
    }

    public static void check(Path keyFile, Path fingerprintFile) {
        try {
            // One fingerprint per line: several instances (launchers, profiles) each keep their own key
            java.util.List<String> remembered = Files.isRegularFile(fingerprintFile)
                ? Files.readAllLines(fingerprintFile, StandardCharsets.US_ASCII) : java.util.List.of();
            if (Files.isRegularFile(keyFile)) {
                String current = sha256(Files.readAllBytes(keyFile));
                if (remembered.contains(current)) {
                    return; // created on this computer
                }
                Path aside = keyFile.resolveSibling("key.pem.not-from-this-pc");
                Files.move(keyFile, aside, StandardCopyOption.REPLACE_EXISTING);
                MultiCrossPlay.LOGGER.info("[MultiCrossPlay++] config/floodgate/key.pem was not created on this computer "
                    + "(it may come from a modpack); a new private key was generated");
            }
            byte[] key = new byte[KEY_BYTES];
            new SecureRandom().nextBytes(key);
            Files.createDirectories(keyFile.getParent());
            Files.write(keyFile, key);
            Files.createDirectories(fingerprintFile.getParent());
            java.util.List<String> updated = new java.util.ArrayList<>(remembered);
            updated.add(sha256(key));
            if (updated.size() > 64) {
                updated = updated.subList(updated.size() - 64, updated.size());
            }
            Files.write(fingerprintFile, updated, StandardCharsets.US_ASCII);
        } catch (IOException | RuntimeException e) {
            MultiCrossPlay.LOGGER.warn("[MultiCrossPlay++] Could not check Floodgate's key: {}", e.toString());
        }
    }

    static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
