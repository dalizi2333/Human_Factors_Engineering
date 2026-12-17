package dev.goblincoders.humanfactors;

import dev.goblincoders.humanfactors.client.MachineApproachClient;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ApproachNetwork {
    static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("5");
        registrar.playToClient(Begin.TYPE, StreamCodec.of((buffer, message) -> {
            buffer.writeVarInt(message.id());
            message.motion().encode(buffer);
        }, buffer -> new Begin(buffer.readVarInt(), ApproachMotion.decode(buffer))),
                (message, context) -> MachineApproachClient.begin(message.id(), message.motion()));
        registrar.playToClient(End.TYPE, StreamCodec.of((buffer, message) -> buffer.writeVarInt(message.id()),
                buffer -> new End(buffer.readVarInt())),
                (message, context) -> MachineApproachClient.end(message.id()));
        registrar.playToClient(Hold.TYPE, StreamCodec.of((buffer, message) -> buffer.writeVarInt(message.id()),
                buffer -> new Hold(buffer.readVarInt())),
                (message, context) -> MachineApproachClient.hold(message.id()));
        registrar.playToServer(Arrival.TYPE, StreamCodec.of((buffer, message) -> buffer.writeVarInt(message.id()),
                buffer -> new Arrival(buffer.readVarInt())),
                (message, context) -> MachineApproach.arrived((ServerPlayer) context.player(), message.id()));
    }

    static void begin(ServerPlayer player, int id, ApproachMotion motion) {
        PacketDistributor.sendToPlayer(player, new Begin(id, motion));
    }

    static void hold(ServerPlayer player, int id) {
        PacketDistributor.sendToPlayer(player, new Hold(id));
    }

    static void end(ServerPlayer player, int id) {
        PacketDistributor.sendToPlayer(player, new End(id));
    }

    public static void arrive(int id) {
        PacketDistributor.sendToServer(new Arrival(id));
    }

    private record Begin(int id, ApproachMotion motion) implements CustomPacketPayload {
        static final Type<Begin> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
                HumanFactorsEngineering.MOD_ID, "begin"));

        @Override public Type<Begin> type() { return TYPE; }
    }
    private record Hold(int id) implements CustomPacketPayload {
        static final Type<Hold> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
                HumanFactorsEngineering.MOD_ID, "hold"));

        @Override public Type<Hold> type() { return TYPE; }
    }
    private record End(int id) implements CustomPacketPayload {
        static final Type<End> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
                HumanFactorsEngineering.MOD_ID, "end"));

        @Override public Type<End> type() { return TYPE; }
    }
    private record Arrival(int id) implements CustomPacketPayload {
        static final Type<Arrival> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
                HumanFactorsEngineering.MOD_ID, "arrival"));

        @Override public Type<Arrival> type() { return TYPE; }
    }
}
