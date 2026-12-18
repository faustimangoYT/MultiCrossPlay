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

import org.geysermc.geyser.GeyserLogger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Geyser's console, written to Minecraft's log as "Geyser" (formatting codes removed: the log is plain text). */
final class EmbeddedLogger implements GeyserLogger {
    private final Logger logger = LoggerFactory.getLogger("Geyser");
    private volatile boolean debug;

    private static String plain(String message) {
        return message == null ? "null" : message.replaceAll("§.", "");
    }

    @Override
    public void severe(String message) {
        logger.error(plain(message));
    }

    @Override
    public void severe(String message, Throwable error) {
        logger.error(plain(message), error);
    }

    @Override
    public void error(String message) {
        logger.error(plain(message));
    }

    @Override
    public void error(String message, Throwable error) {
        logger.error(plain(message), error);
    }

    @Override
    public void warning(String message) {
        logger.warn(plain(message));
    }

    @Override
    public void info(String message) {
        logger.info(plain(message));
    }

    @Override
    public void debug(String message) {
        if (debug) {
            logger.info(plain(message));
        }
    }

    @Override
    public void debug(String message, Object... arguments) {
        if (debug) {
            logger.info(plain(String.format(message, arguments)));
        }
    }

    @Override
    public void setDebug(boolean debug) {
        this.debug = debug;
    }

    @Override
    public boolean isDebug() {
        return debug;
    }
}
