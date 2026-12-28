package dev.goblincoders.humanfactors;

import java.util.HashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RailcraftOvenTest {
    @Test
    void everyBrickRoutesToTheNearestWindowAndRechecksTheShell() {
        var center = new BlockPos(-5, 181, 501);
        var bricks = new HashMap<BlockPos, RailcraftOven.Brick>();
        for (var pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            if (!pos.equals(center)) bricks.put(pos.immutable(), new RailcraftOven.Brick(false, new Object()));
        }
        for (var side : Direction.Plane.HORIZONTAL)
            bricks.put(center.relative(side), new RailcraftOven.Brick(true, new Object()));
        for (var side : Direction.Plane.HORIZONTAL) {
            var origin = Vec3.atCenterOf(center.relative(side, 4)).add(0.2, 4, -0.3);
            var window = center.relative(side);
            for (var clicked : bricks.keySet()) {
                var target = RailcraftOven.COKE.find(clicked, origin, bricks::get);
                assertNotNull(target);
                assertEquals(side, target.face());
                assertEquals(window, target.operationPos(clicked));
                var normal = Vec3.atLowerCornerOf(side.getNormal());
                assertEquals(Vec3.atCenterOf(window).add(normal.scale(0.5)), target.aimPoint(clicked));
                assertEquals(Vec3.atCenterOf(window).add(normal.scale(0.95)).subtract(0, 1.5, 0),
                        MachineTargets.feetForTarget(clicked, target, origin));
            }
        }
        var origin = Vec3.atCenterOf(center).add(3, 0, 3);
        var first = RailcraftOven.COKE.find(center.above(), origin, bricks::get);
        assertEquals(Direction.SOUTH, first.face());
        assertEquals(first, RailcraftOven.COKE.find(center.above(), origin, bricks::get));
        bricks.remove(center.west());
        assertNull(RailcraftOven.COKE.find(center.above(), origin, bricks::get));
        bricks.put(center.west(), new RailcraftOven.Brick(true, new Object()));
        assertNotEquals(first, RailcraftOven.COKE.find(center.above(), origin, bricks::get));
    }

    @Test
    void blastFurnaceUsesBottomWindowsAndStaysProneAtFloorHeight() {
        var base = new BlockPos(45, 180, 501);
        var bricks = new HashMap<BlockPos, RailcraftOven.Brick>();
        for (var pos : BlockPos.betweenClosed(base.offset(-1, 0, -1), base.offset(1, 3, 1))) {
            if (pos.equals(base.above()) || pos.equals(base.above(2))) continue;
            bricks.put(pos.immutable(), new RailcraftOven.Brick(false, new Object()));
        }
        for (var side : Direction.Plane.HORIZONTAL)
            bricks.put(base.relative(side), new RailcraftOven.Brick(true, new Object()));
        assertEquals(34, bricks.size());
        for (var side : Direction.Plane.HORIZONTAL) {
            var origin = Vec3.atCenterOf(base.relative(side, 3));
            var window = base.relative(side);
            var normal = Vec3.atLowerCornerOf(side.getNormal());
            for (var clicked : bricks.keySet()) {
                var target = RailcraftOven.BLAST.find(clicked, origin, bricks::get);
                assertNotNull(target);
                assertTrue(target.forceProne());
                assertEquals(side, target.face());
                assertEquals(window, target.operationPos(clicked));
                assertEquals(Vec3.atCenterOf(window).add(normal.scale(0.5)), target.aimPoint(clicked));
                assertEquals(Vec3.atBottomCenterOf(window).add(normal.scale(0.95)),
                        MachineTargets.feetForTarget(clicked, target, origin));
            }
        }
        bricks.remove(base.above(3));
        assertNull(RailcraftOven.BLAST.find(base, Vec3.ZERO, bricks::get));
    }
}
