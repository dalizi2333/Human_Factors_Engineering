package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.MachineApproach;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "com.gregtechceu.gtceu.api.machine.multiblock.part.TieredIOPartMachine", remap = false)
abstract class GtIoPartMixin implements MachineApproach.GtIoPart {}
