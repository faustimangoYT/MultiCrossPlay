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
package io.github.faustimangoyt.multicrossplay;

import com.mojang.brigadier.CommandDispatcher;
import io.github.faustimangoyt.multicrossplay.geyser.GeyserSetup;
import io.github.faustimangoyt.multicrossplay.xbox.XboxService;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
//? if >=26.4 {
import net.minecraft.commands.CommandPermissionLevels;
//?}
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Dedicated servers have no screen. An operator links the Xbox account that shows the server in Bedrock's Friends tab
 * with {@code /multicrossplay link} (console or op level 4); the one-time code is shown only to whoever ran it and in the
 * console. Nothing signs in on its own, so nobody else with console access can link their account unnoticed.
 */
final class DedicatedServerSupport {
    private DedicatedServerSupport() {
    }

    static void install(CrossplayRuntime runtime) {
        XboxService xbox = runtime.xbox();
        AtomicReference<String> lastCode = new AtomicReference<>();
        AtomicReference<CommandSourceStack> requester = new AtomicReference<>();

        runtime.addListener(new CrossplayRuntime.Listener() {
            @Override
            public void onStatusChanged() {
                XboxService.DeviceCode code = xbox.deviceCode();
                if (xbox.state() == XboxService.State.SIGNING_IN && code != null && !code.userCode().equals(lastCode.getAndSet(code.userCode()))) {
                    MultiCrossPlay.LOGGER.info("==================================================================");
                    MultiCrossPlay.LOGGER.info(" MultiCrossPlay++: show this server in Bedrock's Friends tab");
                    MultiCrossPlay.LOGGER.info(" 1) Open {}", code.verificationUri());
                    MultiCrossPlay.LOGGER.info(" 2) Enter the code: {}  (valid for 15 minutes)", code.userCode());
                    MultiCrossPlay.LOGGER.info(" 3) Sign in with the Xbox account that should host the server");
                    MultiCrossPlay.LOGGER.info("==================================================================");
                    tell(requester.get(), "Open " + code.verificationUri() + " and enter the code " + code.userCode()
                        + " (valid for 15 minutes), then sign in with the Xbox account that should host this server.");
                } else if (xbox.state() == XboxService.State.SIGNED_IN && lastCode.getAndSet(null) != null) {
                    MultiCrossPlay.LOGGER.info("[MultiCrossPlay++] Xbox account linked: {}", xbox.gamertag());
                    tell(requester.getAndSet(null), "Xbox account linked: " + xbox.gamertag());
                } else if (xbox.state() == XboxService.State.ERROR && lastCode.getAndSet(null) != null) {
                    MultiCrossPlay.LOGGER.warn("[MultiCrossPlay++] Xbox linking did not finish ({}). Run /multicrossplay link to try again.", xbox.errorKind());
                    tell(requester.getAndSet(null), "Linking did not finish. Run /multicrossplay link to try again.");
                } else if (xbox.state() == XboxService.State.SIGNED_OUT && xbox.errorKind() == XboxService.ErrorKind.LINK_EXPIRED) {
                    MultiCrossPlay.LOGGER.warn("[MultiCrossPlay++] The linked Xbox account must be linked again: run /multicrossplay link");
                }
            }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher, runtime, requester));
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher, CrossplayRuntime runtime,
                                 AtomicReference<CommandSourceStack> requester) {
        XboxService xbox = runtime.xbox();
        dispatcher.register(Commands.literal("multicrossplay")
            //? if >=26.4 {
            .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_OWNERS))
            //?} else {
            /*.requires(Commands.hasPermission(Commands.LEVEL_OWNERS))
            *///?}
            .executes(context -> status(context.getSource(), runtime))
            .then(Commands.literal("status").executes(context -> status(context.getSource(), runtime)))
            .then(Commands.literal("link").executes(context -> {
                if (xbox.isSignedIn()) {
                    tell(context.getSource(), "Already linked as " + xbox.gamertag() + ". Use /multicrossplay unlink first to change it.");
                    return 0;
                }
                requester.set(context.getSource());
                tell(context.getSource(), "Asking Microsoft for a sign-in code...");
                xbox.signIn();
                return 1;
            }))
            .then(Commands.literal("unlink").executes(context -> {
                xbox.signOut();
                tell(context.getSource(), "Xbox account unlinked; the server is no longer shown in Bedrock's Friends tab.");
                return 1;
            })));
    }

    private static int status(CommandSourceStack source, CrossplayRuntime runtime) {
        XboxService xbox = runtime.xbox();
        String account = xbox.isSignedIn() ? "linked as " + xbox.gamertag() : "not linked (run /multicrossplay link)";
        tell(source, "Bedrock port " + GeyserSetup.bedrockPort() + ", " + runtime.mode().name().toLowerCase(java.util.Locale.ROOT)
            + "; Xbox " + account + (xbox.isBroadcasting() ? ", visible in the Friends tab" : ""));
        return 1;
    }

    /** Safe from any thread: the reply is sent on the server thread. */
    private static void tell(CommandSourceStack source, String message) {
        if (source != null) {
            source.getServer().execute(() -> source.sendSuccess(() -> Component.literal("[MultiCrossPlay++] " + message), false));
        }
    }
}
