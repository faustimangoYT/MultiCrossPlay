![Your Bedrock friends join your Java world](https://raw.githubusercontent.com/faustimangoYT/multicrossplay/main/branding/gallery/01-play-with-bedrock-friends.png)

**Play your Java world with friends on Switch, Xbox, PlayStation, phones and Windows. Only you install a mod. They install nothing.**

Press **Esc → Open to LAN** and your singleplayer world is open to Minecraft Bedrock Edition. Your Xbox friends see it in their **Friends tab** and join with one tap, at home or on a different Wi-Fi. No server to rent, no Realms, no Hamachi, no IP or port to type, no Geyser setup, no config files.

**How it works, in 3 steps**

1. Install [Fabric](https://fabricmc.net/use/installer/), [Fabric API](https://modrinth.com/mod/fabric-api) and this mod (pick the file for your Minecraft version).
2. Open a world, press **Esc → Open to LAN**.
3. The first time, link your Xbox account with the short code shown on screen (once, not per world). Done: your Bedrock friends see your world in their Friends tab.

Players on your own network also see it under **LAN Games** right away, even without linking Xbox.

[![Support MultiCrossPlay++ on Ko-fi](https://img.shields.io/badge/Ko--fi-Support%20the%20mod-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/Fausti)

**Why people use it**

- **Zero setup for your friends.** Consoles and phones cannot install mods; they don't need to. They join from the normal Bedrock menu.
- **Speaks the current Bedrock.** Version 1.0.0 speaks Bedrock 26.70 and 26.71, the version consoles and phones run in December 2026. When Bedrock updates, update the mod.
- **Java gameplay for everyone.** It is your Java world: Java blocks, mobs, redstone, commands and datapacks. Bedrock players play by Java rules.
- **Xbox achievements stay on** for Bedrock players (except in Creative, same as Bedrock).
- **Emote = swap hands.** Bedrock players use any emote to swap main hand and off hand, like Java's F key (torch in the off hand!).
- **Automatic router setup (UPnP).** It opens one WebRTC port while you host so friends outside your house can join, and closes it afterwards. Nobody can join by IP from the Internet.
- **Safe by design.** Your world is published as friends-only. Sign-in uses Microsoft's own code page; your password never touches Minecraft or this mod, and the sign-in is stored encrypted. The mod never reads, adds or removes friends.
- **118 languages**, including English, Spanish, Portuguese, French, German, Russian, Chinese, Japanese and Korean.
- **Dedicated servers too.** Drop it on a Fabric server and run `/multicrossplay link` once.

![Esc, Open to LAN, that's it](https://raw.githubusercontent.com/faustimangoYT/multicrossplay/main/branding/gallery/02-one-click-open-to-lan.png)

**Which file do I download?**

| Your Minecraft Java | File | Java |
|---|---|---|
| 26.4, 26.4.1 | `MultiCrossPlay-1.0.0+mc26.4.jar` | 25 |
| 26.3 | `MultiCrossPlay-1.0.0+mc26.3.jar` | 25 |
| 26.2 | `MultiCrossPlay-1.0.0+mc26.2.jar` | 25 |
| 26.1, 26.1.1, 26.1.2 | `MultiCrossPlay-1.0.0+mc26.1.2.jar` | 25 |
| 1.21.11 | `MultiCrossPlay-1.0.0+mc1.21.11.jar` | 21 |

Each file already contains everything it needs (Geyser, Floodgate, MCXboxBroadcast and, for 1.21.11 to 26.3, ViaFabric). The only other mod you need is Fabric API.

**FAQ**

- **Can I play Minecraft Java with friends on Bedrock?** Yes. Install MultiCrossPlay++ on Java, open your world to LAN, and friends on Switch, Xbox, PlayStation, phones, tablets and Windows join from their Friends tab. Geyser and Floodgate are already inside.
- **Do I need a server, Aternos or Realms?** No. Your singleplayer world is the server while it is open to LAN. The same mod also works on a Fabric server if you have one.
- **Does it work on a different Wi-Fi, without Hamachi?** Usually, yes, through the Xbox Friends tab, with no Hamachi, VPN or IP to type. The mod asks your router to open the one port it needs (UPnP). If UPnP is off or your internet provider uses CGNAT, friends on other networks may not connect: turn on UPnP in your router or forward UDP port 19133.
- **Is it free?** Yes, free and open source (GPL-3.0).
- **Do my friends need Game Pass or Realms?** No Realms. On consoles they need what Minecraft already requires for any online play: Xbox Game Pass Essential (formerly Core) on Xbox, PlayStation Plus on PlayStation and Nintendo Switch Online on Switch. Phones, tablets and Windows need no subscription.
- **Do I need to own Bedrock?** No. You need a free Microsoft/Xbox account to link once. Your friends use their own Bedrock.
- **Is my world public?** No. It is never listed publicly: it shows up only for your Xbox friends and for players on your own network, and only while it is open to LAN.
- **Does it work with other mods?** It is a normal Fabric mod that needs only Fabric API, and it is tested with Fabulously Optimized. Do not add a separate Geyser or Floodgate jar. Content that exists only in a mod may look different for Bedrock players.
- **Can my Java friends join too?** Yes, on the same network, through the normal LAN list. Java friends on another network cannot join through MultiCrossPlay++: it brings in Bedrock players.
- **My friends don't see my world.** Check that the Xbox link worked (the mod's settings show Linked as your gamertag) and that your Xbox privacy settings let friends see your online status and join your games.
- **Does it change my world?** It does not convert or lock your world. Close LAN or leave the world and crossplay stops. Bedrock players' inventories are saved like any other player's, and without the mod the world opens as a normal Java world.

**Support the project.** MultiCrossPlay++ is free and made by one person. If it saved you from renting a server, you can buy me a coffee on [Ko-fi](https://ko-fi.com/Fausti). Every Bedrock update means more testing, and your support keeps it going.

**Found a bug or have an idea?** Open an issue on [GitHub](https://github.com/faustimangoYT/multicrossplay/issues) or visit the [website](https://multicrossplay.netlify.app).

**Credits.** Built on the great work of [GeyserMC](https://geysermc.org) (Geyser, Floodgate), [MCXboxBroadcast](https://github.com/MCXboxBroadcast/Broadcaster) by rtm516 and [ViaFabric/ViaVersion](https://github.com/ViaVersion). Full licenses and credits are inside the mod (Settings → Credits & licenses) and on GitHub. MultiCrossPlay++ is free and open source (GPL-3.0). Not an official Minecraft product; not approved by or associated with Mojang or Microsoft.
