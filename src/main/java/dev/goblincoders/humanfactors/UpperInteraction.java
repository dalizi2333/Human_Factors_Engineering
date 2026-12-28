package dev.goblincoders.humanfactors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** An empty cell above a tagged machine can act as an extra main-hand use target. */
public final class UpperInteraction {
    private static final TagKey<Block> HOSTS = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(HumanFactorsEngineering.MOD_ID, "forward_use_above"));

    private UpperInteraction() {}

    public static BlockHitResult find(Level level, Vec3 eye, Vec3 rayEnd, HitResult original) {
        // Stop at the first real target, including entities and terrain behind a protruding model.
        Vec3 end = original != null && original.getType() != HitResult.Type.MISS
                && eye.distanceToSqr(original.getLocation()) < eye.distanceToSqr(rayEnd)
                ? original.getLocation() : rayEnd;
        // traverseBlocks expands both ends slightly. End short of the real surface so a
        // shared boundary cannot turn a nearer hit into a click on the far side.
        Vec3 stop = eye.lerp(end, 1 - 1.0e-6);
        return BlockGetter.traverseBlocks(eye, stop, level, (world, cell) -> {
            BlockPos host = cell.below();
            if (!world.hasChunkAt(host) || !world.getBlockState(host).is(HOSTS)
                    || !world.getBlockState(cell).isAir() || !world.getWorldBorder().isWithinBounds(host)
                    || world.isOutsideBuildHeight(cell)) return null;
            if (original instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK
                    && block.getBlockPos().equals(host)
                    && block.getLocation().y <= host.getY() + 1.5) return null;
            // Keep the packet location on the actual host. Vanilla validates its reach and runs
            // the original block use, including protection hooks, blacklists and menu capture.
            return new BlockHitResult(Vec3.atBottomCenterOf(cell), Direction.UP, host.immutable(), false);
        }, ignored -> null);
    }
}
