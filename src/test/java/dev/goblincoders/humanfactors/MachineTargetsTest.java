package dev.goblincoders.humanfactors;

import dev.goblincoders.humanfactors.WorkFaceRules.OperationFace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MachineTargetsTest {
    private static final BlockPos POS = new BlockPos(-13, 64, 8);
    private static final Vec3 BASE = Vec3.atBottomCenterOf(POS);

    @Test
    void ordinaryTopUsesEightApproachesAndTheCenter() {
        var top = new MachineTargets.Target(new OperationFace(Direction.UP), null, false, false, null);
        assertEquals(BASE.add(0, 1, 0), top.aimPoint(POS));
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                Vec3 origin = BASE.add(3 * x + 0.1, 1, 3 * z - 0.1);
                assertEquals(BASE.add(x, 0, z), MachineTargets.feetForTarget(POS, top, origin), origin::toString);
            }
        }
    }

    @ParameterizedTest
    @EnumSource(AttachFace.class)
    void grindstoneRedirectsInvalidHitsToNearestAllowedFace(AttachFace mount) {
        var rule = WorkFaceRules.forBlock(ResourceLocation.parse("minecraft:grindstone"));
        for (Direction front : Direction.Plane.HORIZONTAL) {
            var back = front.getOpposite();
            var faces = MachineTargets.grindstoneFaces(mount, front, rule.resolve(null, front));
            var expected = switch (mount) {
                case FLOOR -> List.of(new OperationFace(front), new OperationFace(Direction.UP), new OperationFace(back));
                case WALL -> List.of(new OperationFace(front), new OperationFace(Direction.UP, front));
                case CEILING -> List.of(new OperationFace(front), new OperationFace(back));
            };
            assertEquals(expected, faces, front::toString);

            // Stand behind the wheel. Valid clicks take priority over the closest station.
            var origin = Vec3.atBottomCenterOf(POS.relative(back).below());
            for (Direction side : Direction.values()) {
                var hit = new BlockHitResult(Vec3.atCenterOf(POS), side, POS, false);
                var selected = MachineTargets.selectFace(faces, MachineTargets.grindstoneHit(hit, front), origin, null);
                var nearest = mount == AttachFace.WALL ? front : back;
                var wanted = expected.stream().filter(face -> face.face() == side).findFirst()
                        .orElse(new OperationFace(nearest));
                assertEquals(wanted, selected, () -> "front=" + front + ", hit=" + side);
            }
        }
    }

    @Test
    void bothGrindstonePostsCountAsSideHitsOnlyBeyondTheWheel() {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            for (Direction post : List.of(front.getClockWise(), front.getCounterClockWise())) {
                Vec3 axis = Vec3.atLowerCornerOf(post.getNormal());
                var wheel = new BlockHitResult(Vec3.atCenterOf(POS).add(axis.scale(4.0 / 16)), Direction.UP, POS, false);
                var support = new BlockHitResult(Vec3.atCenterOf(POS).add(axis.scale(5.0 / 16)), Direction.UP, POS, false);
                assertEquals(Direction.UP, MachineTargets.grindstoneHit(wheel, front).getDirection());
                assertEquals(post, MachineTargets.grindstoneHit(support, front).getDirection());
            }
        }
    }
}
