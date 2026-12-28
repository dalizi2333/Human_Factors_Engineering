package dev.goblincoders.humanfactors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class ReactorSwing {
    private ReactorSwing() {}

    public static boolean applies(Level level, BlockPos pos) {
        var id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        if (!isPanel(id) || ApproachConfig.excludesBlock(id)) return false;
        var entity = level.getBlockEntity(pos);
        return entity != null && !ApproachConfig.excludesBlockEntity(
                BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(entity.getType()));
    }

    static boolean isPanel(ResourceLocation id) {
        if (!"bigreactors".equals(id.getNamespace())) return false;
        String path = id.getPath();
        return path.endsWith("controller") || path.contains("port")
                || path.contains("powertap") || path.endsWith("injector");
    }
}
