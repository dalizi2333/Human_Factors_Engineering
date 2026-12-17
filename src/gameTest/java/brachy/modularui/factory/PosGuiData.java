package brachy.modularui.factory;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

public record PosGuiData(Player player, BlockPos position) {}
