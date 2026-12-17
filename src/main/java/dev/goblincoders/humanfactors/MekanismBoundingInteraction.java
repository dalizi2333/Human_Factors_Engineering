package dev.goblincoders.humanfactors;

import dev.goblincoders.humanfactors.MekanismBoundingBlockRule.Definition;
import mekanism.common.block.BlockBounding;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.attribute.AttributeHasBounding;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.registries.BuiltInRegistries;

final class MekanismBoundingInteraction {
    static OperationStation match(ServerPlayer player, BlockPos hostPos, BlockHitResult hit) {
        ServerLevel level = player.serverLevel();
        if (!level.hasChunkAt(hostPos)) return null;
        BlockState state = level.getBlockState(hostPos);
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        Definition rule = WorkFaceRules.mekanismPosition(id);
        if (rule == null || Attribute.get(state, AttributeHasBounding.class) == null
                || !belongsTo(level, hit.getBlockPos(), hostPos)) return null;
        BlockEntity host = level.getBlockEntity(hostPos);
        if (host == null) return null;
        Direction front = frame(state, rule.followFacing());
        return new OperationStation(rule, id, host, front, false, player, hit,
                () -> WorkFaceRules.mekanismPosition(id) == rule,
                () -> frame(level.getBlockState(hostPos), rule.followFacing()) == front
                        && belongsTo(level, hit.getBlockPos(), hostPos));
    }

    private static boolean belongsTo(ServerLevel level, BlockPos clicked, BlockPos hostPos) {
        return clicked.equals(hostPos) || hostPos.equals(BlockBounding.getMainBlockPos(level, clicked));
    }

    private static Direction frame(BlockState state, boolean followFacing) {
        if (followFacing && state.getBlock().getStateDefinition().getProperty("facing") instanceof DirectionProperty prop) {
            Direction facing = state.getValue(prop);
            if (facing.getAxis().isHorizontal()) return facing;
        }
        return Direction.NORTH;
    }
}
