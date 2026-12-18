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
package io.github.faustimangoyt.multicrossplay.client.screen;

import io.github.faustimangoyt.multicrossplay.client.Mc;
import io.github.faustimangoyt.multicrossplay.MultiCrossPlay;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Credits and licenses of every project MultiCrossPlay++ bundles or builds on.
 */
public final class CreditsScreen extends Screen {
    private final @Nullable Screen parent;
    private HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
    private @Nullable ScrollableLayout scroll;

    public CreditsScreen(@Nullable Screen parent) {
        super(Component.translatable("multicrossplay.credits.title"));
        this.parent = parent;
    }

    private static String creditsText() {
        try (InputStream in = CreditsScreen.class.getResourceAsStream("/assets/multicrossplay/credits.txt")) {
            if (in != null) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            MultiCrossPlay.LOGGER.debug("[MultiCrossPlay++] Could not read credits", e);
        }
        return "See CREDITS.md at https://github.com/faustimangoYT/MultiCrossPlay";
    }

    @Override
    protected void init() {
        layout.addTitleHeader(title, font);
        LinearLayout content = LinearLayout.vertical().spacing(4);
        content.addChild(new MultiLineTextWidget(Component.literal(creditsText()), font).setMaxWidth(Math.min(width - 40, 360)));
        scroll = new ScrollableLayout(minecraft, content, layout.getContentHeight());
        layout.addToContents(scroll);
        layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).width(200).build());
        layout.visitWidgets(this::addRenderableWidget);
        repositionElements();
    }

    @Override
    protected void repositionElements() {
        if (scroll != null) {
            scroll.arrangeElements();
            scroll.setMaxHeight(layout.getContentHeight());
            //? if >=26.1 {
            scroll.setMinHeight(layout.getContentHeight());
            //?}
        }
        layout.arrangeElements();
        if (scroll != null) {
            scroll.setPosition((width - scroll.getWidth()) / 2, layout.getHeaderHeight());
        }
    }

    @Override
    public void onClose() {
        Mc.setScreen(minecraft, parent);
    }
}
