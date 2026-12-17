package dev.goblincoders.humanfactors;

import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.bus.api.IEventBus;

@Mod(HumanFactorsEngineering.MOD_ID)
public final class HumanFactorsEngineering {
    public static final String MOD_ID = "human_factors_engineering";

    public HumanFactorsEngineering(ModContainer context, IEventBus bus) {
        context.registerConfig(ModConfig.Type.COMMON, ApproachConfig.SPEC);
        bus.addListener(ApproachNetwork::register);
    }
}
