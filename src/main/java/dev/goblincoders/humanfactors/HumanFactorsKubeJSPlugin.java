package dev.goblincoders.humanfactors;

import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventHandler;
import dev.latvian.mods.kubejs.event.EventJS;
import dev.latvian.mods.kubejs.script.ScriptType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.ModList;

import java.util.function.Consumer;

public final class HumanFactorsKubeJSPlugin extends KubeJSPlugin {
    private static final EventGroup EVENTS = EventGroup.of("MachineInteractionEvents");
    private static final EventHandler CONFIGURE = EVENTS.server("configure", () -> WorkFacesEvent.class);

    @Override
    public void init() {
        MinecraftForge.EVENT_BUS.addListener(this::onServerStopped);
    }

    private void onServerStopped(ServerStoppedEvent event) {
        WorkFaceRules.clear();
    }

    @Override
    public void registerEvents() {
        EVENTS.register();
    }

    @Override
    public void onServerReload() {
        WorkFacesEvent event = new WorkFacesEvent();
        CONFIGURE.post(ScriptType.SERVER, event, (ignored, listener, error) -> {
            event.failed = true;
            return error; // Let KubeJS report the script error with its source location.
        });
        if (!event.failed) {
            event.rules.publish();
        }
    }

    public static final class WorkFacesEvent extends EventJS {
        private final WorkFaceRules.Builder rules = new WorkFaceRules.Builder();
        private boolean failed;

        public void setOperationFaces(String blockPattern, String... faces) {
            rules.set(blockPattern, faces);
        }

        public void setFrontHeightOffsets(String blockPattern, double... offsets) {
            rules.setFrontHeightOffsets(blockPattern, offsets);
        }

        public void useGrindstone(String blockPattern) {
            rules.useGrindstone(blockPattern);
        }

        public void useClickedFace(String blockPattern) {
            rules.useClickedFace(blockPattern);
        }

        public void setMenuAccess(String menuHost, String... allowedClickedBlocks) {
            rules.setMenuAccess(menuHost, allowedClickedBlocks);
        }

        public void configureImmersiveEngineeringMultiblock(String host, Consumer<MekanismBoundingBlockRule> configure) {
            if (!ModList.get().isLoaded("immersiveengineering")) {
                ScriptType.SERVER.console.warn("configureImmersiveEngineeringMultiblock ignored for " + host
                        + ": Immersive Engineering is not loaded.");
                return;
            }
            MekanismBoundingBlockRule rule = new MekanismBoundingBlockRule();
            configure.accept(rule);
            rules.setIEPosition(host, rule.freeze(message -> ScriptType.SERVER.console.error(message)));
        }

        public void configureMekanismBoundingBlock(String host, Consumer<MekanismBoundingBlockRule> configure) {
            if (!ModList.get().isLoaded("mekanism")) {
                ScriptType.SERVER.console.warn("configureMekanismBoundingBlock ignored for " + host
                        + ": Mekanism is not loaded.");
                return;
            }
            MekanismBoundingBlockRule rule = new MekanismBoundingBlockRule();
            configure.accept(rule);
            rules.setMekanismPosition(host, rule.freeze(message -> ScriptType.SERVER.console.error(message)));
        }
    }
}
