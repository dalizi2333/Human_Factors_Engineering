package dev.goblincoders.humanfactors;

import dev.goblincoders.humanfactors.client.MachineApproachClient;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ApproachNetwork {
    private static final String VERSION = "4";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(HumanFactorsEngineering.MOD_ID, "approach"), () -> VERSION,
            VERSION::equals, VERSION::equals);

    static void register() {
        CHANNEL.messageBuilder(Begin.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((message, buffer) -> {
                    buffer.writeVarInt(message.id());
                    message.motion().encode(buffer);
                })
                .decoder(buffer -> new Begin(buffer.readVarInt(), ApproachMotion.decode(buffer)))
                .consumerMainThread((message, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> MachineApproachClient.begin(message.id(), message.motion())))
                .add();
        CHANNEL.messageBuilder(End.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((message, buffer) -> buffer.writeVarInt(message.id()))
                .decoder(buffer -> new End(buffer.readVarInt()))
                .consumerMainThread((message, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> MachineApproachClient.end(message.id())))
                .add();
        CHANNEL.messageBuilder(Arrival.class, 2, NetworkDirection.PLAY_TO_SERVER)
                .encoder((message, buffer) -> buffer.writeVarInt(message.id()))
                .decoder(buffer -> new Arrival(buffer.readVarInt()))
                .consumerMainThread((message, context) -> {
                    ServerPlayer player = context.get().getSender();
                    if (player != null) {
                        MachineApproach.arrived(player, message.id());
                    }
                })
                .add();
        CHANNEL.messageBuilder(Hold.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((message, buffer) -> buffer.writeVarInt(message.id()))
                .decoder(buffer -> new Hold(buffer.readVarInt()))
                .consumerMainThread((message, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> MachineApproachClient.hold(message.id())))
                .add();
    }

    static void begin(ServerPlayer player, int id, ApproachMotion motion) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Begin(id, motion));
    }

    static void hold(ServerPlayer player, int id) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Hold(id));
    }

    static void end(ServerPlayer player, int id) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new End(id));
    }

    public static void arrive(int id) {
        CHANNEL.sendToServer(new Arrival(id));
    }

    private record Begin(int id, ApproachMotion motion) {}
    private record Hold(int id) {}
    private record End(int id) {}
    private record Arrival(int id) {}
}
