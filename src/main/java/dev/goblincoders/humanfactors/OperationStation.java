package dev.goblincoders.humanfactors;

import dev.goblincoders.humanfactors.MekanismBoundingBlockRule.Action;
import dev.goblincoders.humanfactors.MekanismBoundingBlockRule.Definition;
import dev.goblincoders.humanfactors.MekanismBoundingBlockRule.Interaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.BooleanSupplier;

final class OperationStation {
    private final Definition rule;
    private final ResourceLocation hostId;
    private final BlockEntity host;
    private final Direction front;
    private final Interaction click;
    private MekanismOperationPose.Snapshot pose;

    private final BooleanSupplier current;
    private final BooleanSupplier valid;

    OperationStation(Definition rule, ResourceLocation id, BlockEntity host, Direction front, boolean mirrored,
                     ServerPlayer player, BlockHitResult hit, BooleanSupplier current, BooleanSupplier valid) {
        this.rule = rule;
        this.hostId = id;
        this.host = host;
        this.front = front;
        this.current = current;
        this.valid = valid;
        click = new Interaction(rule.pose(), player, id.toString(), host.getBlockPos(), hit, front, mirrored);
    }

    void setBounds(BlockPos min, BlockPos max) { click.setBounds(min, max); }

    void setStructureParts(java.util.Collection<BlockEntity> parts) {
        click.setStructureParts(parts.stream().sorted(java.util.Comparator.comparing(BlockEntity::getBlockPos))
                .map(tile -> new RailcraftPart(anchor(), tile)).toArray(RailcraftPart[]::new));
    }

    boolean forceProne() { return click.prone; }

    Action resolve() {
        if (!(click.isMainBlock ? rule.moveFromMainBlock() : rule.moveFromBoundingBlock())) return Action.NATIVE_MENU;
        rule.fire("onInteract", rule.interact(), click);
        if (click.action() == Action.APPROACH) {
            try {
                pose = click.snapshot();
            } catch (IllegalArgumentException error) {
                rule.reportError().accept(hostId + " onInteract: " + error.getMessage());
                return Action.CANCEL;
            }
        }
        return click.action();
    }

    boolean stillValid(ServerLevel level) {
        return current.getAsBoolean() && level.hasChunkAt(click.mainBlockPos)
                && level.getBlockEntity(click.mainBlockPos) == host && valid.getAsBoolean();
    }

    private Vec3 rotate(Vec3 local) {
        return Vec3.atLowerCornerOf(front.getClockWise().getNormal()).scale(local.x)
                .add(0, local.y, 0).add(Vec3.atLowerCornerOf(front.getNormal()).scale(local.z));
    }

    BlockPos anchor() { return click.mainBlockPos; }
    Vec3 feet() { return Vec3.atBottomCenterOf(anchor()).add(rotate(pose.feet())); }

    Vec3 aimFrom(Vec3 eyes) {
        Vec3 d = pose.direction();
        double scale = Math.max(Math.abs(d.x), Math.max(Math.abs(d.y), Math.abs(d.z)));
        if (scale > 0) return rotate(new Vec3(d.x / scale, d.y / scale, d.z / scale));
        return Vec3.atBottomCenterOf(anchor()).add(rotate(pose.point())).subtract(eyes);
    }

    void opened() { rule.fire("onMenuOpened", rule.opened(), click); }

    void closed() {
        if (current.getAsBoolean()) rule.fire("onMenuClosed", rule.closed(), click);
    }
}
