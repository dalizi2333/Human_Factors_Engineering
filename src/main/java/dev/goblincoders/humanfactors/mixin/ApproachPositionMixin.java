package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.MachineApproach;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class ApproachPositionMixin {
    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void humanFactors$holdPosition(MoverType type, Vec3 movement, CallbackInfo callback) {
        if ((Entity) (Object) this instanceof ServerPlayer player && MachineApproach.isPinned(player)) {
            callback.cancel();
        }
    }
}
