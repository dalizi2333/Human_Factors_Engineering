package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.MachineApproach;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// ECO ports LDLib2's position-based factory to LDLib 1.
@Pseudo
@Mixin(targets = {
        "cn.dancingsnow.neoecoae.platform.ui.runtime.gui.factory.BlockUIMenuType",
        "com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType"
}, remap = false)
abstract class LdLib2BlockMenuMixin {
    @Shadow(remap = false)
    public static boolean openUI(ServerPlayer player, BlockPos pos) {
        throw new AssertionError();
    }

    @Inject(method = "openUI", at = @At("HEAD"), cancellable = true)
    private static void humanFactors$deferBlockUI(ServerPlayer player, BlockPos pos,
                                                  CallbackInfoReturnable<Boolean> callback) {
        if (MachineApproach.deferMenu(player, pos, () -> openUI(player, pos))) {
            callback.setReturnValue(true);
        }
    }
}
