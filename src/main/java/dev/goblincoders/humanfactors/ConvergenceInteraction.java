package dev.goblincoders.humanfactors;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/** Immersive Technology uses a separate copy of IE's multiblock API in Immersive Convergence. */
final class ConvergenceInteraction {
    private static final String API = "com.immersiveconvergence.api.multiblock.blocks.";
    private static final Access ACCESS = bind();

    private record Access(Class<?> part, Method helper, Method type, Method position,
                          Method masterPosition, Method mirrorable, Constructor<?> orientation, Method offset,
                          Method front, Method mirrored) {}

    private static Access bind() {
        try {
            var part = Class.forName(API + "logic.IMultiblockBE");
            var helper = part.getMethod("getHelper");
            var type = helper.getReturnType().getMethod("getMultiblock");
            var orientation = Class.forName(API + "util.MultiblockOrientation");
            return new Access(part, helper, type, helper.getReturnType().getMethod("getPositionInMB"),
                    type.getReturnType().getMethod("masterPosInMB"), type.getReturnType().getMethod("mirrorable"),
                    orientation.getConstructor(BlockState.class, boolean.class),
                    orientation.getMethod("getAbsoluteOffset", BlockPos.class),
                    orientation.getMethod("front"), orientation.getMethod("mirrored"));
        } catch (ReflectiveOperationException | LinkageError e) {
            LogUtils.getLogger().warn("Immersive Convergence multiblock API unavailable", e);
            return null;
        }
    }

    static ImmersiveEngineeringInteraction.Assembly resolve(ServerLevel level, BlockEntity part) {
        var api = ACCESS;
        if (api == null || !api.part.isInstance(part)) return null;
        try {
            var helper = api.helper.invoke(part);
            var type = api.type.invoke(helper);
            var local = (BlockPos) api.position.invoke(helper);
            var orientation = api.orientation.newInstance(part.getBlockState(), api.mirrorable.invoke(type));
            var masterPos = (BlockPos) api.masterPosition.invoke(type);
            var delta = (BlockPos) api.offset.invoke(orientation, masterPos.subtract(local));
            var anchor = part.getBlockPos().offset(delta);
            if (!level.hasChunkAt(anchor)) return null;
            var master = level.getBlockEntity(anchor);
            if (!api.part.isInstance(master)) return null;
            var root = api.helper.invoke(master);
            if (api.type.invoke(root) != type || !masterPos.equals(api.position.invoke(root))) return null;
            return new ImmersiveEngineeringInteraction.Assembly(master,
                    ((Direction) api.front.invoke(orientation)).getOpposite(), (boolean) api.mirrored.invoke(orientation));
        } catch (ReflectiveOperationException e) {
            LogUtils.getLogger().warn("Cannot resolve multiblock at {}", part.getBlockPos(), e);
            return null;
        }
    }
}
