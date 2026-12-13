package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.MachineApproach;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerMovementMixin {
    @Shadow public ServerPlayer player;
    @Shadow @Final private MinecraftServer server;

    @Inject(method = "handleMovePlayer", at = @At("HEAD"), cancellable = true)
    private void humanFactors$holdPosition(ServerboundMovePlayerPacket packet, CallbackInfo callback) {
        // Off-thread packets still take vanilla's scheduling path to the server thread.
        if (server.isSameThread() && MachineApproach.isActive(player)) {
            callback.cancel();
        }
    }
}
