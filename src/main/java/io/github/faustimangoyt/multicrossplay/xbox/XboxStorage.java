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
package io.github.faustimangoyt.multicrossplay.xbox;

import com.rtm516.mcxboxbroadcast.core.storage.StorageManager;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Storage for the embedded broadcaster. Only the Xbox sign-in is persisted, encrypted, in {@link TokenVault}.
 * Session responses and join history live in memory only; sub-sessions and gallery images are never used.
 */
final class XboxStorage implements StorageManager {
    private static final File NO_FILE = new File("multicrossplay-no-screenshot.invalid");

    private final TokenVault vault;
    private final Map<String, Instant> lastSeen = new ConcurrentHashMap<>();
    private volatile String lastSessionResponse = "";
    private volatile String currentSessionResponse = "";

    XboxStorage(TokenVault vault) {
        this.vault = vault;
    }

    @Override
    public String cache() throws IOException {
        return vault.read();
    }

    @Override
    public void cache(String data) throws IOException {
        vault.write(data);
    }

    @Override
    public String subSessions() {
        return "";
    }

    @Override
    public void subSessions(String data) {
        // Sub-sessions (extra accounts) are never used
    }

    @Override
    public String lastSessionResponse() {
        return lastSessionResponse;
    }

    @Override
    public void lastSessionResponse(String data) {
        lastSessionResponse = data == null ? "" : data;
    }

    @Override
    public String currentSessionResponse() {
        return currentSessionResponse;
    }

    @Override
    public void currentSessionResponse(String data) {
        currentSessionResponse = data == null ? "" : data;
    }

    @Override
    public StorageManager subSession(String id) {
        throw new UnsupportedOperationException("MultiCrossPlay++ never uses sub-sessions");
    }

    @Override
    public File screenshot() {
        return NO_FILE;
    }

    @Override
    public void cleanup() {
        lastSeen.clear();
    }

    @Override
    public PlayerHistoryStorage playerHistory() {
        return new PlayerHistoryStorage() {
            @Override
            public Instant lastSeen(String xuid) {
                return lastSeen.get(xuid);
            }

            @Override
            public void lastSeen(String xuid, Instant instant) {
                if (xuid != null && instant != null && lastSeen.size() < 4096) {
                    lastSeen.put(xuid, instant);
                }
            }

            @Override
            public void clear(String xuid) {
                if (xuid != null) {
                    lastSeen.remove(xuid);
                }
            }
        };
    }
}
