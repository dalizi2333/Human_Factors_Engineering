package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.MachineApproach;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.OptionalInt;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;

@Mixin(ServerPlayer.class)
abstract class VanillaMenuMixin {
    @Inject(method = "openMenu(Lnet/minecraft/world/MenuProvider;Ljava/util/function/Consumer;)Ljava/util/OptionalInt;", at = @At("HEAD"), cancellable = true)
    private void humanFactors$deferBlockMenu(MenuProvider provider, Consumer<RegistryFriendlyByteBuf> writer,
                                             CallbackInfoReturnable<OptionalInt> callback) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (provider != null && MachineApproach.deferMenuFromProvider(player, provider, () -> player.openMenu(provider, writer))) {
            callback.setReturnValue(OptionalInt.empty());
        }
    }
}
