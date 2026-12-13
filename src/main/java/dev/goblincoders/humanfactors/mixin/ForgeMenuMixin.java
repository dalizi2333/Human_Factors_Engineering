package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.MachineApproach;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraftforge.network.NetworkHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

@Mixin(value = NetworkHooks.class, remap = false)
abstract class ForgeMenuMixin {
    @Unique
    private static final ThreadLocal<BlockPos> humanFactors$menuPosition = new ThreadLocal<>();

    @Redirect(method = "openScreen(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/MenuProvider;"
            + "Lnet/minecraft/core/BlockPos;)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/network/NetworkHooks;openScreen(Lnet/minecraft/server/level/ServerPlayer;"
                    + "Lnet/minecraft/world/MenuProvider;Ljava/util/function/Consumer;)V"))
    private static void humanFactors$forwardMenuPosition(ServerPlayer player, MenuProvider provider,
                                                        Consumer<FriendlyByteBuf> extraData,
                                                        ServerPlayer originalPlayer, MenuProvider originalProvider,
                                                        BlockPos position) {
        humanFactors$menuPosition.set(position);
        try {
            NetworkHooks.openScreen(player, provider, extraData);
        } finally {
            humanFactors$menuPosition.remove();
        }
    }

    @Inject(method = "openScreen(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/MenuProvider;"
            + "Ljava/util/function/Consumer;)V", at = @At("HEAD"), cancellable = true)
    private static void humanFactors$deferBlockMenu(ServerPlayer player, MenuProvider provider,
                                                    Consumer<FriendlyByteBuf> extraData, CallbackInfo callback) {
        BlockPos position = humanFactors$menuPosition.get();
        humanFactors$menuPosition.remove();
        if (provider == null) {
            return;
        }
        Runnable openMenu = () -> NetworkHooks.openScreen(player, provider, extraData);
        boolean handled = position == null ? MachineApproach.deferMenuFromProvider(player, provider, openMenu)
                : MachineApproach.deferMenu(player, position, openMenu);
        if (handled) {
            callback.cancel();
        }
    }
}
