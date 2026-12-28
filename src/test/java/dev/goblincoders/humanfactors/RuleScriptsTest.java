package dev.goblincoders.humanfactors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

public class RuleScriptsTest {
    public static class Probe {
        String face;
        int machines;

        public void setMenuAccess(String host, String... blocks) { }
        public void useClickedFace(String id) { }
        public void setFrontHeightOffsets(String id, double... offsets) { }
        public void setGtRedirectBlacklist(String host, String... parts) { }

        public void configureMekanismBoundingBlock(String id, Consumer<MekanismBoundingBlockRule> callback) {
            callback.accept(new MekanismBoundingBlockRule());
            machines++;
        }

        public void configureForestryMultiblock(String id, Consumer<MekanismBoundingBlockRule> callback) {
            callback.accept(new MekanismBoundingBlockRule());
            machines++;
        }

        public void configureRailcraftMultiblock(String id, Consumer<MekanismBoundingBlockRule> callback) {
            callback.accept(new MekanismBoundingBlockRule());
            machines++;
        }

        public void configureExtremeReactorsMultiblock(String id, Consumer<MekanismBoundingBlockRule> callback) {
            callback.accept(new MekanismBoundingBlockRule());
            machines++;
        }

        public void configureImmersiveEngineeringMultiblock(String id, Consumer<MekanismBoundingBlockRule> callback) {
            callback.accept(new MekanismBoundingBlockRule());
            machines++;
        }


        public void setOperationFaces(String id, String... faces) {
            face = faces[0];
        }
    }

    @Test
    void evaluatesReferenceRulesWithRhino() throws IOException {
        Probe probe = new Probe();
        assertTrue(RuleScripts.load(Path.of("kubejs/server_scripts"), probe, probe) > 0);
        assertNotNull(probe.face);
        assertTrue(probe.machines > 0);
    }

    @Test
    void readsFreshFilesWithoutRunningPackEvents(@TempDir Path scripts) throws IOException {
        Path file = Files.createDirectory(scripts.resolve("human_factors_engineering")).resolve("test.js");
        Files.writeString(scripts.resolve("pack.js"), "throw Error('pack script executed')");
        String source = """
                MachineInteractionEvents.configure(e => e.setOperationFaces('test:table', face))
                const face = 'front'
                ServerEvents.tags('block', e => { throw Error('tag callback executed') })
                """;
        Probe probe = new Probe();
        Files.writeString(file, source);
        assertEquals(1, RuleScripts.load(scripts, probe, probe));
        assertEquals("front", probe.face);
        Files.writeString(file, source.replace("front", "front_top"));
        RuleScripts.load(scripts, probe, probe);
        assertEquals("front_top", probe.face);
        Files.writeString(file, "MachineInteractionEvents.configure(e => missing())");
        assertThrows(IOException.class, () -> RuleScripts.load(scripts, probe, probe));
        Files.delete(file);
        assertEquals(0, RuleScripts.load(scripts, probe, probe));
        Files.writeString(scripts.resolve("external.js"), source);
        assertThrows(IOException.class, () -> RuleScripts.load(scripts, probe, probe));
    }
}
