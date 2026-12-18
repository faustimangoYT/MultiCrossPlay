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
package io.github.faustimangoyt.multicrossplay.mixin.embedded;

import io.github.faustimangoyt.multicrossplay.geyser.embedded.EmbeddedServerBridge;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if <26.2 {
/*import net.minecraft.world.level.GameType;
*///?}

/**
 * Starts crossplay when a singleplayer world is opened to LAN, however that happened (pause menu, World Options or
 * /publish), and stops it when the world stops being shared. Only the vanilla publish path is observed; what it does
 * is never changed.
 */
@Mixin(IntegratedServer.class)
public abstract class IntegratedServerMixin {
    //? if <26.2 {
    /*@Inject(method = "publishServer(Lnet/minecraft/world/level/GameType;ZI)Z", at = @At("RETURN"))
    private void multicrossplay$onPublished(GameType gameType, boolean commands, int port, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            EmbeddedServerBridge.onPublished((MinecraftServer) (Object) this, port);
        }
    }
    *///?} else {
    @Inject(method = "publishServer(Lnet/minecraft/server/MinecraftServer$MultiplayerScope;I)Z", at = @At("RETURN"))
    private void multicrossplay$onPublished(MinecraftServer.MultiplayerScope scope, int port, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            EmbeddedServerBridge.onPublished((MinecraftServer) (Object) this, port);
        }
    }

    @Inject(method = "unpublishServer()Z", at = @At("RETURN"))
    private void multicrossplay$onUnpublished(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            EmbeddedServerBridge.onUnpublished((MinecraftServer) (Object) this);
        }
    }
    //?}
}
