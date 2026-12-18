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

import com.rtm516.mcxboxbroadcast.core.Logger;

import java.util.regex.Pattern;

/**
 * Routes the broadcaster's log to Minecraft's log (including {@code logs/debug.log}, which players often upload when
 * asking for help). Sign-in codes, anything that looks like a token, connection payloads (which carry players' IP
 * addresses) and raw Xbox messages are never written: sign-in codes are shown only on screen.
 */
final class XboxLog implements Logger {
    private static final Pattern SENSITIVE = Pattern.compile("(?i)(enter the code|token|authorization|xbl3\\.0|MCToken|bearer|refresh|nonce|a=candidate|candidate:|\\bsdp\\b|v=0|RTA Websocket|xuid)");
    /** IPv4 and IPv6 literals, and XUIDs (16 digit numbers) */
    private static final Pattern IDENTIFIERS = Pattern.compile("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b|\\b[0-9a-fA-F]{0,4}(?::[0-9a-fA-F]{0,4}){2,7}\\b|\\b\\d{15,17}\\b");

    private final org.slf4j.Logger delegate;
    private final String prefix;

    XboxLog(org.slf4j.Logger delegate) {
        this(delegate, "[MultiCrossPlay++/Xbox] ");
    }

    private XboxLog(org.slf4j.Logger delegate, String prefix) {
        this.delegate = delegate;
        this.prefix = prefix;
    }

    private String clean(String message) {
        if (message == null) {
            return prefix;
        }
        if (SENSITIVE.matcher(message).find()) {
            return prefix + "(message hidden: may contain private data)";
        }
        // One line only (payloads are multi-line), with addresses and account numbers masked
        String firstLine = message.lines().findFirst().orElse("");
        return prefix + IDENTIFIERS.matcher(firstLine).replaceAll("***");
    }

    @Override
    public void info(String message) {
        delegate.info(clean(message));
    }

    @Override
    public void warn(String message) {
        delegate.warn(clean(message));
    }

    @Override
    public void error(String message) {
        delegate.error(clean(message));
    }

    @Override
    public void error(String message, Throwable ex) {
        // Exception messages from HTTP clients can echo request headers: log the type and a cleaned message only
        delegate.error(clean(message) + " (" + causeChain(ex) + ")");
    }

    /** "IOException: cleaned message <- ConnectException" — never the raw messages or a stack trace */
    private String causeChain(Throwable ex) {
        StringBuilder chain = new StringBuilder();
        Throwable current = ex;
        for (int depth = 0; current != null && depth < 4; depth++, current = current.getCause()) {
            if (depth > 0) {
                chain.append(" <- ");
            }
            chain.append(current.getClass().getSimpleName());
            if (depth == 0) {
                chain.append(": ").append(clean(String.valueOf(current.getMessage())).substring(prefix.length()));
            }
        }
        return chain.toString();
    }

    @Override
    public void debug(String message) {
        delegate.debug(clean(message));
    }

    @Override
    public Logger prefixed(String prefixString) {
        return new XboxLog(delegate, prefix + "[" + prefixString + "] ");
    }
}
