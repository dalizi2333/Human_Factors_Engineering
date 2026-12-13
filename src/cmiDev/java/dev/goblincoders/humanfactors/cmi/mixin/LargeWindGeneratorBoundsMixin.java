package dev.goblincoders.humanfactors.cmi.mixin;

import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.jerry.meklg.common.tile.TileEntityLargeWindGenerator", remap = false)
abstract class LargeWindGeneratorBoundsMixin {
    @Inject(method = "getRenderBoundingBox", at = @At("RETURN"), cancellable = true, require = 0)
    private void humanFactors$includeRotorAndNacelle(CallbackInfoReturnable<AABB> callback) {
        // MekMM 1.2.1 centers its 32 x 50 x 10 box on the block corner. The rotor sweeps
        // 16.89 blocks from the center and reaches Y + 50.70. The tail extends 5.08 blocks.
        AABB box = callback.getReturnValue();
        callback.setReturnValue(new AABB(box.minX - 0.5, box.minY, box.minZ - 0.5,
                box.maxX + 1.5, box.maxY + 1, box.maxZ + 1.5));
    }
}
