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
package io.github.faustimangoyt.multicrossplay.net;

import java.io.IOException;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.ServerSocket;

/**
 * Port helpers. Ports are probed by binding and immediately closing a socket, which is the only reliable way to know
 * whether the OS will let Geyser bind them.
 */
public final class PortUtil {
    /** How many ports above the preferred one are tried before giving up. */
    public static final int SEARCH_RANGE = 64;

    private PortUtil() {
    }

    public static boolean isUdpFree(int port) {
        try (DatagramSocket socket = new DatagramSocket(null)) {
            socket.setReuseAddress(false);
            socket.bind(new InetSocketAddress(port));
            return true;
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    public static boolean isTcpFree(int port) {
        try (ServerSocket socket = new ServerSocket()) {
            socket.setReuseAddress(false);
            socket.bind(new InetSocketAddress(port));
            return true;
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    /**
     * Finds a Bedrock port pair: {@code port} (UDP for RakNet + TCP for NetherNet signaling) and {@code port + 1}
     * (UDP for NetherNet/WebRTC media), starting at the preferred port.
     *
     * @return the base port, or -1 if none is free in the search range
     */
    public static int findBedrockPortPair(int preferred) {
        for (int port = preferred; port < preferred + SEARCH_RANGE && port + 1 <= 65535; port++) {
            if (isUdpFree(port) && isTcpFree(port) && isUdpFree(port + 1)) {
                return port;
            }
        }
        return -1;
    }
}
