package dev.goblincoders.humanfactors;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;

record ForestryStructure(Object controller, Map<BlockPos, BlockEntity> members) {
    // Forestry controllers are logical objects, not the farm_control or sieve block.
    private static ForestryStructure read(ServerLevel level, BlockEntity clicked) {
        if (clicked == null) return null;
        try {
            Object logic = clicked.getClass().getMethod("getMultiblockLogic").invoke(clicked);
            if (logic == null) return null;
            Object controller = logic.getClass().getMethod("getController").invoke(logic);
            if (controller == null || !Boolean.TRUE.equals(controller.getClass().getMethod("isAssembled").invoke(controller))
                    || !(controller.getClass().getMethod("getComponents").invoke(controller) instanceof Collection<?> parts))
                return null;
            Map<BlockPos, BlockEntity> members = new HashMap<>();
            for (Object part : parts) {
                if (!(part instanceof BlockEntity tile)) return null;
                BlockPos pos = tile.getBlockPos();
                if (!level.hasChunkAt(pos) || level.getBlockEntity(pos) != tile) return null;
                members.put(pos, tile);
            }
            return members.get(clicked.getBlockPos()) == clicked ? new ForestryStructure(controller, members) : null;
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return null;
        }
    }

    static OperationStation match(ServerPlayer player, ResourceLocation id, BlockPos menuPos, BlockHitResult hit) {
        var rule = WorkFaceRules.panelPosition(id);
        if (rule == null) return null;
        var level = player.serverLevel();
        var clicked = level.getBlockEntity(hit.getBlockPos());
        var structure = read(level, clicked);
        if (structure == null || !structure.members.containsKey(menuPos)) return null;
        var station = new OperationStation(rule, id, clicked, Direction.NORTH, false, player, hit,
                () -> WorkFaceRules.panelPosition(id) == rule, () -> structure.equals(read(level, clicked)));
        station.setStructureParts(structure.members.values());
        return station;
    }
}
