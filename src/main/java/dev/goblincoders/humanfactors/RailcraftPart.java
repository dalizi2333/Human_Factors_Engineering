package dev.goblincoders.humanfactors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Immutable, north-relative view of one formed Railcraft or Forestry member for KubeJS. */
public final class RailcraftPart {
    public final String id;
    public final int right, up, forward;
    private final BlockState state;

    RailcraftPart(BlockPos master, BlockEntity part) {
        state = part.getBlockState();
        id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        var delta = part.getBlockPos().subtract(master);
        right = delta.getX();
        up = delta.getY();
        forward = -delta.getZ();
    }

    public String property(String name) {
        var property = state.getBlock().getStateDefinition().getProperty(name);
        return property == null ? null : value(property);
    }

    private <T extends Comparable<T>> String value(Property<T> property) {
        return property.getName(state.getValue(property));
    }
}
