package dev.goblincoders.humanfactors;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public record ApproachMotion(Vec3 start, Vec3 end, float initialYaw, float initialPitch,
                             float finalYaw, float finalPitch, double proneRise, boolean proneOnArrival) {
    // Vanilla walking on a normal surface is approximately 4.317 blocks per second.
    static final double BLOCKS_PER_TICK = 4.317 / 20;
    private static final float DEGREES_PER_TICK = 18;

    public int duration() {
        double turns = Math.max(Math.abs(Mth.wrapDegrees(finalYaw - initialYaw)), Math.abs(finalPitch - initialPitch));
        return Math.max((int) Math.ceil(start.distanceTo(end) / BLOCKS_PER_TICK),
                (int) Math.ceil(turns / DEGREES_PER_TICK));
    }

    public void apply(Player player, int tick) {
        double distance = start.distanceTo(end);
        Vec3 position = distance == 0 ? end : start.lerp(end, Math.min(1, tick * BLOCKS_PER_TICK / distance));
        float progress = duration() == 0 ? 1 : Math.min(1F, (float) tick / duration());

        // When the floor occupies the lower part of the standing box, put the prone body on that surface.
        boolean prone = proneOnArrival && tick >= duration();
        Pose pose = prone ? Pose.SWIMMING : Pose.STANDING;
        player.setForcedPose(pose);
        player.setPose(pose);
        // Intentionally bypass movement collision while keeping the entity's normal physics and damage rules.
        player.setPos(prone ? position.add(0, proneRise, 0) : position);
        player.setDeltaMovement(Vec3.ZERO);
        player.setSprinting(false);
        player.setYRot(initialYaw + Mth.wrapDegrees(finalYaw - initialYaw) * progress);
        player.setXRot(Mth.lerp(progress, initialPitch, finalPitch));
        player.setYHeadRot(player.getYRot());
    }

    void encode(FriendlyByteBuf buffer) {
        writePosition(buffer, start);
        writePosition(buffer, end);
        buffer.writeFloat(initialYaw);
        buffer.writeFloat(initialPitch);
        buffer.writeFloat(finalYaw);
        buffer.writeFloat(finalPitch);
        buffer.writeDouble(proneRise);
        buffer.writeBoolean(proneOnArrival);
    }

    static ApproachMotion decode(FriendlyByteBuf buffer) {
        return new ApproachMotion(readPosition(buffer), readPosition(buffer), buffer.readFloat(), buffer.readFloat(),
                buffer.readFloat(), buffer.readFloat(), buffer.readDouble(), buffer.readBoolean());
    }

    private static Vec3 readPosition(FriendlyByteBuf buffer) {
        return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }

    private static void writePosition(FriendlyByteBuf buffer, Vec3 position) {
        buffer.writeDouble(position.x);
        buffer.writeDouble(position.y);
        buffer.writeDouble(position.z);
    }
}
