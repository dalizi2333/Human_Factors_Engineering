package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.MachineApproach;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {
        "cn.dancingsnow.neoecoae.blocks.storage.ECOStorageSystemBlock",
        "cn.dancingsnow.neoecoae.blocks.crafting.ECOCraftingSystem",
        "cn.dancingsnow.neoecoae.blocks.computation.ECOComputationSystem"
}, remap = false)
abstract class EcoControllerReachMixin {
    @Shadow(remap = false)
    protected abstract InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit);

    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void humanFactors$approachDistantController(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit,
                                                         CallbackInfoReturnable<InteractionResult> callback) {
        // ECO tests its eight-block menu range before it asks LDLib to open the screen.
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.level() == level
                && player.distanceToSqr(Vec3.atCenterOf(pos)) > 64 && player.canInteractWithBlock(pos, 0)
                && MachineApproach.deferBlockMenuAt(serverPlayer, pos, () -> useWithoutItem(state, level, pos, player, hit))) {
            callback.setReturnValue(InteractionResult.CONSUME);
        }
    }
}
