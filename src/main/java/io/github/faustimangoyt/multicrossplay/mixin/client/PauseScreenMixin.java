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

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.faustimangoyt.multicrossplay.MultiCrossPlay;
import io.github.faustimangoyt.multicrossplay.client.LanActions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Adds a full-width "Open to LAN" / "Close LAN" button right above "Save and Quit to Title" in singleplayer.
 * Java 26.3+ moved LAN hosting into "World Options..."; this brings back the one-click button.
 */
@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin extends Screen {
    protected PauseScreenMixin(Component title) {
        super(title);
    }

    // The full-width "Save and Quit" / "Disconnect" button (the only full-width call on 26.3+)
    @WrapOperation(
        method = "createPauseMenu",
        at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/layouts/GridLayout$RowHelper;addChild(Lnet/minecraft/client/gui/layouts/LayoutElement;I)Lnet/minecraft/client/gui/layouts/LayoutElement;")
    )
    private LayoutElement multicrossplay$addLanButton(GridLayout.RowHelper rows, LayoutElement element, int span, Operation<LayoutElement> original) {
        Minecraft mc = this.minecraft;
        if (MultiCrossPlay.config().get().pauseMenuButton && LanActions.canHost(mc)) {
            boolean open = LanActions.isOpen(mc);
            Button button = Button.builder(
                    Component.translatable(open ? "multicrossplay.button.close_lan" : "multicrossplay.button.open_lan"),
                    pressed -> {
                        if (LanActions.isOpen(mc)) {
                            LanActions.closeLan(mc);
                        } else {
                            LanActions.openLan(mc, this);
                        }
                    })
                .width(204)
                .tooltip(Tooltip.create(Component.translatable(open ? "multicrossplay.button.close_lan.tooltip" : "multicrossplay.button.open_lan.tooltip")))
                .build();
            original.call(rows, button, 2);
        }
        return original.call(rows, element, span);
    }
}
