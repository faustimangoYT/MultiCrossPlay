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
import io.github.faustimangoyt.multicrossplay.CrossplayRuntime;
import io.github.faustimangoyt.multicrossplay.MultiCrossPlay;
import io.github.faustimangoyt.multicrossplay.config.McpConfig;
import io.github.faustimangoyt.multicrossplay.geyser.GeyserSetup;
import io.github.faustimangoyt.multicrossplay.xbox.XboxService;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * MultiCrossPlay++ settings (also opened from Mod Menu). Every switch is saved immediately and validated; nothing here
 * is required for the mod to work.
 */
public final class SettingsScreen extends Screen {
    private static final int WIDTH = 310;

    private final @Nullable Screen parent;
    private HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
    private @Nullable ScrollableLayout scroll;
    private String renderedSignature = "";
    private boolean checkedLink;
    private int pendingPort = -1;

    public SettingsScreen(@Nullable Screen parent) {
        super(Component.literal("MultiCrossPlay++"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        McpConfig config = MultiCrossPlay.config().get();
        CrossplayRuntime runtime = MultiCrossPlay.runtime();
        XboxService xbox = runtime.xbox();

        layout.addTitleHeader(title, font);
        LinearLayout content = LinearLayout.vertical().spacing(6);
        content.defaultCellSetting().padding(2).alignHorizontallyCenter();

        // ---- Status
        content.addChild(new StringWidget(statusLine(runtime), font).setMaxWidth(WIDTH));

        // ---- Crossplay
        content.addChild(header("multicrossplay.settings.section.crossplay"));
        content.addChild(toggle("multicrossplay.settings.crossplay", config.crossplayEnabled, (c, v) -> c.crossplayEnabled = v));
        LinearLayout portRow = content.addChild(LinearLayout.horizontal().spacing(6));
        portRow.addChild(new StringWidget(Component.translatable("multicrossplay.settings.port"), font).setMaxWidth(150));
        EditBox port = new EditBox(font, 0, 0, 80, 20, Component.translatable("multicrossplay.settings.port"));
        port.setMaxLength(5);
        port.setValue(Integer.toString(pendingPort != -1 ? pendingPort : config.bedrockPort));
        port.setTooltip(Tooltip.create(Component.translatable("multicrossplay.settings.port.tooltip", GeyserSetup.bedrockPort())));
        port.setResponder(value -> {
            try {
                int parsed = Integer.parseInt(value.trim());
                if (McpConfig.isValidBedrockPort(parsed)) {
                    pendingPort = parsed; // saved when the screen closes, not on every key
                    port.setTextColor(0xFFE0E0E0);
                    return;
                }
            } catch (NumberFormatException ignored) {
                // fall through
            }
            port.setTextColor(0xFFFF5555);
        });
        portRow.addChild(port);
        content.addChild(toggle("multicrossplay.settings.upnp", config.upnp, (c, v) -> c.upnp = v));
        content.addChild(toggle("multicrossplay.settings.achievements", config.bedrockAchievements, (c, v) -> c.bedrockAchievements = v));
        content.addChild(toggle("multicrossplay.settings.emote_offhand", config.emoteSwapsHands, (c, v) -> c.emoteSwapsHands = v));

        // ---- Xbox
        content.addChild(header("multicrossplay.settings.section.xbox"));
        content.addChild(new StringWidget(xboxLine(xbox), font).setMaxWidth(WIDTH));
        if (xbox.isSignedIn()) {
            content.addChild(Button.builder(Component.translatable("multicrossplay.settings.xbox.unlink"), b ->
                Mc.setScreen(minecraft, new ConfirmScreen(confirmed -> {
                    if (confirmed) {
                        xbox().signOut();
                    }
                    Mc.setScreen(minecraft, this);
                }, Component.translatable("multicrossplay.settings.xbox.unlink.title"),
                    Component.translatable("multicrossplay.settings.xbox.unlink.message")))).width(WIDTH).build());
        } else {
            content.addChild(Button.builder(Component.translatable("multicrossplay.settings.xbox.link"),
                b -> Mc.setScreen(minecraft, new XboxLinkScreen(this, false))).width(WIDTH).build());
        }
        content.addChild(toggle("multicrossplay.settings.broadcast", config.xboxBroadcast, (c, v) -> c.xboxBroadcast = v));
        content.addChild(toggle("multicrossplay.settings.servers", config.broadcastServers, (c, v) -> c.broadcastServers = v));

        // ---- Interface
        content.addChild(header("multicrossplay.settings.section.interface"));
        content.addChild(toggle("multicrossplay.settings.pause_button", config.pauseMenuButton, (c, v) -> c.pauseMenuButton = v));
        content.addChild(toggle("multicrossplay.settings.toasts", config.joinToasts, (c, v) -> c.joinToasts = v));

        scroll = new ScrollableLayout(minecraft, content, layout.getContentHeight());
        layout.addToContents(scroll);

        LinearLayout footer = layout.addToFooter(LinearLayout.horizontal().spacing(8));
        footer.addChild(Button.builder(Component.translatable("multicrossplay.settings.credits"),
            b -> Mc.setScreen(minecraft, new CreditsScreen(this))).width(150).build());
        footer.addChild(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).width(150).build());

        layout.visitWidgets(this::addRenderableWidget);
        repositionElements();
        renderedSignature = signature();
    }

    private static XboxService xbox() {
        return MultiCrossPlay.runtime().xbox();
    }

    private StringWidget header(String key) {
        return new StringWidget(Component.translatable(key).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD), font);
    }

    private CycleButton<Boolean> toggle(String key, boolean value, BiConsumer<McpConfig, Boolean> setter) {
        return CycleButton.onOffBuilder(value)
            .withTooltip(v -> Tooltip.create(Component.translatable(key + ".tooltip")))
            .create(0, 0, WIDTH, 20, Component.translatable(key), (button, newValue) ->
                MultiCrossPlay.config().update(c -> setter.accept(c, newValue)));
    }

    private static Component statusLine(CrossplayRuntime runtime) {
        return switch (runtime.mode()) {
            case HOSTING -> Component.translatable("multicrossplay.settings.status.hosting", GeyserSetup.bedrockPort()).withStyle(ChatFormatting.GREEN);
            case FOLLOWING_SERVER -> Component.translatable("multicrossplay.settings.status.following").withStyle(ChatFormatting.AQUA);
            case IDLE -> Component.translatable("multicrossplay.settings.status.idle").withStyle(ChatFormatting.GRAY);
        };
    }

    private static Component xboxLine(XboxService xbox) {
        return switch (xbox.state()) {
            case SIGNED_IN -> Component.translatable("multicrossplay.settings.xbox.linked",
                Objects.requireNonNullElse(xbox.gamertag(), "Xbox")).withStyle(ChatFormatting.GREEN);
            case SIGNING_IN -> Component.translatable("multicrossplay.settings.xbox.linking").withStyle(ChatFormatting.YELLOW);
            case ERROR, SIGNED_OUT -> Component.translatable("multicrossplay.settings.xbox.not_linked").withStyle(ChatFormatting.GRAY);
        };
    }

    private String signature() {
        CrossplayRuntime runtime = MultiCrossPlay.runtime();
        return runtime.mode() + "|" + runtime.xbox().state() + "|" + runtime.xbox().gamertag();
    }

    @Override
    public void tick() {
        super.tick();
        // Touching the mod's settings is one of the moments to renew an expired Xbox link
        if (!checkedLink) {
            checkedLink = true;
            if (xbox().errorKind() == XboxService.ErrorKind.LINK_EXPIRED && io.github.faustimangoyt.multicrossplay.client.LanActions.shouldAskToLink(xbox())) {
                Mc.setScreen(minecraft, new XboxLinkScreen(this, false));
                return;
            }
        }
        if (!signature().equals(renderedSignature)) {
            rebuildWidgets();
        }
    }

    @Override
    protected void rebuildWidgets() {
        layout = new HeaderAndFooterLayout(this);
        clearWidgets();
        init();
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

    private void savePendingPort() {
        int port = pendingPort;
        pendingPort = -1;
        if (port != -1 && port != MultiCrossPlay.config().get().bedrockPort) {
            MultiCrossPlay.config().update(c -> c.bedrockPort = port);
        }
    }

    @Override
    public void removed() {
        savePendingPort();
        super.removed();
    }

    @Override
    public void onClose() {
        savePendingPort();
        Mc.setScreen(minecraft, parent);
    }
}
