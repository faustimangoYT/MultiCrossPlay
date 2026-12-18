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
import io.github.faustimangoyt.multicrossplay.xbox.XboxService;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.net.URI;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * The one-time Xbox link, done entirely inside Minecraft: shows the Microsoft code, opens the page only if the player
 * clicks, and closes itself when done. Nothing is typed into Minecraft: the password only ever goes to Microsoft.
 */
public final class XboxLinkScreen extends Screen {
    private static final Pattern SAFE_CODE = Pattern.compile("[A-Z0-9-]{4,16}");

    private final @Nullable Screen parent;
    private final boolean fromLan;
    private HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
    private String renderedSignature = "";

    public XboxLinkScreen(@Nullable Screen parent, boolean fromLan) {
        super(Component.translatable("multicrossplay.link.title"));
        this.parent = parent;
        this.fromLan = fromLan;
    }

    private static XboxService xbox() {
        return MultiCrossPlay.runtime().xbox();
    }

    @Override
    protected void init() {
        XboxService xbox = xbox();
        if (xbox.state() == XboxService.State.SIGNED_OUT) {
            xbox.signIn(); // Fetch the code right away: one click less for the player
        }
        layout.addTitleHeader(title, font);
        LinearLayout content = layout.addToContents(LinearLayout.vertical().spacing(8));
        content.defaultCellSetting().alignHorizontallyCenter();
        int textWidth = Math.min(width - 40, 320);

        content.addChild(new MultiLineTextWidget(Component.translatable("multicrossplay.link.why"), font)
            .setMaxWidth(textWidth).setCentered(true));

        XboxService.DeviceCode code = xbox.deviceCode();
        switch (xbox.state()) {
            case SIGNED_IN -> content.addChild(new MultiLineTextWidget(
                Component.translatable("multicrossplay.link.done", Objects.requireNonNullElse(xbox.gamertag(), "Xbox"))
                    .withStyle(ChatFormatting.GREEN), font).setMaxWidth(textWidth).setCentered(true));
            case SIGNING_IN -> {
                if (code == null || !SAFE_CODE.matcher(code.userCode()).matches()) {
                    content.addChild(new StringWidget(Component.translatable("multicrossplay.link.waiting").withStyle(ChatFormatting.GRAY), font));
                } else {
                    content.addChild(new StringWidget(Component.translatable("multicrossplay.link.step1"), font));
                    content.addChild(new StringWidget(Component.literal(code.userCode()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), font));
                    LinearLayout buttons = content.addChild(LinearLayout.horizontal().spacing(8));
                    buttons.addChild(Button.builder(Component.translatable("multicrossplay.link.open"), b -> openLink(code)).width(150).build());
                    buttons.addChild(Button.builder(Component.translatable("multicrossplay.link.copy"), b -> {
                        minecraft.keyboardHandler.setClipboard(code.userCode());
                        b.setMessage(Component.translatable("multicrossplay.link.copied"));
                    }).width(150).build());
                    content.addChild(new MultiLineTextWidget(Component.translatable("multicrossplay.link.step2").withStyle(ChatFormatting.GRAY), font)
                        .setMaxWidth(textWidth).setCentered(true));
                }
            }
            case ERROR -> {
                content.addChild(new MultiLineTextWidget(Component.translatable("multicrossplay.link.error." + xbox.errorKind().name().toLowerCase(java.util.Locale.ROOT))
                    .withStyle(ChatFormatting.RED), font).setMaxWidth(textWidth).setCentered(true));
                content.addChild(Button.builder(Component.translatable("multicrossplay.link.retry"), b -> xbox().signIn()).width(150).build());
            }
            case SIGNED_OUT -> content.addChild(Button.builder(Component.translatable("multicrossplay.link.start"), b -> xbox().signIn()).width(200).build());
        }

        content.addChild(new MultiLineTextWidget(Component.translatable(System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win") ? "multicrossplay.link.privacy" : "multicrossplay.link.privacy.other").withStyle(ChatFormatting.DARK_GRAY), font)
            .setMaxWidth(textWidth).setCentered(true));

        Component footerLabel = xbox.state() == XboxService.State.SIGNED_IN ? CommonComponents.GUI_DONE
            : Component.translatable(fromLan ? "multicrossplay.link.later" : "gui.cancel");
        layout.addToFooter(Button.builder(footerLabel, b -> onClose()).width(200).build());
        layout.visitWidgets(this::addRenderableWidget);
        repositionElements();
        renderedSignature = signature();
    }

    private void openLink(XboxService.DeviceCode code) {
        URI uri;
        try {
            URI base = URI.create(code.verificationUri());
            boolean microsoft = "https".equalsIgnoreCase(base.getScheme()) && base.getHost() != null
                && (base.getHost().equalsIgnoreCase("www.microsoft.com") || base.getHost().equalsIgnoreCase("microsoft.com")
                || base.getHost().toLowerCase(java.util.Locale.ROOT).endsWith(".live.com"));
            if (!microsoft) {
                return; // Never open anything that is not Microsoft's sign-in page
            }
            // "otc" pre-fills the code on microsoft.com/link
            uri = base.getQuery() == null ? URI.create(base + "?otc=" + code.userCode()) : base;
        } catch (IllegalArgumentException e) {
            return;
        }
        ConfirmLinkScreen.confirmLinkNow(this, uri);
    }

    private String signature() {
        XboxService xbox = xbox();
        XboxService.DeviceCode code = xbox.deviceCode();
        return xbox.state() + "|" + (code == null ? "" : code.userCode()) + "|" + xbox.errorKind() + "|" + xbox.gamertag();
    }

    @Override
    public void tick() {
        super.tick();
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
        layout.arrangeElements();
    }

    @Override
    public void onClose() {
        if (xbox().state() == XboxService.State.SIGNING_IN) {
            xbox().cancelSignIn();
        }
        Mc.setScreen(minecraft, parent);
    }
}
