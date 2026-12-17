package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.GtPatternRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;
import java.util.regex.Pattern;

@Pseudo
@Mixin(targets = {
        "com.gregtechceu.gtceu.api.multiblock.pattern.MultiblockPatternBuilder",
        "com.gregtechceu.gtceu.api.multiblock.pattern.BlockPattern"
}, remap = false)
abstract class GtPatternMixin implements GtPatternRules {
    @Unique private List<Pattern> hfe$exclusions = List.of();

    @Override public List<Pattern> hfe$getExclusions() { return hfe$exclusions; }
    @Override public void hfe$setExclusions(List<Pattern> exclusions) { hfe$exclusions = List.copyOf(exclusions); }
}
