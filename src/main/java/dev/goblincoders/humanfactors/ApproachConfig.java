package dev.goblincoders.humanfactors;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

final class ApproachConfig {
    static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLOCKS;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLOCK_ENTITIES;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> TERMINALS;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> MULTIBLOCKS;
    private static final ForgeConfigSpec.BooleanValue DOUBLE_CHESTS;

    static {
        var builder = new ForgeConfigSpec.Builder();
        builder.push("machineApproach");
        BLOCKS = builder.comment("Block IDs excluded from approach. Use * to match any characters, for example create:*.")
                .defineListAllowEmpty("excludedBlocks", List.of(
                        "create*:*", "mbd2:fake_machine", "multiblocked*:*", "immersiveengineering:*multiblock*",
                        "*:*_pipe", "*:*_pipe_*", "*:pipe", "*:pipe_*", "*:pipez_*",
                        "pipez:*", "prettypipes:*", "*:*cable", "*:cable_duct", "*:*conduit*", "thermal_dynamics:*duct*",
                        "mekanism:*pressurized_tube", "mekanism:*mechanical_pipe", "mekanism:*logistical_transporter",
                        "mekanism:*thermodynamic_conductor", "mekanism:*universal_cable"), ApproachConfig::isPattern);
        BLOCK_ENTITIES = builder.comment("Block entity type IDs excluded from approach. Uses the same * wildcard.",
                        "Excluding the AE2 cable bus also excludes all mounted terminals.")
                .defineListAllowEmpty("excludedBlockEntities", List.of(
                        "create*:*", "mbd2:fake_machine", "multiblocked*:*", "immersiveengineering:*multiblock*",
                        "*:*_pipe", "*:pipe", "*:pipe_*", "*:*cable", "*:cable_duct", "*:*conduit*"), ApproachConfig::isPattern);
        TERMINALS = builder.comment("AE2 terminal part item IDs excluded from approach, for example ae2:terminal.")
                .defineListAllowEmpty("excludedTerminals", List.<String>of(), ApproachConfig::isPattern);
        MULTIBLOCKS = builder.comment("Multiblock machine and proxy block IDs excluded from approach.",
                        "Remove an individual ID when it is ready for a dedicated interaction position.",
                        "Exclusions on clicked blocks and menu hosts override all KubeJS rules.")
                .defineListAllowEmpty("excludedMultiblocks", List.of(
                        "mekanism:boiler_casing", "mekanism:boiler_valve",
                        "mekanism:thermal_evaporation_block", "mekanism:thermal_evaporation_valve",
                        "mekanism:superheating_element", "mekanism:pressure_disperser",
                        "mekanism:supercharged_coil", "mekanismgenerators:fission_fuel_assembly",
                        "mekanismgenerators:control_rod_assembly", "mekanismgenerators:fusion_reactor_frame",
                        "mekanismgenerators:fusion_reactor_port", "mekanismgenerators:laser_focus_matrix",
                        "mekanismgenerators:turbine_rotor", "mekanismgenerators:rotational_complex",
                        "mekanismgenerators:electromagnetic_coil", "mekanismgenerators:saturating_condenser",
                        "mekanismgenerators:superheating_element", "immersiveengineering:bottling_machine",
                        "immersiveengineering:bucket_wheel", "immersiveengineering:crusher",
                        "immersiveengineering:diesel_generator", "immersiveengineering:excavator",
                        "immersiveengineering:lightning_rod", "immersiveengineering:metal_press",
                        "immersiveengineering:sawmill", "immersiveengineering:silo",
                        "immersiveengineering:tank"), ApproachConfig::isPattern);
        DOUBLE_CHESTS = builder.comment("Exclude double chests while allowing single chests of the same block ID.")
                .define("excludeDoubleChests", false);
        builder.pop();
        SPEC = builder.build();
    }

    private ApproachConfig() {}

    static boolean excludesBlock(ResourceLocation id) {
        return matches(id, BLOCKS.get()) || matches(id, MULTIBLOCKS.get());
    }

    static boolean excludesBlockEntity(ResourceLocation id) {
        return matches(id, BLOCK_ENTITIES.get());
    }

    static boolean excludesTerminal(ResourceLocation id) {
        return matches(id, TERMINALS.get());
    }

    static boolean excludesDoubleChests() {
        return DOUBLE_CHESTS.get();
    }

    private static boolean isPattern(Object value) {
        return value instanceof String pattern && pattern.matches("[a-z0-9_.\\-*]+:[a-z0-9_./\\-*]+");
    }

    private static boolean matches(ResourceLocation id, List<? extends String> entries) {
        if (id == null) {
            return false;
        }
        String name = id.toString();
        for (String entry : entries) {
            if (name.matches(entry.replace(".", "\\.").replace("*", ".*"))) {
                return true;
            }
        }
        return false;
    }
}
