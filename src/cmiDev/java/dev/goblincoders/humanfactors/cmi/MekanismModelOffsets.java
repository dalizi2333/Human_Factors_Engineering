package dev.goblincoders.humanfactors.cmi;

import dev.goblincoders.humanfactors.HumanFactorsEngineering;
import mekanism.client.ClientRegistration;
import mekanism.client.model.baked.ExtensionBakedModel;
import mekanism.client.render.lib.QuadTransformation;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = HumanFactorsEngineering.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MekanismModelOffsets {
    private MekanismModelOffsets() {}

    @SubscribeEvent
    public static void register(RegisterClientReloadListenersEvent event) {
        if (!ModList.get().isLoaded("mekanism")) return;

        // Forge can bake models before FMLClientSetupEvent. Seed the same offsets in Mekanism's
        // registry early. The addons replace each entry by ID when their normal setup runs.
        registerRaisedModel("mekanismgenerators:advanced_solar_generator");
        registerRaisedModel("mekmm:wireless_charging_station");
        registerRaisedModel("mekmm:basic_max_chemical_tank");
        registerRaisedModel("mekmm:advanced_max_chemical_tank");
        registerRaisedModel("mekmm:elite_max_chemical_tank");
        registerRaisedModel("mekmm:ultimate_max_chemical_tank");
        registerRaisedModel("mekmm:large_antiprotonic_nucleosynthesizer");
        registerRaisedModel("mekmm:large_chemical_infuser");
        registerRaisedModel("mekmm:large_gas_burning_generator");
        registerRaisedModel("mekmm:large_heat_generator");
        registerRaisedModel("mekmm:large_pigment_mixer");
        registerRaisedModel("mekmm:large_rotary_condensentrator");
        registerRaisedModel("mekmm:large_solar_neutron_activator");
    }

    private static void registerRaisedModel(String id) {
        var key = ResourceLocation.parse(id);
        if (!ForgeRegistries.ITEMS.containsKey(key)) return;
        var item = ForgeRegistries.ITEMS.getValue(key);
        ClientRegistration.addCustomModel(() -> item, (model, event) ->
                new ExtensionBakedModel.TransformedBakedModel<>(model, QuadTransformation.translate(0, 1, 0)));
    }
}
