/*
 * Modified by faustimangoYT in December 2026 for MultiCrossPlay++ (see MinimalMode and NOTICE.md).
 * Original: MCXboxBroadcast (https://github.com/MCXboxBroadcast/Broadcaster), commit 985f446, GPL-3.0.
 */
package com.rtm516.mcxboxbroadcast.core.models.session;

import com.rtm516.mcxboxbroadcast.core.ExpandedSessionInfo;

import java.util.Collections;
import java.util.Map;

public class CreateSessionRequest extends JoinSessionRequest {
    public final SessionProperties properties;

    public CreateSessionRequest(ExpandedSessionInfo sessionInfo, Map<String, String> nonces) {
        super(sessionInfo);
        this.properties = new SessionProperties(new SessionSystemProperties(), new SessionCustomProperties(
            // MultiCrossPlay++: 2 = friends only in minimal mode (upstream 3 = friends of friends)
            com.rtm516.mcxboxbroadcast.core.MinimalMode.enabled() ? 2 : 3,
            false,
            "joinable_by_friends",
            false,
            sessionInfo.getMaxPlayers(),
            sessionInfo.getPlayers(),
            true,
            Collections.singletonList(new Connection(sessionInfo.getNetherNetId(), sessionInfo.getPmsgId())),
            0,
            2,
            "level",
            sessionInfo.getHostName(),
            sessionInfo.getXuid(),
            "",
            sessionInfo.getWorldName(),
            sessionInfo.getGameMode().toString(),
            sessionInfo.getProtocol(),
            sessionInfo.getVersion(),
            false,
            false,
            nonces
        ));
    }
}
