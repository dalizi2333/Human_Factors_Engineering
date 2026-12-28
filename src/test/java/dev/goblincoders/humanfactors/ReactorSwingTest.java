package dev.goblincoders.humanfactors;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReactorSwingTest {
    @Test
    void onlyExtremeReactorsControllersAndIo() {
        for (String path : new String[]{"basic_reactorcontroller", "reinforced_turbinecontroller",
                "energizercontroller", "fluidizercontroller", "reprocessorcontroller",
                "basic_reactorsolidaccessport", "reinforced_turbinefluidport_forge_active",
                "basic_reactorpowertapfe_passive", "fluidizerfluidinjector", "energizerchargingportfe"}) {
            assertTrue(ReactorSwing.isPanel(ResourceLocation.parse("bigreactors:" + path)), path);
        }
        assertFalse(ReactorSwing.isPanel(ResourceLocation.parse("bigreactors:basic_reactorcasing")));
        assertFalse(ReactorSwing.isPanel(ResourceLocation.parse("bigreactors:basic_reactorglass")));
        assertFalse(ReactorSwing.isPanel(ResourceLocation.parse("ae2:controller")));
        assertFalse(ReactorSwing.isPanel(ResourceLocation.parse("mekanism:induction_port")));
    }
}
