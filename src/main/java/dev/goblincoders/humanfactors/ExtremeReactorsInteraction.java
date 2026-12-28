package dev.goblincoders.humanfactors;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;

final class ExtremeReactorsInteraction {
    private ExtremeReactorsInteraction() {}

    private record Structure(Object controller, BlockPos min, BlockPos max) {}

    private static Structure read(BlockEntity tile) {
        if (tile == null) return null;
        try {
            if (!(tile.getClass().getMethod("getMultiblockController").invoke(tile) instanceof Optional<?> owner)
                    || owner.isEmpty()) return null;
            Object controller = owner.get();
            if (!Boolean.TRUE.equals(controller.getClass().getMethod("isAssembled").invoke(controller))) return null;
            Object bounds = controller.getClass().getMethod("getBoundingBox").invoke(controller);
            if (bounds == null) return null;
            return new Structure(controller, ((BlockPos) bounds.getClass().getMethod("getMin").invoke(bounds)).immutable(),
                    ((BlockPos) bounds.getClass().getMethod("getMax").invoke(bounds)).immutable());
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return null;
        }
    }

    static OperationStation match(ServerPlayer player, ResourceLocation id, BlockPos menuPos, BlockHitResult hit) {
        var rule = WorkFaceRules.panelPosition(id);
        if (rule == null) return null;
        var level = player.serverLevel();
        var part = level.getBlockEntity(hit.getBlockPos());
        var structure = read(part);
        if (structure == null || !structure.equals(read(level.getBlockEntity(menuPos)))) return null;
        var station = new OperationStation(rule, id, part, Direction.NORTH, false, player, hit,
                () -> WorkFaceRules.panelPosition(id) == rule,
                () -> structure.equals(read(part)) && structure.equals(read(level.getBlockEntity(menuPos))));
        station.setBounds(structure.min, structure.max);
        return station;
    }
}
