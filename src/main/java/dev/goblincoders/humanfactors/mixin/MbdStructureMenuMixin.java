package dev.goblincoders.humanfactors.mixin;

import com.lowdragmc.mbd2.api.machine.IMultiController;
import dev.goblincoders.humanfactors.MachineApproach;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.lowdragmc.mbd2.common.ForgeCommonEventListener", remap = false)
abstract class MbdStructureMenuMixin {
    // MBD2 already checked the tool, controller settings and clicked part. Keep its cancellable
    // open event intact and let the LDLib hook defer only the actual menu.
    @Redirect(method = "onRightClickBlock", at = @At(value = "INVOKE",
            target = "Lcom/lowdragmc/mbd2/common/machine/MBDMultiblockMachine;openUI(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/InteractionResult;"),
            require = 0)
    private static InteractionResult humanFactors$structureMenu(@Coerce Object machine, Player player,
                                                                PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || !event.getItemStack().isEmpty()) {
            return ((MachineApproach.MbdMenu) machine).openUI(player);
        }
        IMultiController controller = (IMultiController) machine;
        var state = controller.getMultiblockState();
        var pos = event.getPos();
        LongSet mask = state.getMatchContext().getOrDefault("openUIMask", LongSets.EMPTY_SET);
        // A rebuild may reuse the controller and state, but replaces the set of clickable positions.
        return MachineApproach.withBlockUse(player, event.getHitVec(),
                () -> state.world.hasChunkAt(pos) && controller.isFormed() && controller.isFormedValid()
                        && state.getController() == controller && controller.getMultiblockState() == state
                        && state.getMatchContext().getOrDefault("openUIMask", LongSets.EMPTY_SET) == mask
                        && mask.contains(pos.asLong()),
                () -> ((MachineApproach.MbdMenu) machine).openUI(player));
    }
}
