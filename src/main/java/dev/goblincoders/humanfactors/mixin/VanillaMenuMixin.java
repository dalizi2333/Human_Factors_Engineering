package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.MachineApproach;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.OptionalInt;

@Mixin(ServerPlayer.class)
abstract class VanillaMenuMixin {
    @Inject(method = "openMenu", at = @At("HEAD"), cancellable = true)
    private void humanFactors$deferBlockMenu(MenuProvider provider, CallbackInfoReturnable<OptionalInt> callback) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (provider != null && MachineApproach.deferMenuFromProvider(player, provider, () -> player.openMenu(provider))) {
            callback.setReturnValue(OptionalInt.empty());
        }
    }
}
