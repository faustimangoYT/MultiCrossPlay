# NOTICE

MultiCrossPlay++
Copyright (C) 2026 faustimangoYT

MultiCrossPlay++ is free software, licensed under the **GNU General Public License v3.0** (see `LICENSE`).
It is not an official Minecraft product and is not approved by or associated with Mojang, Microsoft or GeyserMC.
"Minecraft" and "Xbox" are trademarks of Microsoft.

The MultiCrossPlay++ jar redistributes the third-party software listed below. Each component keeps its own
license; the full license texts are in the `licenses/` folder of the source code and in `META-INF/licenses/` inside
the jar. The complete corresponding source code of every modified component is in the public repository, together
with the scripts that rebuild them (`scripts/build-deps.sh`).

## Bundled mods (jar-in-jar)

| Component | Upstream | License | Modified? |
|---|---|---|---|
| Geyser (Fabric), branch `feature/26.4`, shipped as version `2.12.2-mcp.1` (26.4 jar) | https://github.com/GeyserMC/Geyser | MIT, Copyright (c) 2019-2026 GeyserMC | **Yes**: `patches/geyser/0001-java-26.4-and-26.4.1-in-process-compat.patch` on top of the commit in `patches/geyser/BASE_COMMIT` |
| Geyser core (jar `geyser-core`, mod id `multicrossplay-geyser-core`, version `2.12.2-mcp.1`), in the 1.21.11, 26.1, 26.2 and 26.3 jars | https://github.com/GeyserMC/Geyser | MIT, Copyright (c) 2019-2026 GeyserMC | **Yes**: the patched Geyser above with its Fabric platform layer removed by `scripts/make-geyser-core.py` |
| Floodgate (Fabric), official builds 2.2.6-b60 (1.21.11), 2.2.6-b63 (26.1), 2.2.6-b67 (26.2), 2.2.7-b69 (26.3) | https://modrinth.com/mod/floodgate | MIT, Copyright (c) 2021 GeyserMC | No |
| ViaFabric 0.4.22+204-1.14-1.21 (1.21.11) and 0.4.22+203-26.x (26.1, 26.2, 26.3), which bundles ViaVersion | https://github.com/ViaVersion/ViaFabric, https://github.com/ViaVersion/ViaVersion | GPL-3.0, Copyright (C) ViaVersion contributors | No |
| Floodgate (Fabric), shipped as version `2.2.8-mcp.1` (26.4 jar) | https://github.com/GeyserMC/Floodgate-Modded | MIT, Copyright (c) 2021 GeyserMC | No, built from the commit in `patches/FLOODGATE_COMMIT` |

The `-mcp.1` versions are the upstream builds with only their version stamped, so Fabric Loader can tell them apart
from official jars. Geyser and Floodgate in turn bundle their own dependencies under their own licenses. Among them,
Geyser ships the native WebRTC library used by NetherNet:

| Component (inside Geyser's `libdatachannel-java-arch-detect` jar) | Upstream | License |
|---|---|---|
| libdatachannel-java | https://github.com/opencollab-incubator/libdatachannel-java | MIT, Copyright (c) Phillip Schichtel |
| libdatachannel, libjuice | https://github.com/paullouisageneau/libdatachannel | MPL-2.0, Copyright (c) Paul-Louis Ageneau (source code at that link) |
| usrsctp | https://github.com/sctplab/usrsctp | BSD-3-Clause |
| libSRTP | https://github.com/cisco/libsrtp | BSD-3-Clause, Copyright (c) Cisco Systems, Inc. |
| plog | https://github.com/SergiusTheBest/plog | MIT, Copyright (c) Sergey Podobry |
| OpenSSL 3 (Windows and macOS natives; Linux uses the system's) | https://www.openssl.org | Apache-2.0 |

## Xbox broadcaster (shaded and relocated under `io.github.faustimangoyt.multicrossplay.shaded`)

| Component | Upstream | License | Modified? |
|---|---|---|---|
| MCXboxBroadcast core, commit `985f446` | https://github.com/MCXboxBroadcast/Broadcaster | GPL-3.0, Copyright (C) rtm516 and contributors | **Yes**, December 2026: see below |
| MinecraftAuth 5.0.2 | https://github.com/RaphiMC/MinecraftAuth | LGPL-3.0, Copyright (C) RK_01/RaphiMC | Relocated only |
| CloudburstMC Protocol (bedrock-codec, common) 3.0.0.Beta15 | https://github.com/CloudburstMC/Protocol | Apache-2.0 | Relocated only |
| CloudburstMC Network (netty-transport-nethernet, common) 2.0.0.CR6 | https://github.com/CloudburstMC/Network | Apache-2.0 | Relocated only |
| CloudburstMC NBT 3.1.0 | https://github.com/CloudburstMC/NBT | Apache-2.0 | Relocated only |
| CloudburstMC Math 2.0 | https://github.com/CloudburstMC/math | MIT | Relocated only |
| Methanol 1.7.0 | https://github.com/mizosoft/methanol | MIT, Copyright (c) 2024 Moataz Hussein | Relocated only |
| Java-WebSocket 1.5.3 | https://github.com/TooTallNate/Java-WebSocket | MIT, Copyright (c) 2010-2020 Nathan Rajlich | Relocated only |
| Lenni0451 Commons (gson, httpclient) 1.9.2 | https://github.com/Lenni0451/commons | MIT, Copyright (c) 2023 Lenni0451 | Relocated only |
| jose4j 0.9.6 | https://bitbucket.org/b_c/jose4j | Apache-2.0 | Relocated only |
| ExpiringMap 0.5.10 | https://github.com/jhalterman/expiringmap | Apache-2.0 | Relocated only |
| Jackson Annotations 2.18.0 | https://github.com/FasterXML/jackson-annotations | Apache-2.0 | Relocated only |

Libraries that Minecraft itself already ships (Netty, Gson, JNA, SLF4J) are used from Minecraft and are not
redistributed.

### Changes to MCXboxBroadcast (GPL-3.0 section 5a)

Each modified file carries a "Modified by faustimangoYT" notice. In short:

- `MinimalMode.java` (new): a switch for a minimal-footprint "main account" mode, plus `SignInAborted`.
- `SessionManager.java`, `SessionManagerCore.java`, `RtaWebsocketClient.java`: in minimal mode, no friend-list sync,
  friend requests, invites, sub-sessions, social summary, gallery uploads or friend expiry; the session is closed
  explicitly on shutdown; the join nonce is never logged.
- `AuthManager.java`: lets `SignInAborted` reach the caller instead of being swallowed.
- `nethernet/HttpRelaySignaling.java`: flood limits on join offers; offers (which contain players' IP addresses) are no
  longer logged.
- `models/session/CreateSessionRequest.java`: friends-only visibility in minimal mode.
- `BuildData.java`: fixed copy instead of a generated file.
- Not included: `configs/ConfigLoader.java`, `notifications/SlackNotificationManager.java`,
  `storage/FileStorageManager.java` (MultiCrossPlay++ provides its own encrypted storage).

## LGPL-3.0 note (MinecraftAuth)

MinecraftAuth is combined with this GPL-3.0 program, which is allowed by LGPL-3.0 section 4. You may replace it with a
modified version by rebuilding MultiCrossPlay++ from source (`./gradlew build`) with a different `MinecraftAuth`
version in `xbox-core/build.gradle.kts`.
