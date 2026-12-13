package dev.goblincoders.humanfactors.mixin;

import dev.goblincoders.humanfactors.client.MachineApproachClient;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class ClientLookMixin {
    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void humanFactors$holdPosition(MoverType type, Vec3 movement, CallbackInfo callback) {
        if (MachineApproachClient.isPinned((Entity) (Object) this)) {
            callback.cancel();
        }
    }

    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void humanFactors$holdView(double yaw, double pitch, CallbackInfo callback) {
        if (MachineApproachClient.controls((Entity) (Object) this)) {
            callback.cancel();
        }
    }
}
