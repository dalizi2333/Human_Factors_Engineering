package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.ReactorSwing;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
abstract class ReactorSwingMixin {
    // Let Minecraft swing once on the original click, before the server starts moving the player.
    @Inject(method = "useItemOn", at = @At("RETURN"), cancellable = true)
    private void humanFactors$reactorSwing(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                                            CallbackInfoReturnable<InteractionResult> result) {
        if (result.getReturnValue() == InteractionResult.CONSUME && hand == InteractionHand.MAIN_HAND
                && player.getMainHandItem().isEmpty() && !player.isSpectator()
                && ReactorSwing.applies(player.level(), hit.getBlockPos())) {
            result.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
