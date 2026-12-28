package dev.goblincoders.humanfactors;

import dev.goblincoders.humanfactors.WorkFaceRules.OperationFace;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

final class RailcraftTank {
    private RailcraftTank() {}

    enum Kind { VALVE, GAUGE, WALL }
    record Part(Kind kind, Object entity) {}

    static MachineTargets.Target find(ServerLevel level, BlockEntity clicked, Vec3 origin) {
        var structure = RailcraftStructure.read(level, clicked);
        if (structure == null) return null;
        Map<BlockPos, Part> shell = new HashMap<>();
        structure.members().forEach((pos, tile) -> {
            var path = BuiltInRegistries.BLOCK.getKey(tile.getBlockState().getBlock()).getPath();
            Kind kind = path.endsWith("_valve") ? Kind.VALVE : path.endsWith("_gauge") ? Kind.GAUGE : Kind.WALL;
            shell.put(pos, new Part(kind, tile));
        });
        return find(shell, origin);
    }

    static MachineTargets.Target find(Map<BlockPos, Part> shell, Vec3 origin) {
        var positions = shell.keySet();
        if (positions.isEmpty()) return null;
        var xs = positions.stream().mapToInt(BlockPos::getX).summaryStatistics();
        var ys = positions.stream().mapToInt(BlockPos::getY).summaryStatistics();
        var zs = positions.stream().mapToInt(BlockPos::getZ).summaryStatistics();
        var min = new BlockPos(xs.getMin(), ys.getMin(), zs.getMin());
        var max = new BlockPos(xs.getMax(), ys.getMax(), zs.getMax());
        if (max.getX() - min.getX() < 2 || max.getY() - min.getY() < 2 || max.getZ() - min.getZ() < 2) return null;
        var port = positions.stream().filter(p -> shell.get(p).kind() != Kind.WALL)
                .min(Comparator.comparing((BlockPos p) -> shell.get(p).kind())
                        .thenComparingDouble(p -> Vec3.atCenterOf(p).distanceToSqr(origin))
                        .thenComparing(BlockPos::compareTo));
        BlockPos pos;
        Direction face;
        if (port.isPresent()) {
            pos = port.get();
            // Valve axis describes placement, not necessarily the outside of the assembled tank.
            if (pos.getX() == min.getX()) face = Direction.WEST;
            else if (pos.getX() == max.getX()) face = Direction.EAST;
            else if (pos.getZ() == min.getZ()) face = Direction.NORTH;
            else if (pos.getZ() == max.getZ()) face = Direction.SOUTH;
            else if (pos.getY() == max.getY()) face = Direction.UP;
            else if (pos.getY() == min.getY()) face = Direction.DOWN;
            else return null;
        } else {
            var center = new BlockPos((min.getX() + max.getX()) >> 1, min.getY() + 1,
                    (min.getZ() + max.getZ()) >> 1);
            int x = max.getX() - center.getX();
            int z = max.getZ() - center.getZ();
            face = Direction.NORTH;
            pos = center.north(z);
            for (var side : Direction.Plane.HORIZONTAL) {
                var candidate = center.relative(side, side.getAxis() == Direction.Axis.X ? x : z);
                if (Vec3.atCenterOf(candidate).distanceToSqr(origin) < Vec3.atCenterOf(pos).distanceToSqr(origin)) {
                    face = side;
                    pos = candidate;
                }
            }
        }
        if (!shell.containsKey(pos)) return null;
        return new MachineTargets.Target(new OperationFace(face), shell, face == Direction.UP, false, pos);
    }
}
