package dev.goblincoders.humanfactors;

import com.electronwill.nightconfig.core.CommentedConfig;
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
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fml.config.ConfigTracker;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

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
        var original = ConfigTracker.INSTANCE.fileMap().get(HumanFactorsEngineering.MOD_ID + "-common.toml").getConfigData();
        var config = CommentedConfig.inMemory();
        ApproachConfig.SPEC.correct(config);
        config.set("machineApproach.excludeDoubleChests", true);
        try {
            ApproachConfig.SPEC.setConfig(config);
            helper.assertTrue(MachineTargets.excluded(level, left), "Left half still managed");
            helper.assertTrue(MachineTargets.excluded(level, right), "Right half still managed");
            level.removeBlock(left, false);
            helper.assertFalse(MachineTargets.excluded(level, right), "Single chest excluded");
        } finally {
            ApproachConfig.SPEC.setConfig(original);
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
