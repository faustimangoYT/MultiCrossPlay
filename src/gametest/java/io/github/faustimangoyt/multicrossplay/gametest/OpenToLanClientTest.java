package io.github.faustimangoyt.multicrossplay.gametest;

import io.github.faustimangoyt.multicrossplay.MultiCrossPlay;
import io.github.faustimangoyt.multicrossplay.geyser.GeyserSetup;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.PauseScreen;
import org.geysermc.geyser.GeyserImpl;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The real player path, end to end, in a real client: create a singleplayer world, open the pause menu, press the
 * MultiCrossPlay++ "Open to LAN" button, skip the one-time Xbox screen, and check that Geyser came up inside the game.
 * It then waits so an external Bedrock test client can join the world (scripts write a marker with the port).
 */
public final class OpenToLanClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.waitTicks(100);
            context.setScreen(() -> new PauseScreen(true));
            context.waitTicks(10);
            context.takeScreenshot("multicrossplay-pause-menu");

            //? if >=26.2 {
            // MultiCrossPlay++'s one-click button (Java 26.2+ moved LAN into World Options)
            context.clickScreenButton("multicrossplay.button.open_lan");
            //?} else {
            /*// Minecraft's own path: Open to LAN -> Start LAN World (MultiCrossPlay++ hooks the publish itself)
            context.clickScreenButton("menu.shareToLan");
            context.waitTicks(10);
            context.takeScreenshot("multicrossplay-share-to-lan");
            context.clickScreenButton("lanServer.start");
            *///?}
            context.waitTicks(10);
            // First time: the one-time Xbox link screen appears; "Not now" for the test
            if (context.tryClickScreenButton("multicrossplay.link.later")) {
                context.waitTicks(5);
            }

            context.waitFor(mc -> GeyserImpl.getInstance() != null && GeyserImpl.getInstance().isEnabled(), 20 * 60);
            boolean published = context.computeOnClient(mc -> mc.getSingleplayerServer() != null && mc.getSingleplayerServer().isPublished());
            if (!published) {
                throw new AssertionError("The world was not opened to LAN");
            }
            int port = GeyserSetup.bedrockPort();
            MultiCrossPlay.LOGGER.info("[gametest] Geyser running inside the client on Bedrock port {}", port);
            writeMarker("ready " + port);

            // Give the external Bedrock client up to 90 s to join and leave
            int waited = 0;
            while (waited < 20 * 90 && !Files.exists(Path.of(System.getProperty("java.io.tmpdir"), "mcp-gametest-done"))) {
                context.waitTicks(20);
                waited += 20;
            }
            context.setScreen(() -> null);
            context.waitTicks(10);
            context.takeScreenshot("multicrossplay-after-bedrock-join");

            //? if >=26.2 {
            // Pause menu now offers "Close LAN"
            context.setScreen(() -> new PauseScreen(true));
            context.waitTicks(10);
            context.takeScreenshot("multicrossplay-pause-menu-hosting");
            context.clickScreenButton("multicrossplay.button.close_lan");
            context.waitFor(mc -> GeyserImpl.getInstance() == null || !GeyserImpl.getInstance().isEnabled(), 20 * 30);
            writeMarker("closed");
            //?}
        }
        // Closing the world always ends crossplay for it
        context.waitFor(mc -> GeyserImpl.getInstance() == null || !GeyserImpl.getInstance().isEnabled(), 20 * 30);
        writeMarker("world-closed");
    }

    private static void writeMarker(String text) {
        try {
            Files.writeString(Path.of(System.getProperty("java.io.tmpdir"), "mcp-gametest-state"), text);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
