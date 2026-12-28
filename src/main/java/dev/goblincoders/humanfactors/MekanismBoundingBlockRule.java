package dev.goblincoders.humanfactors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

public final class MekanismBoundingBlockRule extends MekanismOperationPose {
    public boolean followFacing = true;
    public boolean moveFromMainBlock = true;
    public boolean moveFromBoundingBlock = true;
    private Consumer<Interaction> interact;
    private Consumer<Interaction> opened;
    private Consumer<Interaction> closed;

    public void onInteract(Consumer<Interaction> callback) { interact = callback; }
    public void onMenuOpened(Consumer<Interaction> callback) { opened = callback; }
    public void onMenuClosed(Consumer<Interaction> callback) { closed = callback; }

    Definition freeze(Consumer<String> reportError) {
        return new Definition(snapshot(), followFacing, moveFromMainBlock, moveFromBoundingBlock,
                interact, opened, closed, reportError);
    }

    record Definition(Snapshot pose, boolean followFacing, boolean moveFromMainBlock, boolean moveFromBoundingBlock,
                      Consumer<Interaction> interact, Consumer<Interaction> opened, Consumer<Interaction> closed,
                      Consumer<String> reportError) {
        void fire(String name, Consumer<Interaction> callback, Interaction click) {
            if (callback == null) return;
            try {
                callback.accept(click);
            } catch (RuntimeException error) {
                reportError.accept(click.hostId + " " + name + ": " + error);
                if (callback == interact) click.cancel();
            }
        }
    }

    enum Action { APPROACH, NATIVE_MENU, CANCEL }

    public static final class Interaction extends MekanismOperationPose {
        public final ServerPlayer player;
        public final String hostId;
        public final BlockPos mainBlockPos;
        public final BlockPos clickedBlockPos;
        public final boolean isMainBlock;
        public final boolean mirrored;
        public final String clickedFace;
        public final Vector faceNormal;
        public final Vector clickedOffset;
        public final Vector hitOffset;
        public final Vector playerOffset;
        public boolean prone;
        private BlockPos min, max;

        void setBounds(BlockPos min, BlockPos max) { this.min = min; this.max = max; }
        public BlockPos structureMin() { return min; }
        public BlockPos structureMax() { return max; }
        private RailcraftPart[] structureParts = new RailcraftPart[0];

        void setStructureParts(RailcraftPart[] parts) { structureParts = parts; }
        public RailcraftPart[] railcraftParts() { return structureParts.clone(); }
        public RailcraftPart[] forestryParts() { return structureParts.clone(); }

        private Action action = Action.APPROACH;

        Interaction(Snapshot defaults, ServerPlayer player, String hostId, BlockPos host, BlockHitResult hit,
                    Direction front, boolean mirrored) {
            super(defaults);
            this.player = player;
            this.mirrored = mirrored;
            this.hostId = hostId;
            mainBlockPos = host;
            clickedBlockPos = hit.getBlockPos().immutable();
            isMainBlock = clickedBlockPos.equals(host);
            clickedFace = hit.getDirection().getName();
            Vec3 origin = Vec3.atBottomCenterOf(host);
            faceNormal = local(Vec3.atLowerCornerOf(hit.getDirection().getNormal()), front);
            clickedOffset = local(Vec3.atBottomCenterOf(clickedBlockPos).subtract(origin), front);
            hitOffset = local(hit.getLocation().subtract(origin), front);
            playerOffset = local(player.position().subtract(origin), front);
        }

        private static Vector local(Vec3 delta, Direction front) {
            return new Vector(new Vec3(delta.dot(Vec3.atLowerCornerOf(front.getClockWise().getNormal())), delta.y,
                    delta.dot(Vec3.atLowerCornerOf(front.getNormal()))));
        }

        public void cancel() { action = Action.CANCEL; }
        public void useNativeMenu() { action = Action.NATIVE_MENU; }
        Action action() { return action; }
    }
}
