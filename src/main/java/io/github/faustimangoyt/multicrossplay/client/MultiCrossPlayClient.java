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
package io.github.faustimangoyt.multicrossplay.client;

import io.github.faustimangoyt.multicrossplay.CrossplayRuntime;
import io.github.faustimangoyt.multicrossplay.MultiCrossPlay;
import io.github.faustimangoyt.multicrossplay.config.McpConfig;
import io.github.faustimangoyt.multicrossplay.geyser.GeyserSetup;
import io.github.faustimangoyt.multicrossplay.xbox.XboxService;
import io.github.faustimangoyt.multicrossplay.client.screen.SettingsScreen;
import io.github.faustimangoyt.multicrossplay.client.screen.XboxLinkScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
//? if >=26.1 {
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
//?} else {
/*import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
*///?}
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

/**
 * Client entry point: chat/toast feedback, following compatible servers and clean shutdown.
 */
public final class MultiCrossPlayClient implements ClientModInitializer {
    private CrossplayRuntime.Mode lastMode = CrossplayRuntime.Mode.IDLE;
    private boolean lastBroadcasting;
    private boolean lastRouterOpen;
    private XboxService.State lastXboxState;

    @Override
    public void onInitializeClient() {
        CrossplayRuntime runtime = MultiCrossPlay.runtime();
        lastXboxState = runtime.xbox().state();
        runtime.addListener(new CrossplayRuntime.Listener() {
            @Override
            public void onStatusChanged() {
                onStatus(runtime);
            }

            @Override
            public void onBedrockPlayerJoined(String name) {
                if (MultiCrossPlay.config().get().joinToasts) {
                    ClientUi.joinToast(Component.translatable("multicrossplay.toast.joined.title"),
                        Component.translatable("multicrossplay.toast.joined", name));
                }
            }

            @Override
            public void onStartFailed() {
                ClientUi.chat(Component.translatable("multicrossplay.chat.start_failed", String.valueOf(GeyserSetup.bedrockPort()))
                    .withStyle(ChatFormatting.RED));
            }

            @Override
            public void onBedrockPlayerLeft(String name) {
                if (MultiCrossPlay.config().get().joinToasts) {
                    ClientUi.joinToast(Component.translatable("multicrossplay.toast.left.title"),
                        Component.translatable("multicrossplay.toast.left", name));
                }
            }
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> RemoteServerWatcher.onJoin(client));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> RemoteServerWatcher.onDisconnect());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            io.github.faustimangoyt.multicrossplay.geyser.GeyserSetup.host().shutdown();
            runtime.shutdown();
        });

        // Settings and Xbox linking without Mod Menu: /multicrossplay, /multicrossplay link
        //? if >=26.1 {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> dispatcher.register(
            ClientCommands.literal("multicrossplay")
                .executes(context -> openLater(mc -> new SettingsScreen(null)))
                .then(ClientCommands.literal("link").executes(context -> openLater(mc -> new XboxLinkScreen(null, false))))));
        //?} else {
        /*ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> dispatcher.register(
            ClientCommandManager.literal("multicrossplay")
                .executes(context -> openLater(mc -> new SettingsScreen(null)))
                .then(ClientCommandManager.literal("link").executes(context -> openLater(mc -> new XboxLinkScreen(null, false))))));
        *///?}
    }

    /** Opens a screen after the chat screen that ran the command has closed. */
    private static int openLater(java.util.function.Function<Minecraft, net.minecraft.client.gui.screens.Screen> screen) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> Mc.setScreen(mc, screen.apply(mc)));
        return 1;
    }

    /** "[Link now]": clicking it runs /multicrossplay link, which opens the linking screen. */
    private static Component linkAction() {
        return Component.translatable("multicrossplay.chat.link_action").withStyle(style -> style
            .withColor(ChatFormatting.AQUA)
            .withUnderlined(true)
            .withClickEvent(new ClickEvent.RunCommand("/multicrossplay link"))
            .withHoverEvent(new HoverEvent.ShowText(Component.translatable("multicrossplay.settings.xbox.link"))));
    }

    /** Turns state changes into a few clear chat lines (never spams: only on transitions). */
    private synchronized void onStatus(CrossplayRuntime runtime) {
        McpConfig config = MultiCrossPlay.config().get();
        XboxService xbox = runtime.xbox();
        CrossplayRuntime.Mode mode = runtime.mode();

        if (mode == CrossplayRuntime.Mode.HOSTING && lastMode != CrossplayRuntime.Mode.HOSTING) {
            ClientUi.chat(Component.translatable("multicrossplay.chat.hosting").withStyle(ChatFormatting.GREEN));
            ClientUi.chat(Component.translatable("multicrossplay.chat.hosting.lan", String.valueOf(GeyserSetup.bedrockPort())).withStyle(ChatFormatting.GRAY));
            if (config.xboxBroadcast && !xbox.isSignedIn()) {
                ClientUi.chat(Component.translatable("multicrossplay.chat.link_needed", linkAction()).withStyle(ChatFormatting.YELLOW));
            }
            LanActions.onHostingStarted(Minecraft.getInstance());
        }
        if (mode != CrossplayRuntime.Mode.HOSTING && lastMode == CrossplayRuntime.Mode.HOSTING) {
            ClientUi.chat(Component.translatable("multicrossplay.chat.stopped").withStyle(ChatFormatting.GRAY));
        }

        boolean broadcasting = xbox.isBroadcasting();
        if (broadcasting && !lastBroadcasting && mode == CrossplayRuntime.Mode.HOSTING) {
            ClientUi.toast(Component.translatable("multicrossplay.toast.visible.title"),
                Component.translatable("multicrossplay.toast.visible", xbox.gamertag() != null ? xbox.gamertag() : "Xbox"));
        }

        boolean routerOpen = runtime.externalIp() != null;
        if (routerOpen && !lastRouterOpen && mode == CrossplayRuntime.Mode.HOSTING) {
            // Never print the public IP: players often stream or record their screen
            ClientUi.chat(Component.translatable("multicrossplay.chat.router_open").withStyle(ChatFormatting.GRAY));
        }

        XboxService.State xboxState = xbox.state();
        if (xboxState == XboxService.State.SIGNED_OUT && lastXboxState == XboxService.State.SIGNED_IN
            && xbox.errorKind() == XboxService.ErrorKind.LINK_EXPIRED) {
            ClientUi.chat(Component.translatable("multicrossplay.chat.link_expired", linkAction()).withStyle(ChatFormatting.YELLOW));
        }
        if (xboxState == XboxService.State.SIGNED_IN && lastXboxState != XboxService.State.SIGNED_IN) {
            LanActions.linkRenewed();
        }
        if (xboxState == XboxService.State.SIGNED_IN && lastXboxState == XboxService.State.SIGNING_IN) {
            ClientUi.toast(Component.translatable("multicrossplay.toast.linked.title"),
                Component.translatable("multicrossplay.toast.linked", xbox.gamertag() != null ? xbox.gamertag() : "Xbox"));
        }

        lastMode = mode;
        lastBroadcasting = broadcasting;
        lastRouterOpen = routerOpen;
        lastXboxState = xboxState;
    }
}
