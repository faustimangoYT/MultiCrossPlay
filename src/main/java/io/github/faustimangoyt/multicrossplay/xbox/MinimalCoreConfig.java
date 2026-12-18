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

import com.rtm516.mcxboxbroadcast.core.configs.CoreConfig;

/**
 * The broadcaster settings MultiCrossPlay++ uses with a personal Xbox account: the minimum that lets friends see and
 * join, at a conservative update rate, with every friend-list automation switched off.
 */
final class MinimalCoreConfig {
    /** Seconds between session refreshes (Xbox allows 20; 45 keeps us well under every rate limit). */
    static final int SESSION_UPDATE_SECONDS = 45;

    private MinimalCoreConfig() {
    }

    static CoreConfig.SessionConfig session(String address, int port) {
        return new CoreConfig.SessionConfig() {
            @Override
            public String remoteAddress() {
                return address;
            }

            @Override
            public String remotePort() {
                return Integer.toString(port);
            }

            @Override
            public int updateInterval() {
                return SESSION_UPDATE_SECONDS;
            }

            @Override
            public boolean queryServer() {
                return false;
            }

            @Override
            public boolean configFallback() {
                return false;
            }

            @Override
            public SessionInfo sessionInfo() {
                throw new UnsupportedOperationException("Session info is provided directly");
            }

            @Override
            public boolean hideOldSessions() {
                return true;
            }

            @Override
            public boolean allowIpv6() {
                return false;
            }
        };
    }

    static CoreConfig.FriendSyncConfig friendSync() {
        return new CoreConfig.FriendSyncConfig() {
            @Override
            public int updateInterval() {
                return 3600;
            }

            @Override
            public boolean autoFriend() {
                return false;
            }

            @Override
            public boolean initialInvite() {
                return false;
            }

            @Override
            public ExpiryConfig expiry() {
                return new ExpiryConfig() {
                    @Override
                    public boolean enabled() {
                        return false;
                    }

                    @Override
                    public int days() {
                        return 365;
                    }

                    @Override
                    public int check() {
                        return 86400;
                    }
                };
            }
        };
    }
}
