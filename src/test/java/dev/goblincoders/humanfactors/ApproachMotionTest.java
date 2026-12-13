package dev.goblincoders.humanfactors;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ApproachMotionTest {
    @Test
    void clientReceivesTheExactDestinationAndPose() {
        var motion = new ApproachMotion(new Vec3(-0.5, 65, 3.5), new Vec3(0, 64.5, 1.5),
                178, -15, -180, 31.8F, 0.5, true);
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            motion.encode(buffer);
            assertEquals(motion, ApproachMotion.decode(buffer));
            assertFalse(buffer.isReadable());
        } finally {
            buffer.release();
        }
    }

    @Test
    void crossingTheYawBoundaryTakesTheShortTurn() {
        var motion = new ApproachMotion(Vec3.ZERO, Vec3.ZERO, 179, 0, -179, 0, 0, false);
        assertEquals(1, motion.duration());
    }
}
