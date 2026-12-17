package com.gregtechceu.gtceu.api.mui.factory;

import brachy.modularui.factory.PosGuiData;
import com.gregtechceu.gtceu.api.machine.feature.IMuiMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

// Exercise the optional mixin against both GT 8 call shapes without loading GT in CI.
public class MachineUIFactory {
    public int opened;

    public void open(ServerPlayer player, IMuiMachine machine) {
        BlockPos pos = machine.position();
        recordOpen(new PosGuiData(player, pos));
    }

    public void open(Player player, BlockPos pos) {
        recordOpen(new PosGuiData(player, pos));
    }

    private void recordOpen(PosGuiData data) {
        opened++;
    }
}
