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

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Small helpers to talk to the player. Safe to call from any thread: everything is moved to the render thread.
 */
public final class ClientUi {
    private static final SystemToast.SystemToastId TOAST = new SystemToast.SystemToastId(5000L);
    private static final SystemToast.SystemToastId JOIN_TOAST = new SystemToast.SystemToastId(3500L);

    private ClientUi() {
    }

    public static MutableComponent prefix() {
        return Component.literal("[").withStyle(ChatFormatting.DARK_GRAY)
            .append(Component.literal("MultiCrossPlay").withStyle(ChatFormatting.GREEN))
            .append(Component.literal("++").withStyle(ChatFormatting.AQUA))
            .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Adds a message to the chat (client-side only, never sent to a server). */
    public static void chat(Component message) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.player != null) {
                Component full = prefix().append(message);
                mc.gui.hud.getChat().addClientSystemMessage(full);
                mc.getNarrator().saySystemQueued(message);
            }
        });
    }

    public static void toast(Component title, Component message) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> SystemToast.addOrUpdate(mc.gui.toastManager(), TOAST, title, message));
    }

    public static void joinToast(Component title, Component message) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> SystemToast.add(mc.gui.toastManager(), JOIN_TOAST, title, message));
    }
}
