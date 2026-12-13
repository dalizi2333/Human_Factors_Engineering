package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.MachineApproach;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// LDLib sends its own open packet. Ignore item and player screens.
@Pseudo
@Mixin(targets = "com.lowdragmc.lowdraglib.gui.factory.UIFactory", remap = false)
abstract class LdLibBlockMenuMixin {
    @Shadow(remap = false)
    public abstract boolean openUI(Object holder, ServerPlayer player);

    @Inject(method = "openUI(Ljava/lang/Object;Lnet/minecraft/server/level/ServerPlayer;)Z",
            at = @At("HEAD"), cancellable = true)
    private void humanFactors$deferTile(Object holder, ServerPlayer player,
                                        CallbackInfoReturnable<Boolean> callback) {
        if (player == null) return;
        Runnable open = () -> openUI(holder, player);
        if (holder instanceof MachineApproach.BlockUiPosition script) {
            if (MachineApproach.deferMenu(player, script.pos(), open)) callback.setReturnValue(true);
            return;
        }
        BlockEntity tile = holder instanceof BlockEntity block ? block
                : holder instanceof MachineApproach.TileHolder wrapper ? wrapper.getHolder() : null;
        if (tile != null && tile.getLevel() == player.serverLevel() && !tile.isRemoved()
                && MachineApproach.deferMenu(player, tile.getBlockPos(), open)) {
            callback.setReturnValue(true);
        }
    }
}
