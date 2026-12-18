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
package io.github.faustimangoyt.multicrossplay.mixin.client;

import io.github.faustimangoyt.multicrossplay.client.Mc;
import io.github.faustimangoyt.multicrossplay.client.screen.SettingsScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * World Options (Java 26.4's home for LAN hosting): adds a "MultiCrossPlay++..." button to the Multiplayer section, so
 * crossplay settings and the Xbox link are right next to the LAN switch. Turning LAN on there already starts crossplay
 * (the integrated server's publish path is hooked), exactly like the pause-menu button.
 */
@Mixin(WorldOptionsScreen.class)
public abstract class WorldOptionsScreenMixin extends Screen {
    protected WorldOptionsScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "multiplayerOptions", at = @At("TAIL"))
    private void multicrossplay$addCrossplayButton(LinearLayout layout, IntegratedServer server, CallbackInfo ci) {
        layout.addChild(Button.builder(Component.translatable("multicrossplay.world_options.button"),
                button -> Mc.setScreen(this.minecraft, new SettingsScreen(this)))
            .width(308)
            .tooltip(Tooltip.create(Component.translatable("multicrossplay.world_options.button.tooltip")))
            .build());
    }
}
