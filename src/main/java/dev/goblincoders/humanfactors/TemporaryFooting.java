package dev.goblincoders.humanfactors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

public final class TemporaryFooting {
    private static final Map<ServerLevel, Map<BlockPos, TemporaryFooting>> PLACED = new IdentityHashMap<>();
    private final ServerLevel level;
    private final BlockPos position;
    private final BlockState previous;
    private final Block block;
    private final ItemStack item;

    private TemporaryFooting(ServerLevel level, BlockPos position, BlockState previous, Block block, ItemStack item) {
        this.level = level;
        this.position = position;
        this.previous = previous;
        this.block = block;
        this.item = item;
    }

    enum Failure {
        NONE, UNSUPPORTED, ADVENTURE_RESTRICTED
    }

    record Attempt(TemporaryFooting footing, Failure failure) {
        static final Attempt SKIPPED = new Attempt(null, Failure.NONE);
        static final Attempt UNSUPPORTED = new Attempt(null, Failure.UNSUPPORTED);
        static final Attempt ADVENTURE_RESTRICTED = new Attempt(null, Failure.ADVENTURE_RESTRICTED);
    }

    private static final class FootingContext extends BlockPlaceContext {
        FootingContext(ServerPlayer player, ItemStack item, BlockPos pos) {
            super(player, InteractionHand.OFF_HAND, item,
                    new BlockHitResult(new Vec3(player.getX(), pos.getY() + 1, player.getZ()), Direction.UP, pos, false));
        }

        @Override
        public BlockPos getClickedPos() {
            // Replace the block underfoot even when normal placement would target the block above it.
            return getHitResult().getBlockPos();
        }
    }

    static Attempt place(ServerPlayer player, BlockPos operatedBlock) {
        ItemStack offhand = player.getOffhandItem();
        if (offhand.isEmpty() || !(offhand.getItem() instanceof BlockItem blockItem)) {
            return Attempt.SKIPPED;
        }
        ServerLevel level = player.serverLevel();
        BlockPos pos = BlockPos.containing(player.getX(), player.getBoundingBox().minY - 1.0e-6, player.getZ());
        if (pos.equals(operatedBlock)) {
            return Attempt.SKIPPED;
        }
        Block block = blockItem.getBlock();
        if (!isReversible(block.defaultBlockState())) {
            return Attempt.UNSUPPORTED;
        }
        if (lookup(level, pos) != null || level.captureBlockSnapshots || level.restoringBlockSnapshots
                || !level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos)
                || !level.mayInteract(player, pos)
                || !offhand.isItemEnabled(level.enabledFeatures())
                || !block.isEnabled(level.enabledFeatures())) {
            return Attempt.SKIPPED;
        }
        if (!player.mayUseItemAt(pos, Direction.UP, offhand)) {
            return Attempt.ADVENTURE_RESTRICTED;
        }

        BlockState previous = level.getBlockState(pos);
        if (!isReversible(previous) || previous.getDestroySpeed(level, pos) < 0) {
            return Attempt.SKIPPED;
        }

        ItemStack item = offhand.copyWithCount(1);
        BlockState candidate = block.getStateForPlacement(new FootingContext(player, item, pos));
        if (candidate == null) {
            return Attempt.SKIPPED;
        }
        BlockState placed = readStateTag(candidate, item.getTagElement("BlockStateTag"));
        if (!isReversible(placed)) {
            return Attempt.UNSUPPORTED;
        }
        if (placed == previous || !placed.canSurvive(level, pos)) {
            return Attempt.SKIPPED;
        }

        BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos);
        int snapshotStart = level.capturedBlockSnapshots.size();
        level.captureBlockSnapshots = true;
        boolean changed;
        try {
            changed = level.setBlock(pos, placed, Block.UPDATE_ALL);
        } finally {
            level.captureBlockSnapshots = false;
            level.capturedBlockSnapshots.subList(snapshotStart, level.capturedBlockSnapshots.size()).clear();
        }
        if (!changed && level.getBlockState(pos) == previous) {
            return Attempt.SKIPPED;
        }

        // Allow Forge protection listeners to veto the swap before it is published.
        boolean canceled;
        try {
            canceled = ForgeEventFactory.onBlockPlace(player, snapshot, Direction.UP);
        } catch (RuntimeException exception) {
            restoreSnapshot(level, snapshot);
            throw exception;
        }
        ItemStack current = player.getOffhandItem();
        if (canceled || !changed || level.getBlockState(pos) != placed || !ItemStack.isSameItemSameTags(current, item)) {
            restoreSnapshot(level, snapshot);
            return Attempt.SKIPPED;
        }

        current.shrink(1);
        syncOffhand(player);
        TemporaryFooting footing = new TemporaryFooting(level, pos, previous, placed.getBlock(), item);
        PLACED.computeIfAbsent(level, ignored -> new HashMap<>()).put(pos, footing);
        placed.onPlace(level, pos, previous, false);
        level.markAndNotifyBlock(pos, level.getChunkAt(pos), previous, placed, Block.UPDATE_ALL, 512);
        return new Attempt(footing, Failure.NONE);
    }

    void restore(ServerPlayer owner) {
        if (lookup(level, position) != this) {
            return;
        }
        forget(level, position);
        BlockState current = level.getBlockState(position);
        if (current.is(block) && (current == previous || level.setBlockAndUpdate(position, previous))) {
            refund(owner);
        }
    }

    // Block updates can change properties without losing ownership, such as a fence updating its connections.
    public static void blockChanged(ServerLevel level, BlockPos position, BlockState current) {
        TemporaryFooting footing = lookup(level, position);
        if (footing != null && !current.is(footing.block)) {
            forget(level, position);
        }
    }

    private static TemporaryFooting lookup(ServerLevel level, BlockPos position) {
        Map<BlockPos, TemporaryFooting> blocks = PLACED.get(level);
        return blocks == null ? null : blocks.get(position);
    }

    private static void forget(ServerLevel level, BlockPos position) {
        Map<BlockPos, TemporaryFooting> blocks = PLACED.get(level);
        blocks.remove(position);
        if (blocks.isEmpty()) {
            PLACED.remove(level);
        }
    }

    private static boolean isReversible(BlockState state) {
        return !state.hasBlockEntity() && !state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                && !state.hasProperty(BlockStateProperties.BED_PART);
    }

    private static BlockState readStateTag(BlockState state, CompoundTag tag) {
        if (tag != null) {
            for (Property<?> property : state.getProperties()) {
                if (tag.contains(property.getName())) {
                    state = setProperty(state, property, tag.getString(property.getName()));
                }
            }
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState setProperty(BlockState state, Property<T> property, String value) {
        return property.getValue(value).map(parsed -> state.setValue(property, parsed)).orElse(state);
    }

    private static void restoreSnapshot(ServerLevel level, BlockSnapshot snapshot) {
        level.restoringBlockSnapshots = true;
        try {
            snapshot.restore(true, false);
        } finally {
            level.restoringBlockSnapshots = false;
        }
    }

    private void refund(ServerPlayer owner) {
        ItemStack offhand = owner.getOffhandItem();
        if (offhand.isEmpty()) {
            owner.setItemInHand(InteractionHand.OFF_HAND, item);
        } else if (ItemStack.isSameItemSameTags(offhand, item) && offhand.getCount() < offhand.getMaxStackSize()) {
            offhand.grow(1);
        } else {
            var inventory = owner.getInventory();
            if (inventory.getSlotWithRemainingSpace(item) >= 0 || inventory.getFreeSlot() >= 0) {
                inventory.add(item);
            }
            if (!item.isEmpty()) {
                owner.drop(item, false);
            }
        }
        syncOffhand(owner);
    }

    private static void syncOffhand(ServerPlayer player) {
        player.getInventory().setChanged();
        // Container -2 updates the player inventory even while another menu is open.
        player.connection.send(new ClientboundContainerSetSlotPacket(-2, 0, Inventory.SLOT_OFFHAND,
                player.getOffhandItem()));
    }
}
