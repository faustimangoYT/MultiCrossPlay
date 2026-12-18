# Changelog

## 1.0.0 (Minecraft Java 1.21.11, 26.1–26.1.2, 26.2, 26.3, 26.4–26.4.1)

First release, one jar per Minecraft version. Every jar uses the same, newest Geyser (Bedrock 26.70 and 26.71).

- **Open to LAN, for every edition:** a one-click "Open to LAN" button in the pause menu, and the vanilla World Options LAN switch. Both let Bedrock players join the Java world.
- **Bedrock Friends tab:** link your Xbox account once and your Xbox friends anywhere in the world see "playing in a world" and join with one tap, on Xbox, PlayStation, Nintendo Switch, phones, tablets and Windows. They install nothing.
- **Follow me to servers:** on a server that runs Geyser, your Xbox friends can follow you from their Friends tab.
- **Java rules for everyone:** Bedrock players play the Java world by Java's rules: Java-only blocks and items, the Java attack cooldown, every Java command, no Bedrock-only scaffolding bridging, and building above the Nether roof.
- **Xbox achievements** keep unlocking for Bedrock players; players who join in Creative get none (like Bedrock itself).
- **Private and safe by default:** your world is published as a friends-only game; nothing is exposed to the Internet by IP; the Xbox sign-in is encrypted (Windows DPAPI, AES-256-GCM elsewhere); no telemetry, no IP logging.
- **Minimal Xbox footprint:** never reads or changes your friends list, never sends invites or friend requests; the session exists only while you host.
- **Dedicated servers:** `/multicrossplay link | unlink | status` for operators.
- Settings from World Options (*Crossplay (MultiCrossPlay++)…*), Mod Menu or `/multicrossplay`.
- Available in 118 Minecraft languages, each translated carefully with Minecraft's official terms; the few that could not be translated reliably show English.
- **Reliable joins:** when Floodgate misses a Bedrock login under load (it validates logins asynchronously, and can lose the race while another player's connection is timing out), Geyser now tries the same login again, up to twice, while the player still sees the loading screen.
- On Minecraft versions before 26.4, ViaFabric (bundled, hidden) bridges Geyser's Java 26.4 protocol to the version being played, and the official Floodgate build for that version is included.
