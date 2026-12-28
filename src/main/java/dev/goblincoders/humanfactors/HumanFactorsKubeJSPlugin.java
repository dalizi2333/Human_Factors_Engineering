package dev.goblincoders.humanfactors;

import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventHandler;
import dev.latvian.mods.kubejs.event.EventJS;
import dev.latvian.mods.kubejs.script.ScriptType;
import net.minecraftforge.common.MinecraftForge;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.ModList;

import java.nio.file.Path;
import java.util.function.Consumer;

public final class HumanFactorsKubeJSPlugin extends KubeJSPlugin {
    private static final EventGroup EVENTS = EventGroup.of("MachineInteractionEvents");
    private static final EventHandler CONFIGURE = EVENTS.server("configure", () -> WorkFacesEvent.class);

    @Override
    public void init() {
        MinecraftForge.EVENT_BUS.addListener(this::onServerStopped);
        MinecraftForge.EVENT_BUS.addListener(this::registerCommands);
    }

    private void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hfe")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("reload").executes(context -> {
                    var source = context.getSource();
                    WorkFacesEvent next = new WorkFacesEvent();
                    int count;
                    try {
                        count = RuleScripts.load(Path.of("kubejs/server_scripts"), next, ScriptType.SERVER.console);
                    } catch (Exception error) {
                        LogUtils.getLogger().error("Could not reload HFE rules", error);
                        source.sendFailure(Component.translatable("message.human_factors_engineering.reload_failed",
                                String.valueOf(error.getMessage())));
                        return 0;
                    }
                    next.rules.publish();
                    source.sendSuccess(() -> Component.translatable("message.human_factors_engineering.reloaded", count), true);
                    return 1;
                })));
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

        public void configureForestryMultiblock(String host, Consumer<MekanismBoundingBlockRule> configure) {
            if (!host.startsWith("forestry:")) throw new IllegalArgumentException("Expected forestry: block ID");
            if (!ModList.get().isLoaded("forestry")) return;
            configurePanel(host, configure);
        }

        public void configureRailcraftMultiblock(String host, Consumer<MekanismBoundingBlockRule> configure) {
            if (!host.startsWith("railcraft:")) throw new IllegalArgumentException("Expected railcraft: block ID");
            if (!ModList.get().isLoaded("railcraft")) return;
            configurePanel(host, configure);
        }

        public void configureExtremeReactorsMultiblock(String host, Consumer<MekanismBoundingBlockRule> configure) {
            if (!host.startsWith("bigreactors:")) throw new IllegalArgumentException("Expected bigreactors: block ID");
            if (!ModList.get().isLoaded("bigreactors")) return;
            configurePanel(host, configure);
        }

        private void configurePanel(String host, Consumer<MekanismBoundingBlockRule> configure) {
            var rule = new MekanismBoundingBlockRule();
            configure.accept(rule);
            rules.setPanelPosition(host, rule.freeze(message -> ScriptType.SERVER.console.error(message)));
        }

        public void configureImmersiveEngineeringMultiblock(String host, Consumer<MekanismBoundingBlockRule> configure) {
            if (!ImmersiveEngineeringInteraction.available()) {
                ScriptType.SERVER.console.warn("configureImmersiveEngineeringMultiblock ignored for " + host
                        + ": neither Immersive Engineering nor Immersive Convergence is loaded.");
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
