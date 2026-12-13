package dev.goblincoders.humanfactors;

import net.minecraft.world.phys.Vec3;

/** Script coordinates in the right/up/forward frame of a machine. */
public class MekanismOperationPose {
    public final Vector standAt;
    public final Vector lookAt;
    public final Vector lookDirection;

    MekanismOperationPose() {
        this(new Snapshot(Vec3.ZERO, Vec3.ZERO, Vec3.ZERO));
    }

    MekanismOperationPose(Snapshot defaults) {
        standAt = new Vector(defaults.feet);
        lookAt = new Vector(defaults.point);
        lookDirection = new Vector(defaults.direction);
    }

    record Snapshot(Vec3 feet, Vec3 point, Vec3 direction) {}

    Snapshot snapshot() {
        return new Snapshot(standAt.value("standAt"), lookAt.value("lookAt"), lookDirection.value("lookDirection"));
    }

    public static final class Vector {
        public double right;
        public double up;
        public double forward;

        Vector(Vec3 value) {
            right = value.x;
            up = value.y;
            forward = value.z;
        }

        private Vec3 value(String name) {
            if (!Double.isFinite(right) || !Double.isFinite(up) || !Double.isFinite(forward)) {
                throw new IllegalArgumentException(name + " requires finite right/up/forward components");
            }
            return new Vec3(right, up, forward);
        }
    }
}
