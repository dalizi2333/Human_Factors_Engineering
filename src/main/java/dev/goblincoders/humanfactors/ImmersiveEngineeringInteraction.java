package dev.goblincoders.humanfactors;

import blusunrize.immersiveengineering.api.multiblocks.blocks.logic.IMultiblockBE;
import blusunrize.immersiveengineering.api.multiblocks.blocks.util.MultiblockOrientation;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IDirectionalBE;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IGeneralMultiblock;
import net.minecraftforge.fml.ModList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.registries.ForgeRegistries;

// Both IE and Immersive Convergence expose a master and orientation.
final class ImmersiveEngineeringInteraction {
    record Assembly(BlockEntity master, Direction front, boolean mirrored) {}

    // IE's horizontal facing points into the machine from the operator's side.
    // Keep the native orientation for structure transforms, including mirrored layouts.
    private static Direction operatorFront(Direction facing) {
        return facing.getAxis().isHorizontal() ? facing.getOpposite() : facing;
    }

    static Direction defaultFront(ResourceLocation id, BlockEntity part, Direction facing) {
        boolean ie = id != null && "immersiveengineering".equals(id.getNamespace());
        return ie || part instanceof IMultiblockBE<?>
                || part instanceof IGeneralMultiblock ? operatorFront(facing) : facing;
    }

    // A rear/side click can be several blocks behind the casing. Stop at this assembly's
    // front skin, never beyond an adjacent machine or an unrelated obstruction.
    static BlockPos frontSurface(ServerLevel level, BlockEntity part, Direction front) {
        if (!(part instanceof IMultiblockBE<?>) || !front.getAxis().isHorizontal()) return null;
        BlockPos pos = part.getBlockPos();
        Assembly assembly = resolve(level, pos);
        if (assembly == null || assembly.front() != front) return null;
        while (assembly.equals(resolve(level, pos.relative(front)))) pos = pos.relative(front);
        return pos;
    }

    private static Assembly resolve(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return null;
        BlockEntity part = level.getBlockEntity(pos);
        if (part == null) return null;
        if (ModList.get().isLoaded("immersiveengineering")) {
            Assembly nativeAssembly = Native.resolve(level, pos, part);
            if (nativeAssembly != null) return nativeAssembly;
        }
        return ModList.get().isLoaded("immersiveconvergence") ? ConvergenceInteraction.resolve(level, part) : null;
    }

    static boolean available() {
        return ModList.get().isLoaded("immersiveengineering") || ModList.get().isLoaded("immersiveconvergence");
    }

    private static final class Native {
        static Assembly resolve(ServerLevel level, BlockPos pos, BlockEntity part) {
            if (part instanceof IMultiblockBE<?> formed) {
                var helper = formed.getHelper();
                var type = helper.getMultiblock();
                var orientation = new MultiblockOrientation(part.getBlockState(), type.mirrorable());
                BlockPos delta = type.masterPosInMB().subtract(helper.getPositionInMB());
                BlockPos anchor = pos.offset(orientation.getAbsoluteOffset(delta));
                if (!level.hasChunkAt(anchor)) return null;
                BlockEntity master = level.getBlockEntity(anchor);
                if (!(master instanceof IMultiblockBE<?> root) || root.getHelper().getMultiblock() != type
                        || !root.getHelper().getPositionInMB().equals(type.masterPosInMB())) return null;
                return new Assembly(master, operatorFront(orientation.front()), orientation.mirrored());
            }
            if (part instanceof IGeneralMultiblock multi && multi.master() instanceof BlockEntity master
                    && master.getLevel() == level && !master.isRemoved()) {
                Direction front = master instanceof IDirectionalBE directional ? directional.getFacing() : Direction.UP;
                return new Assembly(master, front.getAxis().isHorizontal()
                        ? operatorFront(front) : Direction.NORTH, false);
            }
            return null;
        }
    }

    static boolean excludedMaster(ServerLevel level, BlockPos pos, BlockPos menuPos) {
        Assembly assembly = resolve(level, pos);
        if (assembly == null) return false;
        BlockPos master = assembly.master().getBlockPos();
        return !master.equals(pos) && !master.equals(menuPos) && MachineTargets.excluded(level, master);
    }

    static OperationStation match(ServerPlayer player, BlockPos menuPos, BlockHitResult hit) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = hit.getBlockPos();
        var id = ForgeRegistries.BLOCKS.getKey(level.getBlockState(pos).getBlock());
        var rule = WorkFaceRules.iePosition(id);
        if (rule == null) return null;
        Assembly assembly = resolve(level, pos);
        if (assembly == null || (!menuPos.equals(pos) && !assembly.equals(resolve(level, menuPos)))) return null;
        BlockEntity part = level.getBlockEntity(pos);
        return new OperationStation(rule, id, assembly.master(), rule.followFacing() ? assembly.front() : Direction.NORTH,
                assembly.mirrored(), player, hit, () -> WorkFaceRules.iePosition(id) == rule,
                () -> level.getBlockEntity(pos) == part && assembly.equals(resolve(level, pos)));
    }
}
