package dev.goblincoders.humanfactors;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.ModList;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

@EventBusSubscriber(modid = HumanFactorsEngineering.MOD_ID)
public final class MachineApproach {
    // Half a snow-layer increment, so a nearby discrete surface can support a fractional target.
    private static final double FOOTING_MARGIN = 1.0 / 16;
    private static final double CONTACT_EPSILON = 1.0e-6;
    private static final int ARRIVAL_TIMEOUT = 60;
    private static final Map<ServerPlayer, Journey> ACTIVE = new IdentityHashMap<>();
    private static final ThreadLocal<BlockUse> BLOCK_USE = new ThreadLocal<>();
    private static int nextId;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void rightClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Journey journey = ACTIVE.get(player);
            // MBD2 can start a journey inside this very event. Let the same physical click
            // reach the machine's onUse scripts (e.g. reactor mode switching), but no new click.
            if (journey == null || journey.hit == event.getHitVec()) return;
            event.setCancellationResult(InteractionResult.CONSUME);
            event.setCanceled(true);
        }
    }

    public static InteractionResult withBlockUse(Player user, BlockHitResult hit, BooleanSupplier structureValid,
                                                  Supplier<InteractionResult> action) {
        // Vanilla can fall back to useWithoutItem even when the main hand holds an item.
        if (!(user instanceof ServerPlayer player) || player instanceof FakePlayer || !canControl(player)
                || !player.getMainHandItem().isEmpty()) {
            return action.get();
        }
        Journey journey = ACTIVE.get(player);
        if (journey != null && (structureValid != null || journey.hit != hit)) return InteractionResult.CONSUME;
        if (player.containerMenu != player.inventoryMenu) return action.get();

        BlockUse previous = BLOCK_USE.get();
        BlockUse current = new BlockUse(player, hit, structureValid);
        // The following BlockState.use may request the same menu a second time.
        current.menuHandled = journey != null;
        BLOCK_USE.set(current);
        try {
            InteractionResult result = action.get();
            if (result == InteractionResult.PASS && structureValid == null && !current.menuRequested
                    && !current.menuHandled && player.containerMenu == player.inventoryMenu
                    && player.getMainHandItem().isEmpty() && ModList.get().isLoaded("gtceu")) {
                var route = GtStructure.find(player, hit);
                if (route != null) {
                    current.redirect = route;
                    return deferMenu(player, route.pos(), route::open) ? InteractionResult.CONSUME : result;
                }
            }
            return current.menuHandled && !result.consumesAction() ? InteractionResult.CONSUME : result;
        } finally {
            if (previous == null) {
                BLOCK_USE.remove();
            } else {
                BLOCK_USE.set(previous);
            }
        }
    }

    // Implemented on GT 8's IO base class, including its ME and steam subclasses.
    public interface GtIoPart {}

    public interface TileHolder {
        BlockEntity getHolder();
    }

    public interface MbdMenu extends TileHolder {
        InteractionResult openUI(Player player);
    }

    public interface BlockUiPosition {
        BlockPos pos();
    }

    public static boolean deferBlockMenuAt(ServerPlayer player, BlockPos menuPos, Runnable openMenu) {
        BlockUse use = BLOCK_USE.get();
        return use != null && use.hit.getBlockPos().equals(menuPos) && deferMenu(player, menuPos, openMenu);
    }

    public static boolean deferMenuFromProvider(ServerPlayer player, MenuProvider provider, Runnable openMenu) {
        BlockPos hostPos = provider instanceof BlockEntity tile ? tile.getBlockPos() : null;
        return deferMenu(player, hostPos, openMenu);
    }

    public static boolean deferMenu(ServerPlayer player, BlockPos menuPos, Runnable openMenu) {
        BlockUse use = BLOCK_USE.get();
        if (use == null || use.player != player) {
            return false;
        }
        use.menuRequested = true;
        if (use.menuHandled) {
            return true;
        }

        ServerLevel level = player.serverLevel();
        BlockPos pos = use.hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        BlockPos hostPos = menuPos == null ? pos : menuPos.immutable();
        // Returning false here lets the original menu open, even if JS would deny it.
        if (MachineTargets.excluded(level, pos)
                || (!hostPos.equals(pos) && MachineTargets.excluded(level, hostPos))) return false;
        if (ImmersiveEngineeringInteraction.available()
                && ImmersiveEngineeringInteraction.excludedMaster(level, pos, hostPos)) return false;
        if (ModList.get().isLoaded("ae2") && MachineTargets.excludedTerminal(level, use.hit)) return false;
        Block hostBlock = level.getBlockState(hostPos).getBlock();
        var hostId = BuiltInRegistries.BLOCK.getKey(hostBlock);
        var clickedId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!WorkFaceRules.allowsMenu(hostId, clickedId)) {
            use.menuHandled = true;
            return true;
        }

        // Scripted parts (e.g. buses) have their own work surface. Plain casing uses the controller.
        BlockHitResult operationHit = use.hit;
        if (use.redirect != null || (use.structureValid != null && !hostPos.equals(pos) && !WorkFaceRules.hasRule(clickedId))) {
            pos = hostPos;
            state = level.getBlockState(pos);
            operationHit = use.redirect == null ? use.hit.withPosition(pos) : use.redirect.hit();
        }
        Vec3 origin = player.position();
        OperationStation station = ModList.get().isLoaded("mekanism")
                ? MekanismBoundingInteraction.match(player, hostPos, use.hit) : null;
        if (station == null && ImmersiveEngineeringInteraction.available()) {
            station = ImmersiveEngineeringInteraction.match(player, hostPos, use.hit);
        }
        if (station == null && clickedId != null && clickedId.getNamespace().equals("forestry")) {
            station = ForestryStructure.match(player, clickedId, hostPos, use.hit);
        }
        if (station == null && clickedId != null && clickedId.getNamespace().equals("railcraft")) {
            station = RailcraftStructure.match(player, clickedId, hostPos, use.hit);
        }
        if (station == null && clickedId != null && clickedId.getNamespace().equals("bigreactors")) {
            station = ExtremeReactorsInteraction.match(player, clickedId, hostPos, use.hit);
        }
        MachineTargets.Target target = null;
        Vec3 end;
        if (station != null) {
            // A script may call into other menu-opening code while handling this click.
            use.menuHandled = true;
            switch (station.resolve()) {
                case CANCEL -> { return true; }
                case NATIVE_MENU -> {
                    use.menuHandled = false;
                    return false;
                }
            }
            end = station.feet();
        } else {
            target = MachineTargets.find(level, state, operationHit, origin, player);
            if (target == null) {
                // A rejected grindstone click must not fall through to the vanilla menu.
                use.menuHandled = WorkFaceRules.forBlock(BuiltInRegistries.BLOCK.getKey(state.getBlock())).grindstone(state);
                return use.menuHandled;
            }
            end = MachineTargets.feetForTarget(pos, target, origin);
        }
        BlockPos endBlock = BlockPos.containing(end);
        if (!level.getWorldBorder().isWithinBounds(endBlock) || (station != null && level.isOutsideBuildHeight(endBlock))) {
            return station != null;
        }
        // Detect posture from the nominal floor, preserving the sink in either pose.
        double proneRise = proneRise(player, end.add(0, floorOverlap(end), 0));

        boolean forceProne = station != null ? station.forceProne() : target != null && target.forceProne();
        Pose arrivalPose = proneRise > 0 || forceProne ? Pose.SWIMMING : Pose.STANDING;
        float eyeHeight = player.getEyeHeight(arrivalPose);
        Vec3 eyes = end.add(0, proneRise + eyeHeight, 0);
        Vec3 aim = station != null ? station.aimFrom(eyes) : target.aimPoint(pos).subtract(eyes);
        float pitch = (float) -Math.toDegrees(Math.atan2(aim.y, aim.horizontalDistance()));
        float yaw = aim.horizontalDistanceSqr() == 0
                ? player.getYRot() : (float) Math.toDegrees(Math.atan2(-aim.x, aim.z));
        ApproachMotion motion = new ApproachMotion(origin, end, player.getYRot(), player.getXRot(),
                Mth.wrapDegrees(yaw), pitch, proneRise, arrivalPose == Pose.SWIMMING);
        BlockEntity host = level.getBlockEntity(hostPos);
        BooleanSupplier structureValid = use.redirect != null ? use.redirect::valid
                : use.structureValid != null ? use.structureValid
                : ModList.get().isLoaded("mekanism") ? Mekanism.structureGuard(host) : () -> true;
        Runnable openIfValid = () -> {
            if (level.hasChunkAt(hostPos) && level.getBlockState(hostPos).is(hostBlock)
                    && level.getBlockEntity(hostPos) == host && structureValid.getAsBoolean()
                    && WorkFaceRules.allowsMenu(hostId, clickedId)) {
                openMenu.run();
            }
        };
        Journey journey = new Journey(++nextId, level, state.getBlock(), operationHit, target, station, openIfValid,
                motion, player.isShiftKeyDown(), player.getForcedPose());
        use.menuHandled = true;
        ACTIVE.put(player, journey);
        ApproachNetwork.begin(player, journey.id, motion);
        return true;
    }

    private static double floorOverlap(Vec3 feet) {
        // Measure from the next grid plane even below Y=0. Never round the actual position.
        return Math.ceil(feet.y) - feet.y;
    }

    private static double proneRise(ServerPlayer player, Vec3 feet) {
        ServerLevel level = player.serverLevel();
        AABB body = player.getDimensions(Pose.STANDING).makeBoundingBox(feet);
        // The lower one-block band covers the part of a standing player that can sink into a floor.
        double waist = feet.y + 1;
        AABB lower = new AABB(body.minX, body.minY, body.minZ, body.maxX, waist, body.maxZ);
        AABB upper = new AABB(body.minX, waist, body.minZ, body.maxX, body.maxY, body.maxZ);

        if (level.getBlockCollisions(player, upper).iterator().hasNext()) {
            return 0;
        }

        double surface = feet.y;
        for (var shape : level.getBlockCollisions(player, lower)) {
            surface = Math.max(surface, shape.max(Direction.Axis.Y));
        }
        if (surface <= feet.y || surface > waist) {
            return 0;
        }

        AABB proneBody = player.getDimensions(Pose.SWIMMING).makeBoundingBox(feet.x, surface, feet.z);
        return level.getBlockCollisions(player, proneBody).iterator().hasNext() ? 0 : surface - feet.y;
    }

    public static boolean isActive(ServerPlayer player) {
        return ACTIVE.containsKey(player);
    }

    public static boolean isPinned(ServerPlayer player) {
        Journey journey = ACTIVE.get(player);
        return journey != null && journey.menu != null;
    }

    static void arrived(ServerPlayer player, int id) {
        Journey journey = ACTIVE.get(player);
        if (journey != null && journey.id == id) {
            journey.clientArrived = true;
        }
    }

    @SubscribeEvent
    public static void beforeTick(PlayerTickEvent.Pre event) {
        tick(event);
    }

    @SubscribeEvent
    public static void afterTick(PlayerTickEvent.Post event) {
        tick(event);
    }

    private static void tick(PlayerTickEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Journey journey = ACTIVE.get(player);
        if (journey == null) {
            return;
        }

        boolean sameLevel = player.serverLevel() == journey.level;
        BlockPos position = journey.hit.getBlockPos();
        boolean valid = sameLevel && canControl(player) && journey.level.hasChunkAt(position);
        if (journey.menu != null) {
            if (!valid || player.containerMenu != journey.menu) {
                release(player, journey, false);
                if (player.containerMenu == journey.menu) {
                    player.closeContainer();
                }
            } else {
                applyPosition(player, journey.motion, journey.motion.duration());
                if (!hasFooting(player, journey.motion)) {
                    player.closeContainer();
                }
            }
            return;
        }

        if (!valid || player.containerMenu != player.inventoryMenu) {
            release(player, journey, sameLevel && player.isAlive());
            return;
        }
        BlockState state = journey.level.getBlockState(position);
        if (!state.is(journey.block) || journey.tick > journey.motion.duration() + ARRIVAL_TIMEOUT) {
            release(player, journey, true);
            return;
        }

        if (event instanceof PlayerTickEvent.Pre) {
            applyPosition(player, journey.motion, ++journey.tick);
        } else if (journey.clientArrived && journey.tick >= journey.motion.duration()) {
            var station = journey.station;
            BlockPos anchor = station == null ? journey.target.operationPos(position) : station.anchor();
            boolean targetValid = station != null ? station.stillValid(journey.level) : journey.target.equals(
                    MachineTargets.find(journey.level, state, journey.hit, journey.motion.start(), player));
            if (!targetValid) {
                release(player, journey, true);
                return;
            }
            applyPosition(player, journey.motion, journey.tick);
            boolean supported = hasFooting(player, journey.motion);
            if (!supported) {
                TemporaryFooting.Attempt attempt = TemporaryFooting.place(player, anchor);
                journey.footing = attempt.footing();
                supported = hasFooting(player, journey.motion);
                if (attempt.failure() == TemporaryFooting.Failure.UNSUPPORTED) {
                    warn(player, "unsupported_footing");
                } else if (!supported) {
                    warn(player, attempt.failure() == TemporaryFooting.Failure.ADVENTURE_RESTRICTED
                            ? "adventure_footing" : "missing_footing");
                }
            }
            // A fixed station can be across the machine from the initially reached proxy.
            // The native menu still validates access from the station.
            if (supported && (station != null || player.canInteractWithBlock(journey.target.operationPos(position), 0))) {
                try {
                    journey.openMenu.run();
                } catch (RuntimeException exception) {
                    release(player, journey, true);
                    throw exception;
                }
            }
            AbstractContainerMenu menu = player.containerMenu;
            if (menu != player.inventoryMenu) {
                journey.menu = menu;
                ApproachNetwork.hold(player, journey.id);
                if (station != null) station.opened();
            } else {
                release(player, journey, true);
            }
        }
    }

    private static void applyPosition(ServerPlayer player, ApproachMotion motion, int tick) {
        player.setShiftKeyDown(false);
        motion.apply(player, tick);
        // Commit before vanilla checks whether the player's eyes are in a wall.
        player.connection.resetPosition();
    }

    private static void warn(ServerPlayer player, String reason) {
        player.sendSystemMessage(Component.translatable("message.human_factors_engineering." + reason)
                .withStyle(ChatFormatting.RED), true);
    }

    private static boolean hasFooting(ServerPlayer player, ApproachMotion motion) {
        return hasFooting(player, player.getBoundingBox(), motion.end());
    }

    enum GrindstoneSpace { BLOCKED, NEEDS_FOOTING, CLEAR }

    static GrindstoneSpace grindstoneSpace(ServerPlayer player, Vec3 feet) {
        ServerLevel level = player.serverLevel();
        double rise = proneRise(player, feet);
        AABB body = player.getDimensions(rise > 0 ? Pose.SWIMMING : Pose.STANDING)
                .makeBoundingBox(feet.add(0, rise, 0));
        if (!level.noCollision(player, body)) return GrindstoneSpace.BLOCKED;
        return hasFooting(player, body, feet) ? GrindstoneSpace.CLEAR : GrindstoneSpace.NEEDS_FOOTING;
    }

    private static boolean hasFooting(ServerPlayer player, AABB body, Vec3 end) {
        // Only fractional targets allow a small gap. Embedded feet still count as supported.
        double overlap = floorOverlap(end);
        double contact = body.minY - (overlap > 0 ? FOOTING_MARGIN : 0);
        AABB feet = new AABB(body.minX, contact - CONTACT_EPSILON, body.minZ,
                body.maxX, body.minY + overlap, body.maxZ);
        ServerLevel level = player.serverLevel();
        if (level.findSupportingBlock(player, feet).isPresent()) return true;

        // A horizontal cable can support the station even when its core stops short of the grid plane.
        AABB reach = new AABB(body.minX, body.minY - 0.5 - CONTACT_EPSILON, body.minZ,
                body.maxX, body.minY, body.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(reach.minX, reach.minY, reach.minZ),
                BlockPos.containing(reach.maxX, reach.maxY, reach.maxZ))) {
            BlockState state = level.getBlockState(pos);
            var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            if (id == null || !id.getPath().contains("cable")) continue;
            var shape = state.getCollisionShape(level, pos, net.minecraft.world.phys.shapes.CollisionContext.of(player));
            if (shape.toAabbs().stream().anyMatch(box -> box.move(pos).intersects(reach))) return true;
        }
        return false;
    }

    private static boolean canControl(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger() && !player.isSleeping()
                && !player.isChangingDimension();
    }

    private static void release(ServerPlayer player, Journey journey, boolean synchronize) {
        ACTIVE.remove(player);
        clearJourney(player, journey);
        if (liftOutOfFloor(player, journey) || synchronize) {
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        }
        ApproachNetwork.end(player, journey.id);
    }

    // Restore normal gravity only after clearing the intentional overlap with a thin floor.
    private static boolean liftOutOfFloor(ServerPlayer player, Journey journey) {
        double depth = floorOverlap(journey.motion.end());
        if (depth == 0 || !player.isAlive() || player.level() != journey.level
                || player.position().distanceToSqr(journey.motion.end().add(0, journey.motion.proneRise(), 0)) > 1e-6) {
            return false;
        }
        AABB body = player.getBoundingBox();
        AABB buried = new AABB(body.minX, body.minY, body.minZ, body.maxX, body.minY + depth, body.maxZ);
        double surface = body.minY;
        for (var shape : journey.level.getBlockCollisions(player, buried)) {
            surface = Math.max(surface, shape.max(Direction.Axis.Y));
        }
        double rise = surface - body.minY;
        if (rise <= 0 || rise > depth + CONTACT_EPSILON
                || journey.level.getBlockCollisions(player, body.move(0, rise, 0)).iterator().hasNext()) {
            return false;
        }
        player.setPos(player.getX(), surface, player.getZ());
        return true;
    }

    private static void clearJourney(ServerPlayer player, Journey journey) {
        if (journey.footing != null) {
            journey.footing.restore(player);
        }
        player.setShiftKeyDown(journey.originalShift);
        player.setForcedPose(journey.originalForcedPose);
        if (journey.menu != null && journey.station != null) journey.station.closed();
    }

    @SubscribeEvent
    public static void menuClosed(PlayerContainerEvent.Close event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Journey journey = ACTIVE.get(player);
            if (journey != null && journey.menu == event.getContainer()) {
                release(player, journey, false);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void playerDied(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Journey journey = ACTIVE.get(player);
            if (journey != null) {
                release(player, journey, false);
            }
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Journey journey = ACTIVE.remove(player);
            if (journey != null) {
                clearJourney(player, journey);
            }
        }
    }

    private static final class Mekanism {
        static BooleanSupplier structureGuard(BlockEntity host) {
            if (host instanceof mekanism.common.tile.prefab.TileEntityMultiblock<?> tile) {
                var structure = tile.getMultiblock();
                boolean formed = structure.isFormed();
                return () -> tile.getMultiblock() == structure && structure.isFormed() == formed;
            }
            return () -> true;
        }
    }

    private static final class BlockUse {
        final ServerPlayer player;
        final BlockHitResult hit;
        final BooleanSupplier structureValid;
        GtStructure.Route redirect;
        boolean menuRequested;
        boolean menuHandled;

        BlockUse(ServerPlayer player, BlockHitResult hit, BooleanSupplier structureValid) {
            this.player = player;
            this.hit = hit;
            this.structureValid = structureValid;
        }
    }

    private static final class Journey {
        final int id;
        final ServerLevel level;
        final Block block;
        final BlockHitResult hit;
        final MachineTargets.Target target;
        final OperationStation station;
        final Runnable openMenu;
        final ApproachMotion motion;
        final boolean originalShift;
        final Pose originalForcedPose;
        int tick;
        boolean clientArrived;
        AbstractContainerMenu menu;
        TemporaryFooting footing;

        Journey(int id, ServerLevel level, Block block, BlockHitResult hit, MachineTargets.Target target,
                OperationStation station, Runnable openMenu, ApproachMotion motion,
                boolean originalShift, Pose originalForcedPose) {
            this.id = id;
            this.level = level;
            this.block = block;
            this.hit = hit;
            this.target = target;
            this.station = station;
            this.openMenu = openMenu;
            this.motion = motion;
            this.originalShift = originalShift;
            this.originalForcedPose = originalForcedPose;
        }
    }
}
