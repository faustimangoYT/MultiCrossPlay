<p align="center">
  <img src="branding/icon_400.png" alt="MultiCrossPlay++ icon" width="160">
</p>

<h1 align="center">MultiCrossPlay++</h1>

<p align="center">
  <b>Minecraft Java + Bedrock crossplay mod for Fabric. No server needed.</b><br>
  Press <b>Esc → Open to LAN</b> and your friends on Xbox · PlayStation · Nintendo Switch · Phones &amp; tablets · Windows join from their Friends tab. They install nothing. No Realms, no Hamachi, no IP to type.
</p>

<p align="center">
  <a href="https://multicrossplay.netlify.app/"><b>Website</b></a> ·
  <a href="https://github.com/faustimangoYT/multicrossplay/tree/main/releases"><b>Download</b></a> ·
  Modrinth and CurseForge pages in review ·
  <a href="https://github.com/faustimangoYT/multicrossplay/issues">Report a problem</a> ·
  <a href="https://ko-fi.com/Fausti"><b>Support on Ko-fi</b></a>
</p>

<p align="center">
  <a href="https://ko-fi.com/Fausti"><img src="https://img.shields.io/badge/Ko--fi-Support%20MultiCrossPlay%2B%2B-FF5E5B?logo=ko-fi&amp;logoColor=white" alt="Support MultiCrossPlay++ on Ko-fi"></a>
</p>

<p align="center">
  Minecraft Java <b>1.21.11</b> · <b>26.1–26.1.2</b> · <b>26.2</b> · <b>26.3</b> · <b>26.4–26.4.1</b> · Fabric · <a href="LICENSE">GPL-3.0</a><br>
  Speaks the current Bedrock version (26.70 / 26.71)
</p>

---

## What it does

Only **you** install a mod, on Minecraft Java. Then:

1. **Open your world to LAN**, with the new one-click button in the pause menu or the vanilla *World Options → LAN* switch (World Options also gets a *Crossplay (MultiCrossPlay++)…* button).
2. Your **Xbox friends, anywhere in the world**, see you in their Bedrock **Friends tab**, just like a Bedrock player hosting a world: *"YourGamertag is playing in a world: Join"*.
3. They tap **Join** and play in your Java world. No mods, apps, IP addresses or port forwarding on their side.

The only condition to join is being your Xbox friend: your world is published as a friends-only game, so only your Xbox friends see it and can join from it.

It also works on **servers**: when you play on a server that runs Geyser, your Xbox friends can follow you there from their Friends tab.

## Same game for everyone

Your world is a real Java world, run by Java. Bedrock players play it **by Java's rules**:

- Every Java block and item, including Java-only ones.
- Redstone, mob AI, farms and tick speed, all from Java.
- Every Java command (typed with `/`).
- The Java attack cooldown, shown on their crosshair.
- No Bedrock-only advantages: scaffolding-style bridging is off.
- Building above the Nether roof works, like on Java.
- Any Bedrock emote swaps main hand and off hand, like Java's F key.
- **Xbox achievements keep unlocking** for Bedrock players. Players who join in Creative get no achievements, as in Bedrock itself.

Bedrock players appear in your world with a `.` before their gamertag (for example `.SteveOnSwitch`), so their name never clashes with a Java account.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer and [Fabric API](https://modrinth.com/mod/fabric-api) for your Minecraft version. Fabulously Optimized works too.
2. Download the jar for your Minecraft version from the [releases folder](https://github.com/faustimangoYT/multicrossplay/tree/main/releases) (Modrinth and CurseForge pages are in review) and put it in your `mods` folder. **Do not add Geyser, Floodgate or ViaFabric**: everything is already inside.

| Minecraft Java | Jar | How Geyser runs |
|---|---|---|
| 26.4, 26.4.1 | `MultiCrossPlay-1.0.0+mc26.4.jar` | Geyser-Fabric (patched) inside the game |
| 26.3 | `MultiCrossPlay-1.0.0+mc26.3.jar` | Geyser core run by MultiCrossPlay++, bridged by ViaFabric |
| 26.2 | `MultiCrossPlay-1.0.0+mc26.2.jar` | same |
| 26.1, 26.1.1, 26.1.2 | `MultiCrossPlay-1.0.0+mc26.1.2.jar` | same |
| 1.21.11 | `MultiCrossPlay-1.0.0+mc1.21.11.jar` | same (Java 21) |

Every jar uses the same, newest Geyser, so Bedrock players always join with the latest Bedrock version: Bedrock updates itself on consoles and phones and cannot go back to an older version. On versions before 26.4, ViaFabric translates between that Geyser (which speaks Java 26.4) and your game; it stays invisible (its multiplayer-menu button is hidden).

3. Start the game, open a world and open it to LAN: **Esc → Open to LAN** (on 26.3 and newer MultiCrossPlay++ adds that one-click button; on 1.21.11, 26.1 and 26.2 it is Minecraft's own button, and any way of opening LAN starts crossplay).
4. The first time, link your Xbox account (a Microsoft code page, once). That's it, forever.

Settings: *World Options → Crossplay (MultiCrossPlay++)…*, [Mod Menu](https://modrinth.com/mod/modmenu), or `/multicrossplay` in chat.

**Languages:** 118 languages. English and Spanish are written by hand; the other languages were translated carefully string by string with Minecraft's own official terms for each language (the "Open to LAN" button uses Minecraft's own translation). A few constructed languages and dialects that could not be translated reliably (for example Klingon, Toki Pona, Quenya and some regional dialects) show English instead of a bad translation. Corrections from native speakers are very welcome as pull requests to `src/main/resources/assets/multicrossplay/lang/`.

## Privacy and safety

- **Friends only.** Your world is published to Xbox Live as a friends-only game; only your Xbox friends see it and get the connection details to join.
- **Nothing exposed to the Internet by IP.** UPnP opens only the WebRTC port, which is useless without the Xbox friends handshake. The RakNet port stays on your local network.
- **Your Xbox sign-in never leaves your computer.** Your password only goes to Microsoft (device-code sign-in). The saved token is encrypted with Windows DPAPI, or AES-256-GCM with an owner-only key on macOS and Linux.
- **Minimal Xbox activity.** MultiCrossPlay++ never reads or changes your friends list, never sends invites or friend requests, and keeps a session only while you host. Like any third-party Xbox Live client, it acts on your behalf; use it at your own discretion.
- **No telemetry**, no IP logging, no update nags. Debug logs never contain tokens, codes, IP addresses or account numbers.
- Floodgate's private key is regenerated if it did not come from your computer (for example from a modpack).
- **Services Geyser itself uses** (same as any Geyser install): GeyserMC's skin service, so Java players see Bedrock players' skins, and GeyserMC's global linking lookup, so a Bedrock player who linked their Java account appears with it. STUN servers (Cloudflare, Google) are asked for your public address so friends' consoles can reach you.

## Settings

| Setting | Default | What it does |
|---|---|---|
| Bedrock crossplay | On | Let Bedrock players join when you open a world to LAN |
| Bedrock port | 19132 | Preferred port; the next free one is used if busy |
| Open router ports (UPnP) | On | WebRTC port only, while hosting |
| Xbox achievements for Bedrock players | On | Decided when each player joins; off for players in Creative |
| Show in Bedrock Friends tab | On | Needs the one-time Xbox link |
| Let friends follow me to servers | On | Servers with Geyser |
| "Open to LAN" in pause menu | On | |
| Bedrock join notifications | On | |

## Dedicated servers

MultiCrossPlay++ also runs on a Fabric server: drop the jar in the server's `mods` folder (on Aternos: *Mods* tab, search "MultiCrossPlay++", once the CurseForge and Modrinth pages are approved) and the server accepts Bedrock players, with Geyser and Floodgate already inside. The admin's own Geyser config is respected (`config/Geyser-Fabric/config.yml` on 26.4, `config/multicrossplay/geyser/config.yml` on the other versions, where Geyser always connects to the server itself); MultiCrossPlay++ only forces privacy settings and keeps Xbox achievements on for Bedrock players (switch `bedrockAchievements` in `config/multicrossplay.json`). For direct-IP joins set `transport: both` in Geyser's config.

Optionally, the server can show itself in the Friends tab 24/7 with an Xbox account of its own (create a free one, for example named after the server, and have players add it as a friend). An operator links it once:

```
/multicrossplay link     shows a Microsoft code (valid 15 minutes)
/multicrossplay status   port, linked account, visibility
/multicrossplay unlink
```

## FAQ

**My friends don't see me.** Check that the Xbox link worked (settings show *Linked as …*). Your Xbox privacy must allow friends to see your presence and join your games.

**Friends on another network can't connect.** MultiCrossPlay++ asks your router to open one WebRTC port (UDP 19133 by default) with UPnP. If UPnP is off in your router, or your internet provider uses CGNAT, the connection can fail: turn on UPnP or forward that UDP port. There is no relay server.

**Do my friends need a subscription?** No Realms. On consoles they need what Minecraft already requires for any online play: Xbox Game Pass Essential on Xbox, PlayStation Plus on PlayStation, Nintendo Switch Online on Switch. Phones, tablets and Windows need none.

**Can people outside my house join without being my friends?** No. Only through the Friends tab, which Xbox restricts to your friends.

**Does it work with Fabulously Optimized?** Yes. It was built against FO 16 for 26.4, and needs nothing beyond Fabric API on every version.

**My Bedrock friend has a newer Bedrock version than the mod supports.** Bedrock updates on its own; when Mojang releases a new Bedrock protocol, a MultiCrossPlay++ update with the matching Geyser is needed. Check the [releases folder](https://github.com/faustimangoYT/multicrossplay/tree/main/releases).

**Java friends?** Java players join your world the vanilla way (LAN on the same network).

**Minecraft says MultiCrossPlay++ needs `geyser-fabric 2.12.2-mcp.1`, or that it breaks Geyser-Fabric.** Another Geyser or Floodgate jar is in your `mods` folder. Remove it: MultiCrossPlay++ already includes them.

## Support the project

MultiCrossPlay++ is free and always will be. It is made by one person, and every new Bedrock version means updating and testing it again. If it saved you from renting a server, you can say thanks on **[Ko-fi](https://ko-fi.com/Fausti)**. A coffee pays for an evening of updates.

Not able to donate? A star on GitHub, a review, or telling a friend helps just as much.

## Building from source

Requirements: JDK 25 and JDK 21 (for 1.21.11), git, internet.

```bash
scripts/build-deps.sh      # rebuilds the bundled Geyser (patched) and Floodgate from their public source,
                           # and the Minecraft-independent Geyser core (scripts/make-geyser-core.py)
./gradlew chiseledBuild    # every version's jar ends up in build/libs/1.0.0/
```

One source tree serves every version through [Stonecutter](https://stonecutter.kikugie.dev) (version comments like `//? if >=26.2`); per-version settings are in `versions/<mc>/gradle.properties`.

The Geyser patch is in [`patches/geyser/`](patches/geyser). Exact upstream commits are in `patches/geyser/BASE_COMMIT` and `patches/FLOODGATE_COMMIT`.

## Credits and license

MultiCrossPlay++ is free software under the **GNU GPL v3.0**. It bundles **Geyser** and **Floodgate** by GeyserMC (MIT), on versions before 26.4 **ViaFabric** and **ViaVersion** by the ViaVersion team (GPL-3.0), and a modified core of **MCXboxBroadcast** by rtm516 and contributors (GPL-3.0), plus the libraries listed in [CREDITS.md](CREDITS.md) and [NOTICE.md](NOTICE.md). Thank you to all of them.

*Not an official Minecraft product. Not approved by or associated with Mojang, Microsoft or GeyserMC. "Minecraft" and "Xbox" are trademarks of Microsoft.*
