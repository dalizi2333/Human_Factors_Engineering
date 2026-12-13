package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.TemporaryFooting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
abstract class FootingBlockChangeMixin {
    @Inject(method = "onBlockStateChange", at = @At("HEAD"))
    private void humanFactors$forgetReplacedFooting(BlockPos pos, BlockState previous, BlockState current,
                                                  CallbackInfo callback) {
        TemporaryFooting.blockChanged((ServerLevel) (Object) this, pos, current);
    }
}
