package dev.goblincoders.humanfactors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HumanFactorsEngineering.MOD_ID)
@PrefixGameTestTemplate(false)
public class UpperInteractionTests {
    @GameTest(template = "empty")
    public static void bothHitsUseSameFrontAndTop(GameTestHelper helper) {
        var level = helper.getLevel();
        var host = helper.absolutePos(new BlockPos(3, 1, 3));
        var top = Vec3.atBottomCenterOf(host.above());
        var rules = new WorkFaceRules.Builder();
        try {
            rules.set("minecraft:furnace", "front_top");
            rules.publish();
            for (Direction front : Direction.Plane.HORIZONTAL) {
                var state = Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, front);
                level.setBlockAndUpdate(host, state);
                var eye = top.relative(front, 2).add(0, 0.6, 0);
                var upper = UpperInteraction.find(level, eye, eye.relative(front, -4), null);
                var lower = new BlockHitResult(Vec3.atCenterOf(host).relative(front, 0.5), front, host, false);
                var player = FakePlayerFactory.getMinecraft(level);
                var target = MachineTargets.find(level, state, lower, eye, player);
                helper.assertTrue(upper != null && target.equals(MachineTargets.find(level, state, upper, eye, player)),
                        "Different operation surfaces for " + front);
                helper.assertTrue(target.aimPoint(host).equals(top), "Not looking at the top for " + front);
                var feet = Vec3.atBottomCenterOf(host.relative(front));
                helper.assertTrue(MachineTargets.feetForTarget(host, target, eye).equals(feet), "Wrong side for " + front);
            }
        } finally {
            WorkFaceRules.clear();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyUnobstructedUpperCellForwards(GameTestHelper helper) {
        var level = helper.getLevel();
        var host = helper.absolutePos(new BlockPos(3, 1, 3));
        var center = Vec3.atCenterOf(host.above());
        var eye = center.relative(Direction.NORTH, 2);
        var end = center.relative(Direction.SOUTH, 2);
        level.setBlockAndUpdate(host, Blocks.FURNACE.defaultBlockState());
        var hit = UpperInteraction.find(level, eye, end, null);
        helper.assertTrue(hit != null && hit.getBlockPos().equals(host) && hit.getDirection() == Direction.UP
                && hit.getLocation().equals(Vec3.atBottomCenterOf(host.above())), "Expected host top");
        helper.assertTrue(UpperInteraction.find(level, eye, end, hit) == null, "Native hit replaced");
        var high = new BlockHitResult(center.add(0, 0.18, 0), Direction.UP, host, false);
        var fixed = UpperInteraction.find(level, eye, end, high);
        helper.assertTrue(fixed != null && fixed.getLocation().equals(hit.getLocation()), "Oversized shape hit");
        var closer = new BlockHitResult(eye.relative(Direction.SOUTH, 1), Direction.NORTH, host.north().above(), false);
        helper.assertTrue(UpperInteraction.find(level, eye, end, closer) == null, "Clicked through obstruction");
        helper.assertTrue(UpperInteraction.find(level, eye, closer.getLocation(), null) == null, "Exceeded reach");
        var entity = new EntityHitResult(FakePlayerFactory.getMinecraft(level), closer.getLocation());
        helper.assertTrue(UpperInteraction.find(level, eye, end, entity) == null, "Clicked through entity");
        level.setBlockAndUpdate(host.above(), Blocks.GLASS.defaultBlockState());
        helper.assertTrue(UpperInteraction.find(level, eye, end, null) == null, "Occupied upper cell");
        level.removeBlock(host.above(), false);
        level.setBlockAndUpdate(host, Blocks.SMOKER.defaultBlockState());
        helper.assertTrue(UpperInteraction.find(level, eye, end, null) == null, "Untagged host");
        helper.succeed();
    }
}
