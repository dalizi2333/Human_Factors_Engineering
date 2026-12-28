package dev.goblincoders.humanfactors;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;

record RailcraftStructure(BlockEntity master, Map<BlockPos, BlockEntity> members) {
    static RailcraftStructure read(ServerLevel level, BlockEntity clicked) {
        if (clicked == null) return null;
        // Railcraft is optional. Only use the membership of this formed structure.
        try {
            if (!(clicked.getClass().getMethod("getMasterBlockEntity").invoke(clicked) instanceof Optional<?> owner)
                    || !(owner.orElse(null) instanceof BlockEntity master)
                    || !(master.getClass().getMethod("getMembers").invoke(master) instanceof Optional<?> members)
                    || !(members.orElse(null) instanceof Collection<?> parts)) return null;
            Map<BlockPos, BlockEntity> tiles = new HashMap<>();
            tiles.put(master.getBlockPos(), master);
            for (var part : parts) {
                if (!(part instanceof BlockEntity tile)) return null;
                tiles.put(tile.getBlockPos(), tile);
            }
            if (tiles.get(clicked.getBlockPos()) != clicked) return null;
            for (var entry : tiles.entrySet()) {
                if (!level.hasChunkAt(entry.getKey()) || level.getBlockEntity(entry.getKey()) != entry.getValue())
                    return null;
            }
            return new RailcraftStructure(master, tiles);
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
        if (structure == null || !structure.members.containsKey(menuPos)
                || MachineTargets.excluded(level, structure.master.getBlockPos())) return null;
        var station = new OperationStation(rule, id, structure.master, Direction.NORTH, false, player, hit,
                () -> WorkFaceRules.panelPosition(id) == rule, () -> structure.equals(read(level, clicked)));
        station.setStructureParts(structure.members.values());
        return station;
    }
}
