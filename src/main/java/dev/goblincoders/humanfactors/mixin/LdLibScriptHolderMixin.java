package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.MachineApproach;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "com.lowdragmc.lowdraglib.kjs.ui.BlockUIJSFactory$BlockAccess", remap = false)
abstract class LdLibScriptHolderMixin implements MachineApproach.BlockUiPosition {}
