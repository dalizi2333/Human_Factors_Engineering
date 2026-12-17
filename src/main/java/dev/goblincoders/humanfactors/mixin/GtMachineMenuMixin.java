package dev.goblincoders.humanfactors.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.goblincoders.humanfactors.MachineApproach;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// GTCEu 8 resolves both overloads to a position before handing off to ModularUI.
@Pseudo
@Mixin(targets = "com.gregtechceu.gtceu.api.mui.factory.MachineUIFactory", remap = false)
abstract class GtMachineMenuMixin {
    @Shadow public abstract void open(Player player, BlockPos pos);

    @Inject(method = "open(Lnet/minecraft/server/level/ServerPlayer;Lcom/gregtechceu/gtceu/api/machine/feature/IMuiMachine;)V",
            at = @At(value = "NEW", target = "brachy/modularui/factory/PosGuiData"), cancellable = true)
    private void humanFactors$machine(CallbackInfo callback, @Local(argsOnly = true) ServerPlayer player,
                                      @Local BlockPos pos) {
        humanFactors$defer(player, pos, callback);
    }

    @Inject(method = "open(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;)V",
            at = @At("HEAD"), cancellable = true)
    private void humanFactors$position(Player player, BlockPos pos, CallbackInfo callback) {
        if (player instanceof ServerPlayer server) humanFactors$defer(server, pos, callback);
    }

    private void humanFactors$defer(ServerPlayer player, BlockPos pos, CallbackInfo callback) {
        if (MachineApproach.deferMenu(player, pos, () -> open(player, pos))) callback.cancel();
    }
}
