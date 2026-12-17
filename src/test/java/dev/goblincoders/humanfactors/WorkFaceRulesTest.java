package dev.goblincoders.humanfactors;

import dev.goblincoders.humanfactors.WorkFaceRules.OperationFace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WorkFaceRulesTest {
    @AfterEach
    void resetRules() {
        WorkFaceRules.clear();
    }

    @ParameterizedTest
    @ValueSource(strings = {"stonecutter", "anvil", "chipped_anvil", "damaged_anvil", "loom", "lectern", "grindstone"})
    void vanillaDefaultsRotateAndReturnAfterRemovingOverrides(String path) {
        var id = ResourceLocation.parse("minecraft:" + path);
        var builtin = WorkFaceRules.forBlock(id);
        for (Direction front : Direction.Plane.HORIZONTAL) {
            var expected = switch (path) {
                case "loom", "lectern" -> List.of(new OperationFace(Direction.UP, front));
                case "grindstone" -> List.of(new OperationFace(front), new OperationFace(Direction.UP),
                        new OperationFace(front.getOpposite()));
                default -> List.of(new OperationFace(Direction.UP));
            };
            assertEquals(expected, builtin.resolve(null, front), front::toString);
        }
        assertTrue(WorkFaceRules.forBlock(ResourceLocation.parse("example:" + path))
                .resolve(null, Direction.NORTH).isEmpty());

        var scripts = new WorkFaceRules.Builder();
        scripts.set(id.toString(), "down");
        scripts.publish();
        assertEquals(List.of(new OperationFace(Direction.DOWN)), WorkFaceRules.forBlock(id).resolve(null, Direction.NORTH));
        new WorkFaceRules.Builder().publish();
        assertEquals(builtin, WorkFaceRules.forBlock(id));
    }

    @Test
    void gtIoDefaultsToTopAndScriptsTakePrecedence() {
        var id = ResourceLocation.parse("gtceu:lv_input_bus");
        var top = List.of(new OperationFace(Direction.UP));
        for (Direction front : Direction.Plane.HORIZONTAL) {
            assertEquals(top, WorkFaceRules.forBlock(id, true).resolve(null, front));
            // Ordinary machines retain their native facing, even with a similar ID.
            assertTrue(WorkFaceRules.forBlock(id, false).resolve(null, front).isEmpty());
        }
        var scripts = new WorkFaceRules.Builder();
        scripts.set(id.toString(), "front");
        scripts.publish();
        assertEquals(List.of(new OperationFace(Direction.SOUTH)),
                WorkFaceRules.forBlock(id, true).resolve(null, Direction.SOUTH));
        WorkFaceRules.clear();
        assertEquals(top, WorkFaceRules.forBlock(id, true).resolve(null, Direction.SOUTH));
    }

    @Test
    void blastFurnaceFrontTopIsControllerSpecificAndRotatesWithTheMachine() {
        var furnace = ResourceLocation.parse("gtceu:electric_blast_furnace");
        var machine = ResourceLocation.parse("gtceu:lv_macerator");
        var bus = ResourceLocation.parse("gtceu:lv_input_bus");
        var rules = new WorkFaceRules.Builder();
        rules.set(furnace.toString(), "front_top");
        rules.publish();

        var pos = new BlockPos(0, 90, 0);
        var base = Vec3.atBottomCenterOf(pos);
        for (Direction front : Direction.Plane.HORIZONTAL) {
            var faces = WorkFaceRules.forBlock(furnace).resolve(null, front);
            assertEquals(List.of(new OperationFace(Direction.UP, front)), faces);
            var target = new MachineTargets.Target(faces.getFirst(), null, false, false, null);
            // Approaching from the side must still put the player in front of the controller.
            var origin = base.relative(front.getClockWise(), 3);
            assertEquals(base.relative(front, 1), MachineTargets.feetForTarget(pos, target, origin));
            assertEquals(base.add(0, 1, 0), target.aimPoint(pos));
            assertTrue(WorkFaceRules.forBlock(machine).resolve(null, front).isEmpty());
            assertEquals(List.of(new OperationFace(Direction.UP)), WorkFaceRules.forBlock(bus, true).resolve(null, front));
        }
        new WorkFaceRules.Builder().publish();
        assertFalse(WorkFaceRules.hasRule(furnace));
    }

    @Test
    void gtRedirectBlacklistIsScopedAndDoesNotChangeNativeAccess() {
        var furnace = ResourceLocation.parse("gtceu:electric_blast_furnace");
        var coil = ResourceLocation.parse("gtceu:cupronickel_coil_block");
        var bus = ResourceLocation.parse("gtceu:lv_input_bus");
        var rules = new WorkFaceRules.Builder();
        rules.setGtRedirectBlacklist(furnace.toString(), "gtceu:*_coil_block", bus.toString());
        assertFalse(WorkFaceRules.blocksGtRedirect(furnace, coil));
        rules.publish();
        assertTrue(WorkFaceRules.blocksGtRedirect(furnace, coil));
        assertTrue(WorkFaceRules.blocksGtRedirect(furnace, bus));
        assertFalse(WorkFaceRules.blocksGtRedirect(bus, coil));
        assertFalse(WorkFaceRules.blocksGtRedirect(furnace, ResourceLocation.parse("other:cupronickel_coil_block")));
        assertTrue(WorkFaceRules.allowsMenu(furnace, coil));
        assertTrue(WorkFaceRules.allowsMenu(bus, bus));
        assertThrows(IllegalArgumentException.class, () -> rules.setGtRedirectBlacklist("gtceu:bad", "invalid"));
        assertTrue(WorkFaceRules.blocksGtRedirect(furnace, coil));
        new WorkFaceRules.Builder().publish();
        assertFalse(WorkFaceRules.blocksGtRedirect(furnace, coil));
    }

    @Test
    void onlyPublishedRulesChangeMenuAccess() {
        var host = ResourceLocation.parse("example:machine");
        var port = ResourceLocation.parse("example:input_port");
        var casing = ResourceLocation.parse("example:casing");
        var current = new WorkFaceRules.Builder();
        current.setMenuAccess(host.toString(), "example:*_port");
        current.publish();
        assertTrue(WorkFaceRules.allowsMenu(host, port));
        assertFalse(WorkFaceRules.allowsMenu(host, casing));
        assertTrue(WorkFaceRules.allowsMenu(casing, casing));

        var failedReload = new WorkFaceRules.Builder();
        failedReload.setMenuAccess(host.toString(), "*:*");
        assertThrows(IllegalArgumentException.class, () -> failedReload.set(host.toString(), "front:NaN"));
        assertFalse(WorkFaceRules.allowsMenu(host, casing));
        WorkFaceRules.clear();
        assertTrue(WorkFaceRules.allowsMenu(host, casing));
    }
}
