/*
 * This file is part of MultiCrossPlay++ and was added to MCXboxBroadcast (https://github.com/MCXboxBroadcast/Broadcaster).
 * Copyright (C) 2026 faustimangoYT
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, version 3.
 * See the GNU General Public License for more details: <https://www.gnu.org/licenses/>.
 */
package com.rtm516.mcxboxbroadcast.core;

/**
 * Minimal-footprint mode used when broadcasting from a personal (main) Xbox account.
 * <p>
 * When enabled, the broadcaster only does what is strictly required for friends to see and join the session:
 * sign in, open the RTA connection, publish the session and its activity handle, keep presence alive and relay
 * NetherNet join offers. It never reads or changes the friend list, never accepts or sends friend requests or
 * invites, never starts sub-sessions, never uploads gallery images and never expires friends.
 */
public final class MinimalMode {
    private static volatile boolean enabled = false;

    private MinimalMode() {
    }

    public static boolean enabled() {
        return enabled;
    }

    public static void enabled(boolean value) {
        enabled = value;
    }

    /**
     * Thrown by the embedding application (for example from a {@code NotificationManager} callback) to abort a sign-in.
     * Unlike other errors it is never swallowed by {@link AuthManager}: it always reaches the caller.
     */
    public static class SignInAborted extends RuntimeException {
        public SignInAborted(String message) {
            super(message, null, false, false);
        }
    }
}
