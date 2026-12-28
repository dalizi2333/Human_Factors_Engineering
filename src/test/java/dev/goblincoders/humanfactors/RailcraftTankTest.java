package dev.goblincoders.humanfactors;

import dev.goblincoders.humanfactors.RailcraftTank.Kind;
import dev.goblincoders.humanfactors.RailcraftTank.Part;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RailcraftTankTest {
    private static final BlockPos CENTER = new BlockPos(-12, 180, 8);

    private static Map<BlockPos, Part> tank(int radius) {
        var shell = new HashMap<BlockPos, Part>();
        for (var p : BlockPos.betweenClosed(CENTER.offset(-radius, -1, -radius), CENTER.offset(radius, 2, radius))) {
            if (p.getY() == 179 || p.getY() == 182 || Math.abs(p.getX() + 12) == radius || Math.abs(p.getZ() - 8) == radius)
                shell.put(p.immutable(), new Part(Kind.WALL, new Object()));
        }
        return shell;
    }

    @Test
    void wallOnlyUsesNearestSideAtEyeLevel() {
        for (int radius : new int[]{1, 3}) {
            var shell = tank(radius);
            for (var side : Direction.Plane.HORIZONTAL) {
                var origin = Vec3.atCenterOf(CENTER.relative(side, radius + 2));
                var target = RailcraftTank.find(shell, origin);
                assertEquals(CENTER.relative(side, radius), target.surface());
                assertEquals(side, target.face());
                assertEquals(179, MachineTargets.feetForTarget(CENTER, target, origin).y);
            }
        }
    }

    @Test
    void valveBeatsCloserGaugeAndNearestValveWins() {
        var shell = tank(2);
        var origin = Vec3.atCenterOf(CENTER.north(4));
        shell.put(CENTER.north(2), new Part(Kind.GAUGE, new Object()));
        assertEquals(Direction.NORTH, RailcraftTank.find(shell, origin).face());
        shell.put(CENTER.south(2), new Part(Kind.VALVE, new Object()));
        assertEquals(Direction.SOUTH, RailcraftTank.find(shell, origin).face());
        var valve = CENTER.east(2).north();
        shell.put(valve, new Part(Kind.VALVE, new Object()));
        var target = RailcraftTank.find(Map.copyOf(shell), origin);
        assertEquals(Direction.EAST, target.face());
        assertEquals(valve, target.surface());
        shell.put(valve, new Part(Kind.VALVE, new Object()));
        assertNotEquals(target, RailcraftTank.find(shell, origin));
    }

    @Test
    void verticalPortsFaceOutwards() {
        var shell = tank(1);
        shell.put(CENTER.above(2), new Part(Kind.VALVE, new Object()));
        shell.put(CENTER.below(), new Part(Kind.VALVE, new Object()));
        assertEquals(Direction.UP, RailcraftTank.find(shell, Vec3.atCenterOf(CENTER.above(4))).face());
        assertEquals(Direction.DOWN, RailcraftTank.find(shell, Vec3.atCenterOf(CENTER.below(3))).face());
    }
}
