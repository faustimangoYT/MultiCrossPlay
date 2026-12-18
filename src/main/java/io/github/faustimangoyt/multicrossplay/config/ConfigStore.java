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
package io.github.faustimangoyt.multicrossplay.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Loads and saves {@link McpConfig}. Writes are atomic (temp file + move), so a crash can never leave a half-written
 * file. A file that cannot be parsed is kept as {@code multicrossplay.json.broken} and replaced with defaults.
 */
public final class ConfigStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Path file;
    private final Logger logger;
    private volatile McpConfig current = new McpConfig();
    private final List<BiConsumer<McpConfig, McpConfig>> listeners = new CopyOnWriteArrayList<>();

    public ConfigStore(Path file, Logger logger) {
        this.file = Objects.requireNonNull(file);
        this.logger = Objects.requireNonNull(logger);
    }

    public McpConfig get() {
        return current;
    }

    public Path file() {
        return file;
    }

    /** Called with (old, new) after every {@link #update}, on the thread that made the change. */
    public void addListener(BiConsumer<McpConfig, McpConfig> listener) {
        listeners.add(listener);
    }

    /**
     * Loads the file (creating it with defaults if missing) and repairs invalid values.
     */
    public synchronized McpConfig load() {
        McpConfig loaded = null;
        if (Files.isRegularFile(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                loaded = GSON.fromJson(reader, McpConfig.class);
            } catch (IOException | JsonParseException e) {
                logger.warn("[MultiCrossPlay++] {} is not valid, keeping a copy and using defaults: {}", file.getFileName(), e.getMessage());
                try {
                    Files.copy(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException copyError) {
                    logger.warn("[MultiCrossPlay++] Could not back up the broken config", copyError);
                }
            }
        }
        boolean needsSave = loaded == null;
        if (loaded == null) {
            loaded = new McpConfig();
        }
        needsSave |= loaded.sanitize();
        current = loaded;
        if (needsSave) {
            save(loaded);
        }
        return loaded;
    }

    /**
     * Applies a change to a copy of the config, validates it, saves it and publishes it.
     */
    public synchronized McpConfig update(Consumer<McpConfig> change) {
        McpConfig old = current;
        McpConfig copy = old.copy();
        change.accept(copy);
        copy.sanitize();
        save(copy);
        current = copy;
        for (BiConsumer<McpConfig, McpConfig> listener : listeners) {
            try {
                listener.accept(old, copy);
            } catch (RuntimeException e) {
                logger.warn("[MultiCrossPlay++] Applying a settings change failed: {}", e.toString());
            }
        }
        return copy;
    }

    private void save(McpConfig config) {
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(config) + System.lineSeparator(), StandardCharsets.UTF_8);
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            logger.error("[MultiCrossPlay++] Could not save {}", file, e);
        }
    }
}
