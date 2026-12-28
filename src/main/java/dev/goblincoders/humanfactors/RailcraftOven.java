package dev.goblincoders.humanfactors;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;

import dev.goblincoders.humanfactors.WorkFaceRules.OperationFace;

enum RailcraftOven {
    COKE(3, 1), BLAST(4, 0);

    private final int height;
    private final int windowY;

    RailcraftOven(int height, int windowY) {
        this.height = height;
        this.windowY = windowY;
    }

    record Brick(boolean window, Object entity) {}

    MachineTargets.Target find(ServerLevel level, Block block, BlockPos clicked, Vec3 origin) {
        if (!(block.getStateDefinition().getProperty("window") instanceof BooleanProperty window)) return null;
        return find(clicked, origin, pos -> {
            if (!level.hasChunkAt(pos)) return null;
            var state = level.getBlockState(pos);
            if (!state.is(block)) return null;
            var entity = level.getBlockEntity(pos);
            return entity == null ? null : new Brick(state.getValue(window), entity);
        });
    }

    MachineTargets.Target find(BlockPos clicked, Vec3 origin, Function<BlockPos, Brick> lookup) {
        // Locate the bottom center even when the hit was on the roof.
        for (BlockPos base : BlockPos.betweenClosed(clicked.offset(-1, 1 - height, -1), clicked.offset(1, 0, 1))) {
            if (interior(base, clicked)) continue;
            var center = base.above(windowY);
            var north = lookup.apply(center.north());
            if (north == null || !north.window()) continue;
            var shell = shell(base, lookup);
            if (shell == null) continue;

            // All four destinations are at equal radius. Break diagonal ties on the Z axis.
            double dx = origin.x - (center.getX() + 0.5);
            double dz = origin.z - (center.getZ() + 0.5);
            Direction side = Math.abs(dx) > Math.abs(dz)
                    ? (dx > 0 ? Direction.EAST : Direction.WEST)
                    : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
            return new MachineTargets.Target(new OperationFace(side, null, 1 - windowY), shell, false, this == BLAST,
                    center.relative(side).immutable());
        }
        return null;
    }

    private boolean interior(BlockPos base, BlockPos pos) {
        int y = pos.getY() - base.getY();
        return y > 0 && y < height - 1 && pos.getX() == base.getX() && pos.getZ() == base.getZ();
    }

    // Retain the brick identities for the arrival check. A change in the lit flag is harmless.
    private List<Brick> shell(BlockPos base, Function<BlockPos, Brick> lookup) {
        var bricks = new ArrayList<Brick>(height * 8 + 2);
        var center = base.above(windowY);
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-1, 0, -1), base.offset(1, height - 1, 1))) {
            if (interior(base, pos)) continue;
            var brick = lookup.apply(pos);
            boolean window = pos.getY() == center.getY() && pos.distManhattan(center) == 1;
            if (brick == null || brick.window() != window) return null;
            bricks.add(brick);
        }
        return bricks;
    }
}
