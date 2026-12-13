package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.MachineApproach;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerPlayerGameMode.class)
abstract class BlockUseMixin {
    @Redirect(method = "useItemOn", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/block/state/BlockState;use(Lnet/minecraft/world/level/Level;"
                    + "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;"
                    + "Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult humanFactors$captureBlockMenu(BlockState state, Level level, Player player,
                                                              InteractionHand hand, BlockHitResult hit) {
        return MachineApproach.useBlock(state, level, player, hand, hit);
    }
}
