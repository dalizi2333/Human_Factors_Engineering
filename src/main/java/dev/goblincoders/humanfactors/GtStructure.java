package dev.goblincoders.humanfactors;

import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;
import java.util.Set;

// GT 8 is still a rolling snapshot. Resolve its public methods once, only after the mod check.
// An incompatible snapshot disables the extra route, never ordinary block interaction.
final class GtStructure {
    private static final Api API = load();

    private static Api load() {
        try {
            return new Api();
        } catch (ReflectiveOperationException | LinkageError error) {
            LogUtils.getLogger().warn("GT 8 structure redirects unavailable", error);
            return null;
        }
    }

    record Route(ServerPlayer player, BlockHitResult original, BlockState part, BlockEntity tile,
                 BlockEntity controller, Object patternState, Object ui, BlockHitResult hit) {
        BlockPos pos() { return controller.getBlockPos(); }

        boolean valid() {
            var level = player.serverLevel();
            var clicked = original.getBlockPos();
            if (!level.hasChunkAt(clicked) || level.getBlockState(clicked) != part
                    || level.getBlockEntity(clicked) != tile || !player.getMainHandItem().isEmpty()) return false;
            Route current = find(player, original);
            return current != null && current.controller == controller && current.patternState == patternState
                    && current.ui == ui && current.hit.getDirection() == hit.getDirection();
        }

        void open() {
            try {
                API.menuMethod(ui, true).invoke(ui, player, InteractionHand.MAIN_HAND, hit);
            } catch (ReflectiveOperationException error) {
                LogUtils.getLogger().warn("Could not open GT controller at {}", pos(), error);
            }
        }
    }

    static Route find(ServerPlayer player, BlockHitResult hit) {
        if (API == null) return null;
        try {
            return API.resolve(player, hit);
        } catch (ReflectiveOperationException error) {
            LogUtils.getLogger().warn("Could not resolve GT structure at {}", hit.getBlockPos(), error);
            return null;
        }
    }

    private static final class Api {
        private static final String ROOT = "com.gregtechceu.gtceu.";
        private static Class<?> type(String name) throws ClassNotFoundException {
            return Class.forName(ROOT + name, false, GtStructure.class.getClassLoader());
        }

        private final Class<?> data = type("api.multiblock.MultiblockWorldSavedData");
        private final Class<?> pattern = type("api.multiblock.pattern.PatternState");
        private final Class<?> machine = type("api.machine.MetaMachine");
        private final Class<?> controller = type("api.machine.multiblock.MultiblockControllerMachine");
        private final Class<?> mui = type("api.machine.feature.IMuiMachine");
        private final Class<?> panel = type("api.mui.factory.PanelFactory");
        private final Method world = data.getMethod("getOrCreate", ServerLevel.class);
        private final Method patterns = data.getMethod("getPatternsInChunk", ChunkPos.class);
        private final Method formed = pattern.getMethod("isFormed");
        private final Method cache = pattern.getMethod("getCache");
        private final Method host = pattern.getMethod("getController");
        private final Method complete = controller.getMethod("isFormed");
        private final Method names = controller.getMethod("getStructureNames");
        private final Method state = controller.getMethod("getPatternState", String.class);
        private final Method shape = controller.getMethod("getSubstructurePattern", String.class);
        private final Method front = machine.getMethod("getFrontFacing");
        private final Method definition = machine.getMethod("getDefinition");
        private final Method factory = definition.getReturnType().getMethod("getUI");
        private final Method allowed = type("common.machine.owner.MachineOwner")
                .getMethod("canOpenOwnerMachine", Player.class, machine);
        private final Method panelCheck = menu(panel, "shouldOpenUI");
        private final Method panelOpen = menu(panel, "tryToOpenUI");
        private final Method machineCheck = menu(mui, "shouldOpenUI");
        private final Method machineOpen = menu(mui, "tryToOpenUI");

        Api() throws ReflectiveOperationException {}

        private static Method menu(Class<?> type, String method) throws NoSuchMethodException {
            return type.getMethod(method, Player.class, InteractionHand.class, BlockHitResult.class);
        }

        Method menuMethod(Object ui, boolean open) {
            if (panel.isInstance(ui)) return open ? panelOpen : panelCheck;
            return open ? machineOpen : machineCheck;
        }

        private Object ui(BlockEntity tile) throws ReflectiveOperationException {
            if (!machine.isInstance(tile)) return null;
            Object configured = factory.invoke(definition.invoke(tile));
            return configured != null ? configured : mui.isInstance(tile) ? tile : null;
        }

        Route resolve(ServerPlayer player, BlockHitResult hit) throws ReflectiveOperationException {
            ServerLevel level = player.serverLevel();
            BlockPos clicked = hit.getBlockPos();
            Object[] candidates = (Object[]) patterns.invoke(world.invoke(null, level), new ChunkPos(clicked));
            if (candidates.length == 0) return null;
            BlockState part = level.getBlockState(clicked);
            BlockEntity tile = level.getBlockEntity(clicked);
            // A denied or conditional native UI must not become another way into the controller.
            if (part.isAir() || part.getMenuProvider(level, clicked) != null || ui(tile) != null
                    || MachineTargets.excluded(level, clicked)) return null;
            var id = BuiltInRegistries.BLOCK.getKey(part.getBlock());
            BlockEntity target = null;
            Object matched = null;
            for (Object candidate : candidates) {
                if (!(boolean) formed.invoke(candidate)
                        || !((Long2ObjectMap<?>) cache.invoke(candidate)).containsKey(clicked.asLong())) continue;
                var owner = (BlockEntity) host.invoke(candidate);
                if (owner == null || owner == tile || owner.isRemoved() || !level.hasChunkAt(owner.getBlockPos())
                        || level.getBlockEntity(owner.getBlockPos()) != owner || !(boolean) complete.invoke(owner)
                        || (target != null && target != owner)) return null;
                for (Object name : (Set<?>) names.invoke(owner)) {
                    if (state.invoke(owner, name) == candidate && shape.invoke(owner, name) instanceof GtPatternRules rule
                            && rule.hfe$getExclusions().stream().anyMatch(p -> p.matcher(id.toString()).matches())) {
                        return null;
                    }
                }
                target = owner;
                matched = candidate;
            }
            if (target == null || MachineTargets.excluded(level, target.getBlockPos())
                    || WorkFaceRules.blocksGtRedirect(BuiltInRegistries.BLOCK.getKey(target.getBlockState().getBlock()), id)
                    || !(boolean) allowed.invoke(null, player, target)) return null;
            Object ui = ui(target);
            if (ui == null) return null;
            Direction face = (Direction) front.invoke(target);
            BlockPos pos = target.getBlockPos();
            var hostHit = new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false);
            if (!(boolean) menuMethod(ui, false).invoke(ui, player, InteractionHand.MAIN_HAND, hostHit)) return null;
            return new Route(player, hit, part, tile, target, matched, ui, hostHit);
        }
    }
}
