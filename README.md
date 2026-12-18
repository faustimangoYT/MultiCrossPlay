<p align="center">
  <img src="branding/icon_400.png" alt="MultiCrossPlay++ icon" width="160">
</p>

<h1 align="center">MultiCrossPlay++</h1>

<p align="center">
  <b>Your Java world, open to every Bedrock friend.</b><br>
  Xbox · PlayStation · Nintendo Switch · Phones &amp; tablets · Windows: they join from their Friends tab and install nothing.
</p>

<p align="center">
  Minecraft Java <b>26.4</b> and <b>26.4.1</b> · Fabric · <a href="LICENSE">GPL-3.0</a>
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
- **Xbox achievements keep unlocking** for Bedrock players. Players who join in Creative get no achievements, as in Bedrock itself.

Bedrock players appear in your world with a `.` before their gamertag (for example `.SteveOnSwitch`), so their name never clashes with a Java account.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer for Minecraft 26.4 or 26.4.1, and [Fabric API](https://modrinth.com/mod/fabric-api). Fabulously Optimized works too.
2. Download [`MultiCrossPlay-1.0.0+mc26.4.jar`](releases/MultiCrossPlay-1.0.0+mc26.4.jar) (SHA-256 in [`releases/SHA256SUMS.txt`](releases/SHA256SUMS.txt)) and put it in your `mods` folder. **Do not add Geyser or Floodgate**: they are already inside, patched for 26.4.
3. Start the game, open a world, press **Esc → Open to LAN**.
4. The first time, link your Xbox account (a Microsoft code page, once). That's it, forever.

Settings: *World Options → Crossplay (MultiCrossPlay++)…*, [Mod Menu](https://modrinth.com/mod/modmenu), or `/multicrossplay` in chat.

**Languages:** every language Minecraft offers. English and Spanish are written by hand; the "Open to LAN" button uses Minecraft's own translation in each language; the remaining texts are machine-translated (NLLB-200) and fall back to English wherever a translation could not be validated. Corrections are welcome as pull requests to `src/main/resources/assets/multicrossplay/lang/`.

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

MultiCrossPlay++ also runs on a Fabric server: drop the jar in the server's `mods` folder (on Aternos: *Mods* tab, search "MultiCrossPlay++") and the server accepts Bedrock players, with Geyser and Floodgate already inside. The admin's own `config/Geyser-Fabric/config.yml` is respected; MultiCrossPlay++ only forces privacy settings and keeps Xbox achievements on for Bedrock players (switch `bedrockAchievements` in `config/multicrossplay.json`). For direct-IP joins set `transport: both` in Geyser's config.

Optionally, the server can show itself in the Friends tab 24/7 with an Xbox account of its own (create a free one, for example named after the server, and have players add it as a friend). An operator links it once:

```
/multicrossplay link     shows a Microsoft code (valid 15 minutes)
/multicrossplay status   port, linked account, visibility
/multicrossplay unlink
```

## FAQ

**My friends don't see me.** Check that the Xbox link worked (settings show *Linked as …*). Your Xbox privacy must allow friends to see your presence and join your games.

**Can people outside my house join without being my friends?** No. Only through the Friends tab, which Xbox restricts to your friends.

**Does it work with Fabulously Optimized?** Yes. It was built against FO 16 for 26.4.

**Java friends?** Java players join your world the vanilla way (LAN on the same network).

**Minecraft says MultiCrossPlay++ needs `geyser-fabric 2.12.2-mcp.1`.** Another Geyser or Floodgate jar is in your `mods` folder. Remove it: MultiCrossPlay++ already includes both, patched for 26.4.

## Building from source

Requirements: JDK 25, git, internet.

```bash
scripts/build-deps.sh      # rebuilds the bundled Geyser (patched) and Floodgate from their public source
./gradlew build            # the mod jar is in build/libs/
```

The Geyser patch is in [`patches/geyser/`](patches/geyser). Exact upstream commits are in `patches/geyser/BASE_COMMIT` and `patches/FLOODGATE_COMMIT`.

## Credits and license

MultiCrossPlay++ is free software under the **GNU GPL v3.0**. It bundles **Geyser** and **Floodgate** by GeyserMC (MIT) and a modified core of **MCXboxBroadcast** by rtm516 and contributors (GPL-3.0), plus the libraries listed in [CREDITS.md](CREDITS.md) and [NOTICE.md](NOTICE.md). Thank you to all of them.

*Not an official Minecraft product. Not approved by or associated with Mojang, Microsoft or GeyserMC. "Minecraft" and "Xbox" are trademarks of Microsoft.*
