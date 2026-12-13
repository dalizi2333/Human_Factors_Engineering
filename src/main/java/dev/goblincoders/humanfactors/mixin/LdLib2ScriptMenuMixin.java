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

@Pseudo
@Mixin(targets = "com.lowdragmc.lowdraglib2.integration.kjs.ui.KJSBlockUIMenuType", remap = false)
abstract class LdLib2ScriptMenuMixin {
    @Shadow(remap = false)
    public static boolean openUI(ServerPlayer player, BlockPos pos, String id) {
        throw new AssertionError();
    }

    @Inject(method = "openUI", at = @At("HEAD"), cancellable = true)
    private static void humanFactors$deferScriptUI(ServerPlayer player, BlockPos pos, String id,
                                                  CallbackInfoReturnable<Boolean> callback) {
        if (MachineApproach.deferMenu(player, pos, () -> openUI(player, pos, id))) {
            callback.setReturnValue(true);
        }
    }
}
