package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.GtPatternRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.gregtechceu.gtceu.api.multiblock.pattern.MultiblockPatternBuilder", remap = false)
abstract class GtPatternBuilderMixin {
    @Inject(method = "build", at = @At("RETURN"))
    private void hfe$copyExclusions(CallbackInfoReturnable<Object> callback) {
        if (callback.getReturnValue() instanceof GtPatternRules output) {
            output.hfe$setExclusions(((GtPatternRules) this).hfe$getExclusions());
        }
    }
}
