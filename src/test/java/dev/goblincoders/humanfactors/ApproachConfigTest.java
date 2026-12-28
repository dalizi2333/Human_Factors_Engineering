package dev.goblincoders.humanfactors;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ApproachConfigTest {
    @AfterEach
    void unloadConfig() {
        ApproachConfig.SPEC.acceptConfig(null);
    }

    @Test
    void referenceFileMatchesEveryForgeDefault() throws IOException {
        var defaults = CommentedConfig.inMemory();
        ApproachConfig.SPEC.correct(defaults);
        try (var reader = Files.newBufferedReader(Path.of("config/human_factors_engineering-common.toml"))) {
            var example = new TomlParser().parse(reader);
            assertEquals(defaults.valueMap(), example.valueMap());
            // Normalize translated comments after comparing the original values.
            ApproachConfig.SPEC.correct(example);
            ApproachConfig.SPEC.acceptConfig(net.neoforged.fml.config.MemoryConfig.of(example));
            assertFalse(ApproachConfig.excludesDoubleChests());
            assertFalse(ApproachConfig.excludesBlock(ResourceLocation.parse("minecraft:chest")));
            assertFalse(ApproachConfig.excludesBlock(ResourceLocation.parse("mekanism:boiler_casing")));
            assertFalse(ApproachConfig.excludesBlock(ResourceLocation.parse("mekanism:boiler_valve")));
        }
    }

    @Test
    void exclusionsUseWholeIdsAndSeparateLists() {
        var config = CommentedConfig.inMemory();
        ApproachConfig.SPEC.correct(config);
        config.set("machineApproach.excludedBlocks", List.of("example:*_pipe", "another:foo.bar"));
        config.set("machineApproach.excludedMultiblocks", List.of("example:frame"));
        config.set("machineApproach.excludedBlockEntities", List.of("example:machine"));
        config.set("machineApproach.excludedTerminals", List.of("ae2:terminal"));
        ApproachConfig.SPEC.acceptConfig(net.neoforged.fml.config.MemoryConfig.of(config));

        assertTrue(ApproachConfig.excludesBlock(ResourceLocation.parse("example:steel_pipe")));
        assertFalse(ApproachConfig.excludesBlock(ResourceLocation.parse("example:steel_pipe_cover")));
        assertFalse(ApproachConfig.excludesBlock(ResourceLocation.parse("another:foo_bar")));
        assertTrue(ApproachConfig.excludesBlock(ResourceLocation.parse("example:frame")));
        assertTrue(ApproachConfig.excludesBlockEntity(ResourceLocation.parse("example:machine")));
        assertFalse(ApproachConfig.excludesBlock(ResourceLocation.parse("example:machine")));
        assertTrue(ApproachConfig.excludesTerminal(ResourceLocation.parse("ae2:terminal")));
        assertFalse(ApproachConfig.excludesTerminal(ResourceLocation.parse("ae2:crafting_terminal")));
    }
}
