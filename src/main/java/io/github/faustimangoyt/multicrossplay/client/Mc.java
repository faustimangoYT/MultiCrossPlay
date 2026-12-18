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

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * The few client calls whose names moved between Minecraft versions, in one place (Stonecutter picks the right line
 * for each version's jar): opening a screen, the chat box and the toast manager.
 */
public final class Mc {
    private Mc() {
    }

    public static void setScreen(Minecraft mc, @Nullable Screen screen) {
        //? if >=26.2 {
        mc.gui.setScreen(screen);
        //?} else {
        /*mc.setScreen(screen);
        *///?}
    }

    public static ChatComponent chat(Minecraft mc) {
        //? if >=26.2 {
        return mc.gui.hud.getChat();
        //?} else {
        /*return mc.gui.getChat();
        *///?}
    }

    /** A message shown only to this player, like vanilla's own feedback lines. */
    public static void message(Minecraft mc, Component message) {
        //? if >=26.1 {
        chat(mc).addClientSystemMessage(message);
        //?} else {
        /*chat(mc).addMessage(message);
        *///?}
    }

    public static ToastManager toasts(Minecraft mc) {
        //? if >=26.2 {
        return mc.gui.toastManager();
        //?} else {
        /*return mc.getToastManager();
        *///?}
    }
}
