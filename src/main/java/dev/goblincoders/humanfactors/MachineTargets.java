package dev.goblincoders.humanfactors;

import appeng.api.orientation.IOrientableBlock;
import appeng.api.orientation.RelativeSide;
import appeng.blockentity.networking.CableBusBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.parts.reporting.AbstractTerminalPart;
import appeng.parts.reporting.PatternAccessTerminalPart;
import dev.goblincoders.humanfactors.WorkFaceRules.OperationFace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoubleBlockCombiner;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.List;

final class MachineTargets {
    private static final double FRONT_OFFSET = 0.95;

    // Keep both identities for the arrival check. Replacing either half invalidates
    // the original menu provider, even if the replacement has the same block state.
    private record ChestPair(ChestBlockEntity first, ChestBlockEntity second) {
        Vec3 lidOffset(BlockPos clicked) {
            var other = clicked.equals(first.getBlockPos()) ? second : first;
            return Vec3.atLowerCornerOf(other.getBlockPos().subtract(clicked)).scale(0.5);
        }
    }

    private static final DoubleBlockCombiner.Combiner<ChestBlockEntity, Object> CHEST_HOST =
            new DoubleBlockCombiner.Combiner<>() {
                public Object acceptDouble(ChestBlockEntity first, ChestBlockEntity second) {
                    return new ChestPair(first, second);
                }

                public Object acceptSingle(ChestBlockEntity chest) { return chest; }
                public Object acceptNone() { return null; }
            };

    record Target(OperationFace operation, Object host, boolean centeredTop, boolean forceProne, BlockPos surface) {
        Target(Direction face, Object host, boolean centeredTop) { this(new OperationFace(face), host, centeredTop, false, null); }
        Direction face() { return operation.face(); }
        BlockPos operationPos(BlockPos clicked) { return surface == null ? clicked : surface; }

        Vec3 aimPoint(BlockPos clicked) {
            if (forceProne && face() == Direction.UP) return Vec3.atCenterOf(clicked);
            // A lowered desktop moves with the standing height. Front offsets only move the player.
            return Vec3.atCenterOf(operationPos(clicked)).add(lidOffset(host, operation, clicked))
                    .add(Vec3.atLowerCornerOf(face().getNormal()).scale(0.5))
                    .add(0, face() == Direction.UP ? operation.feetOffsetY() : 0, 0);
        }
    }

    private MachineTargets() {}

    static boolean excluded(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        BlockEntity entity = level.getBlockEntity(pos);
        return ApproachConfig.excludesBlock(BuiltInRegistries.BLOCK.getKey(state.getBlock()))
                || (entity != null && ApproachConfig.excludesBlockEntity(
                        BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(entity.getType())))
                || (ApproachConfig.excludesDoubleChests() && state.hasProperty(BlockStateProperties.CHEST_TYPE)
                        && state.getValue(BlockStateProperties.CHEST_TYPE) != ChestType.SINGLE);
    }

    static Target find(ServerLevel level, BlockState state, BlockHitResult hit, Vec3 origin, ServerPlayer player) {
        BlockEntity entity = level.getBlockEntity(hit.getBlockPos());
        if (ModList.get().isLoaded("ae2") && Ae2.isCable(entity)) {
            return Ae2.terminal(entity, hit);
        }
        var block = state.getBlock();
        var id = BuiltInRegistries.BLOCK.getKey(block);
        if (id != null && id.getNamespace().equals("railcraft") && !WorkFaceRules.hasRule(id)) {
            var path = id.getPath();
            Target target = switch (path) {
                case "coke_oven_bricks" -> RailcraftOven.COKE.find(level, block, hit.getBlockPos(), origin);
                case "blast_furnace_bricks" -> RailcraftOven.BLAST.find(level, block, hit.getBlockPos(), origin);
                case "water_tank_siding" -> RailcraftTank.find(level, entity, origin);
                default -> path.contains("_iron_tank_") || path.contains("_steel_tank_")
                        ? RailcraftTank.find(level, entity, origin) : null;
            };
            if (target != null) return target;
        }
        Object host = entity != null ? entity : block;
        if (block instanceof ChestBlock chest) {
            // Use vanilla's pairing and lid checks both at click time and on arrival.
            host = chest.combine(state, level, hit.getBlockPos(), false).apply(CHEST_HOST);
            if (host == null) return null;
        }
        var rule = WorkFaceRules.forBlock(id, entity instanceof MachineApproach.GtIoPart);
        if (rule.clickedFace()) {
            return new Target(hit.getDirection(), host, hit.getDirection() == Direction.UP);
        }

        boolean ae2 = ModList.get().isLoaded("ae2");
        Direction front = ae2 ? Ae2.front(state) : null;
        if (front == null) {
            front = state.getProperties().stream()
                    .filter(property -> property instanceof DirectionProperty
                            && switch (property.getName()) {
                                case "facing", "front", "subfacing" -> true;
                                default -> false;
                            })
                    .map(property -> state.getValue((DirectionProperty) property))
                    .findFirst().orElse(Direction.UP);
        }
        boolean ie = ModList.get().isLoaded("immersiveengineering");
        if (ie) front = ImmersiveEngineeringInteraction.defaultFront(id, entity, front);
        boolean grindstone = rule.grindstone(state);
        if (grindstone) front = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        List<OperationFace> faces = rule.resolve(state, front);
        if (grindstone) {
            hit = grindstoneHit(hit, front);
            faces = grindstoneFaces(state.getValue(BlockStateProperties.ATTACH_FACE), front, faces);
            var supported = new java.util.ArrayList<OperationFace>();
            var unsupported = new java.util.ArrayList<OperationFace>();
            for (var face : faces) {
                Vec3 feet = feetForOperation(hit.getBlockPos(), face, origin, host);
                switch (MachineApproach.grindstoneSpace(player, feet)) {
                    case CLEAR -> supported.add(face);
                    case NEEDS_FOOTING -> unsupported.add(face);
                }
            }
            faces = supported.isEmpty() ? unsupported : supported;
            if (faces.isEmpty()) return null;
        }
        OperationFace selected = new OperationFace(front);
        if (!faces.isEmpty()) {
            selected = selectFace(faces, hit, origin, host);
        } else if (ae2 && Ae2.isChestTop(state, hit)) {
            selected = new OperationFace(hit.getDirection());
        } else if (entity instanceof LidBlockEntity && !(block instanceof ShulkerBoxBlock)
                && front.getAxis().isHorizontal()) {
            selected = new OperationFace(Direction.UP, front);
        }
        BlockPos surface = ie && selected.face() == front && rule.usesFront()
                ? ImmersiveEngineeringInteraction.frontSurface(level, entity, front) : null;
        return new Target(selected, host, false, rule.proneTop(), surface);
    }

    static BlockHitResult grindstoneHit(BlockHitResult hit, Direction front) {
        // Vanilla wheel spans [4,12] along the axle. Posts and pivots occupy the outer strips.
        Vec3 delta = hit.getLocation().subtract(Vec3.atCenterOf(hit.getBlockPos()));
        boolean eastWest = front.getAxis() == Direction.Axis.Z;
        double offset = eastWest ? delta.x : delta.z;
        if (Math.abs(offset) <= 4.0 / 16) return hit;
        Direction positive = eastWest ? Direction.EAST : Direction.SOUTH;
        return hit.withDirection(offset > 0 ? positive : positive.getOpposite());
    }

    static List<OperationFace> grindstoneFaces(AttachFace mount, Direction front, List<OperationFace> faces) {
        Direction support = switch (mount) {
            case FLOOR -> Direction.DOWN;
            case WALL -> front.getOpposite();
            case CEILING -> Direction.UP;
        };
        // Restrict destinations only. Every hit may redirect to another working surface.
        return faces.stream()
                .filter(op -> op.face() != Direction.DOWN && op.face() != support)
                .map(op -> mount == AttachFace.WALL && op.face() == Direction.UP
                        ? new OperationFace(Direction.UP, front) : op)
                .toList();
    }

    static OperationFace selectFace(List<OperationFace> faces, BlockHitResult hit, Vec3 origin, Object host) {
        if (faces.size() == 1) return faces.get(0);
        OperationFace nearest = null;
        double shortest = Double.POSITIVE_INFINITY;
        for (OperationFace face : faces) {
            boolean direct = face.face() == hit.getDirection();
            boolean matched = nearest != null && nearest.face() == hit.getDirection();
            if (matched && !direct) continue;
            double distance = origin.distanceToSqr(feetForOperation(hit.getBlockPos(), face, origin, host));
            if ((direct && !matched) || distance < shortest) {
                shortest = distance;
                nearest = face;
            }
        }
        return nearest;
    }

    private static Vec3 lidOffset(Object host, OperationFace operation, BlockPos pos) {
        return operation.topFrom() != null && host instanceof ChestPair pair ? pair.lidOffset(pos) : Vec3.ZERO;
    }

    private static Vec3 feetForOperation(BlockPos pos, OperationFace operation, Vec3 origin, Object host) {
        if (operation.topFrom() != null) {
            return Vec3.atBottomCenterOf(pos.relative(operation.topFrom())).add(lidOffset(host, operation, pos));
        }
        return feetForFace(pos, operation.face(), origin).add(0, operation.feetOffsetY(), 0);
    }

    private static Vec3 feetForFace(BlockPos pos, Direction face, Vec3 origin) {
        Vec3 center = Vec3.atCenterOf(pos);
        if (face == Direction.DOWN) {
            return new Vec3(center.x, pos.getY() - 2, center.z);
        }
        if (face != Direction.UP) {
            return center.add(Vec3.atLowerCornerOf(face.getNormal()).scale(FRONT_OFFSET)).subtract(0, 1.5, 0);
        }
        BlockPos from = BlockPos.containing(origin);
        if (from.getX() == pos.getX() && from.getZ() == pos.getZ()) {
            return new Vec3(center.x, pos.getY(), center.z);
        }
        return edgePosition(center, pos.getY(), origin);
    }

    private static Vec3 edgePosition(Vec3 center, int y, Vec3 origin) {
        // Snap the top approach to the nearest of the eight neighboring columns.
        double angle = Math.atan2(origin.z - center.z, origin.x - center.x);
        double octant = Math.round(angle / (Math.PI / 4)) * (Math.PI / 4);
        return new Vec3(center.x + Math.round(Math.cos(octant)), y,
                center.z + Math.round(Math.sin(octant)));
    }

    static Vec3 feetForTarget(BlockPos pos, Target target, Vec3 origin) {
        pos = target.operationPos(pos);
        Vec3 center = Vec3.atBottomCenterOf(pos);
        if (target.forceProne() && target.face() == Direction.UP) return edgePosition(center, pos.getY(), origin);
        return target.centeredTop() ? center : feetForOperation(pos, target.operation(), origin, target.host());
    }

    static boolean excludedTerminal(ServerLevel level, BlockHitResult hit) {
        var entity = level.getBlockEntity(hit.getBlockPos());
        return Ae2.isCable(entity) && Ae2.terminal(entity, hit) == null;
    }

    private static final class Ae2 {
        static boolean isCable(BlockEntity entity) {
            return entity instanceof CableBusBlockEntity;
        }

        static Target terminal(BlockEntity entity, BlockHitResult hit) {
            var selected = ((CableBusBlockEntity) entity).selectPartWorld(hit.getLocation());
            if (selected.side != null && (selected.part instanceof AbstractTerminalPart
                    || selected.part instanceof PatternAccessTerminalPart)
                    && !ApproachConfig.excludesTerminal(BuiltInRegistries.ITEM.getKey(selected.part.getPartItem().asItem()))) {
                return new Target(selected.side, selected.part, false);
            }
            return null;
        }

        static Direction front(BlockState state) {
            if (state.getBlock() instanceof IOrientableBlock orientable
                    && !orientable.getOrientationStrategy().getProperties().isEmpty()) {
                return orientable.getOrientation(state).getSide(RelativeSide.FRONT);
            }
            return null;
        }

        static boolean isChestTop(BlockState state, BlockHitResult hit) {
            return state.is(AEBlocks.ME_CHEST.block()) && state.getBlock() instanceof IOrientableBlock chest
                    && hit.getDirection() == chest.getOrientation(state).getSide(RelativeSide.TOP);
        }
    }
}
