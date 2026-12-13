package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.MachineApproach;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

// MBDMachine already implements both methods. Keep the bundled LDLib types off our compile path.
@Pseudo
@Mixin(targets = "com.lowdragmc.mbd2.common.machine.MBDMachine", remap = false)
abstract class MbdMachineHolderMixin implements MachineApproach.MbdMenu {}
