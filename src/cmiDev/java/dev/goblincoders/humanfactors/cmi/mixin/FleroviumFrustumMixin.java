package dev.goblincoders.humanfactors.cmi.mixin;

import org.joml.FrustumIntersection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.moepus.flerovium.functions.Chunk.FastSimpleFrustum", remap = false)
abstract class FleroviumFrustumMixin {
    // Flerovium tests a cube with a fixed half-extent of 9.125 around the supplied center.
    // Embeddium also calls this method for block entities taller or wider than that cube.
    @Unique private static final float humanFactors$cubeSize = 2 * 9.125F;
    @Unique private FrustumIntersection humanFactors$frustum;

    @Inject(method = "<init>(Lorg/joml/FrustumIntersection;)V", at = @At("RETURN"), require = 0)
    private void humanFactors$rememberFrustum(FrustumIntersection frustum, CallbackInfo callback) {
        humanFactors$frustum = frustum;
    }

    @Inject(method = "testAab(FFFFFF)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void humanFactors$testLargeBounds(float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
                                              CallbackInfoReturnable<Boolean> callback) {
        if (humanFactors$frustum != null && (maxX - minX > humanFactors$cubeSize
                || maxY - minY > humanFactors$cubeSize || maxZ - minZ > humanFactors$cubeSize)) {
            callback.setReturnValue(humanFactors$frustum.testAab(minX, minY, minZ, maxX, maxY, maxZ));
        }
    }
}
