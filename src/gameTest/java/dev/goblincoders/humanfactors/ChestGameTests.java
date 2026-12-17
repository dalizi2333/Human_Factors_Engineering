package dev.goblincoders.humanfactors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.List;

@GameTestHolder(HumanFactorsEngineering.MOD_ID)
@PrefixGameTestTemplate(false)
public class ChestGameTests {
    @GameTest(template = "empty")
    public static void eitherHalfUsesTheWholeLid(GameTestHelper helper) {
        var level = helper.getLevel();
        var left = helper.absolutePos(new BlockPos(3, 1, 3));
        for (var block : List.of(Blocks.CHEST, Blocks.TRAPPED_CHEST)) {
            for (Direction front : Direction.Plane.HORIZONTAL) {
                var right = placePair(level, left, block, front);
                var center = Vec3.atBottomCenterOf(left).relative(front.getClockWise(), 0.5);
                for (var pos : List.of(left, right)) {
                    helper.assertFalse(MachineTargets.excluded(level, pos), "Unexpected exclusion at " + pos);
                    var target = find(level, pos);
                    helper.assertTrue(target != null, "Missing target at " + pos);
                    var feet = MachineTargets.feetForTarget(pos, target, Vec3.atCenterOf(pos));
                    helper.assertTrue(feet.equals(center.relative(front, 1)), "Wrong feet for " + front + " at " + pos);
                    helper.assertTrue(target.aimPoint(pos).equals(center.add(0, 1, 0)), "Wrong aim at " + pos);
                }
                level.removeBlock(right, false);
                var single = find(level, left);
                helper.assertTrue(single.aimPoint(left).equals(Vec3.atBottomCenterOf(left).add(0, 1, 0)),
                        "Single chest should use its own lid");
                level.removeBlock(left, false);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void staleMenuIsRejected(GameTestHelper helper) {
        var level = helper.getLevel();
        var left = helper.absolutePos(new BlockPos(3, 1, 3));
        var right = placePair(level, left, Blocks.CHEST, Direction.SOUTH);
        var target = find(level, left);
        helper.assertTrue(target.equals(find(level, left)), "Unchanged chest failed arrival check");
        level.setBlockAndUpdate(right.above(), Blocks.STONE.defaultBlockState());
        helper.assertTrue(find(level, left) == null, "Blocked lid still usable");
        level.removeBlock(right.above(), false);
        level.removeBlock(right, false);
        helper.assertFalse(target.equals(find(level, left)), "Removed half still usable");
        placePair(level, left, Blocks.CHEST, Direction.SOUTH);
        helper.assertFalse(target.equals(find(level, left)), "Replacement reused the old menu");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void doubleChestExclusionLeavesSinglesEnabled(GameTestHelper helper) {
        var level = helper.getLevel();
        var left = helper.absolutePos(new BlockPos(3, 1, 3));
        var right = placePair(level, left, Blocks.CHEST, Direction.SOUTH);
        // Writing to the watched TOML here can race Forge's asynchronous config reload.
        net.neoforged.neoforge.common.ModConfigSpec.BooleanValue setting =
                ApproachConfig.SPEC.getValues().get("machineApproach.excludeDoubleChests");
        boolean original = setting.get();
        try {
            setting.set(true);
            helper.assertTrue(MachineTargets.excluded(level, left), "Left half still managed");
            helper.assertTrue(MachineTargets.excluded(level, right), "Right half still managed");
            level.removeBlock(left, false);
            helper.assertFalse(MachineTargets.excluded(level, right), "Single chest excluded");
        } finally {
            setting.set(original);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void exactLidRuleWinsOverWildcardUntilReload(GameTestHelper helper) {
        var level = helper.getLevel();
        var left = helper.absolutePos(new BlockPos(3, 1, 3));
        var right = placePair(level, left, Blocks.CHEST, Direction.SOUTH);
        var center = Vec3.atBottomCenterOf(left).add(-0.5, 1, 0);
        var rules = new WorkFaceRules.Builder();
        try {
            rules.set("minecraft:chest", "front_top");
            rules.useClickedFace("minecraft:*chest");
            rules.publish();
            helper.assertTrue(find(level, left).aimPoint(left).equals(center), "Wildcard displaced exact front_top");
            var next = new WorkFaceRules.Builder();
            next.useClickedFace("minecraft:*chest");
            next.publish();
            helper.assertTrue(find(level, right).aimPoint(right).equals(Vec3.atBottomCenterOf(right).add(0, 1, 0)),
                    "Explicit clicked-face rule should aim at the clicked half");
        } finally {
            WorkFaceRules.clear();
        }
        helper.assertTrue(find(level, right).aimPoint(right).equals(center), "Missing default after reload");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyEmptyMainHandDefersMenus(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "HFE"), ClientInformation.createDefault());
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        // A denied menu proves the context was installed without sending packets to an unconnected player.
        var rules = new WorkFaceRules.Builder();
        rules.setMenuAccess("minecraft:chest", "minecraft:furnace");
        try {
            rules.publish();
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.STONE));
            for (boolean held : List.of(true, false)) {
                player.setItemInHand(InteractionHand.MAIN_HAND, held ? new ItemStack(Items.STICK) : ItemStack.EMPTY);
                var factory = new com.gregtechceu.gtceu.api.mui.factory.MachineUIFactory();
                MachineApproach.withBlockUse(player, hit, null, () -> {
                    factory.open(player, () -> pos);
                    return InteractionResult.SUCCESS;
                });
                MachineApproach.withBlockUse(player, hit, null, () -> {
                    factory.open(player, pos);
                    return InteractionResult.SUCCESS;
                });
                helper.assertTrue(factory.opened == (held ? 2 : 0), "GT 8 factory bypassed the hand or menu rules");
                var result = MachineApproach.withBlockUse(player, hit, null, () -> {
                    boolean intercepted = MachineApproach.deferMenu(player, pos, () -> {});
                    helper.assertTrue(intercepted != held, "Wrong interception with held=" + held);
                    return InteractionResult.PASS;
                });
                helper.assertTrue(result == (held ? InteractionResult.PASS : InteractionResult.CONSUME),
                        "Unexpected interaction result");
            }
        } finally {
            WorkFaceRules.clear();
        }
        helper.succeed();
    }

    private static BlockPos placePair(ServerLevel level, BlockPos left, Block block, Direction front) {
        var state = block.defaultBlockState().setValue(ChestBlock.FACING, front);
        var right = left.relative(front.getClockWise());
        level.setBlockAndUpdate(left, state.setValue(ChestBlock.TYPE, ChestType.LEFT));
        level.setBlockAndUpdate(right, state.setValue(ChestBlock.TYPE, ChestType.RIGHT));
        return right;
    }

    private static MachineTargets.Target find(ServerLevel level, BlockPos pos) {
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        return MachineTargets.find(level, level.getBlockState(pos), hit, Vec3.atCenterOf(pos),
                FakePlayerFactory.getMinecraft(level));
    }
}
