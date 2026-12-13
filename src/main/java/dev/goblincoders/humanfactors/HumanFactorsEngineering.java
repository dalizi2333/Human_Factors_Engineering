package dev.goblincoders.humanfactors;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(HumanFactorsEngineering.MOD_ID)
public final class HumanFactorsEngineering {
    public static final String MOD_ID = "human_factors_engineering";

    public HumanFactorsEngineering(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.COMMON, ApproachConfig.SPEC);
        ApproachNetwork.register();
    }
}
