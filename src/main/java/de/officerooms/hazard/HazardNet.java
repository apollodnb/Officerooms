package de.officerooms.hazard;

import de.officerooms.core.OfficeRoomsIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** 0.17.0: the mod's network channel. One message: the current hazard event state, sent to all players. */
public final class HazardNet {

    private static final String VERSION = "2";

    static <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<T> ptype(String name) {
        return new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, name));
    }

    private HazardNet() {
    }

    public record Sync(int phase, int secondsLeft, int[] box, String name) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
        public static final Type<Sync> TYPE = ptype("sync");
        static final net.minecraft.network.codec.StreamCodec<FriendlyByteBuf, Sync> CODEC =
                net.minecraft.network.protocol.common.custom.CustomPacketPayload.codec(Sync::encode, Sync::decode);

        @Override
        public Type<Sync> type() {
            return TYPE;
        }

        void encode(FriendlyByteBuf b) {
            b.writeVarInt(phase);
            b.writeVarInt(secondsLeft);
            b.writeVarIntArray(box);
            b.writeUtf(name, 64);
        }

        static Sync decode(FriendlyByteBuf b) {
            return new Sync(b.readVarInt(), b.readVarInt(), b.readVarIntArray(6), b.readUtf(64));
        }

        void handle(net.neoforged.neoforge.network.handling.IPayloadContext ctx) {
            HazardState.CLIENT.set(phase, secondsLeft, box, name);
        }
    }

    /** 0.19.0: camera shake (Underside quakes). */
    public record Quake(int ticks, float strength) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
        public static final Type<Quake> TYPE = ptype("quake");
        static final net.minecraft.network.codec.StreamCodec<FriendlyByteBuf, Quake> CODEC =
                net.minecraft.network.protocol.common.custom.CustomPacketPayload.codec(Quake::encode, Quake::decode);

        @Override
        public Type<Quake> type() {
            return TYPE;
        }

        void encode(FriendlyByteBuf b) {
            b.writeVarInt(ticks);
            b.writeFloat(strength);
        }

        static Quake decode(FriendlyByteBuf b) {
            return new Quake(b.readVarInt(), b.readFloat());
        }

        void handle(net.neoforged.neoforge.network.handling.IPayloadContext ctx) {
            de.officerooms.underside.UndersideClientState.quake(ticks, strength);
        }
    }

    /** 0.22.0: blackout state. */
    public record Blackout(int phase, int secondsLeft, int[] box, String name, int fuseFloor) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
        public static final Type<Blackout> TYPE = ptype("blackout");
        static final net.minecraft.network.codec.StreamCodec<FriendlyByteBuf, Blackout> CODEC =
                net.minecraft.network.protocol.common.custom.CustomPacketPayload.codec(Blackout::encode, Blackout::decode);

        @Override
        public Type<Blackout> type() {
            return TYPE;
        }

        void encode(FriendlyByteBuf b) {
            b.writeVarInt(phase);
            b.writeVarInt(secondsLeft);
            b.writeVarIntArray(box);
            b.writeUtf(name);
            b.writeVarInt(fuseFloor);
        }

        static Blackout decode(FriendlyByteBuf b) {
            return new Blackout(b.readVarInt(), b.readVarInt(), b.readVarIntArray(), b.readUtf(), b.readVarInt());
        }

        void handle(net.neoforged.neoforge.network.handling.IPayloadContext ctx) {
            BlackoutState.CLIENT.set(phase, secondsLeft, box.length == 6 ? box : new int[6], name, fuseFloor);
        }
    }

    /** 0.26.0: open the elevator floor panel. */
    public record ElevatorPanel(net.minecraft.core.BlockPos plate, int storey, int maxStorey) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
        public static final Type<ElevatorPanel> TYPE = ptype("elevator_panel");
        static final net.minecraft.network.codec.StreamCodec<FriendlyByteBuf, ElevatorPanel> CODEC =
                net.minecraft.network.protocol.common.custom.CustomPacketPayload.codec(ElevatorPanel::encode, ElevatorPanel::decode);

        @Override
        public Type<ElevatorPanel> type() {
            return TYPE;
        }

        void encode(FriendlyByteBuf b) {
            b.writeBlockPos(plate);
            b.writeVarInt(storey);
            b.writeVarInt(maxStorey);
        }

        static ElevatorPanel decode(FriendlyByteBuf b) {
            return new ElevatorPanel(b.readBlockPos(), b.readVarInt(), b.readVarInt());
        }

        void handle(net.neoforged.neoforge.network.handling.IPayloadContext ctx) {
            de.officerooms.client.ElevatorPanelScreen.open(plate, storey, maxStorey);
        }
    }

    /** 0.26.0: floor typed into the elevator panel. */
    public record ElevatorCall(net.minecraft.core.BlockPos plate, int floor) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
        public static final Type<ElevatorCall> TYPE = ptype("elevator_call");
        static final net.minecraft.network.codec.StreamCodec<FriendlyByteBuf, ElevatorCall> CODEC =
                net.minecraft.network.protocol.common.custom.CustomPacketPayload.codec(ElevatorCall::encode, ElevatorCall::decode);

        @Override
        public Type<ElevatorCall> type() {
            return TYPE;
        }

        void encode(FriendlyByteBuf b) {
            b.writeBlockPos(plate);
            b.writeVarInt(floor);
        }

        static ElevatorCall decode(FriendlyByteBuf b) {
            return new ElevatorCall(b.readBlockPos(), b.readVarInt());
        }

        void handle(net.neoforged.neoforge.network.handling.IPayloadContext ctx) {
            ServerPlayer sp = ctx.player() instanceof ServerPlayer p ? p : null;
            if (sp != null) {
                de.officerooms.world.ElevatorRides.call(sp, plate, floor);
            }
        }
    }

    public static void register(net.neoforged.bus.api.IEventBus modBus) {
        modBus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar(VERSION);
            r.playToClient(Sync.TYPE, Sync.CODEC, Sync::handle);
            r.playToClient(Quake.TYPE, Quake.CODEC, Quake::handle);
            r.playToClient(Blackout.TYPE, Blackout.CODEC, Blackout::handle);
            r.playToClient(ElevatorPanel.TYPE, ElevatorPanel.CODEC, ElevatorPanel::handle);
            r.playToServer(ElevatorCall.TYPE, ElevatorCall.CODEC, ElevatorCall::handle);
        });
    }

    public static void toAll(net.minecraft.network.protocol.common.custom.CustomPacketPayload m) {
        net.neoforged.neoforge.network.PacketDistributor.sendToAllPlayers(m);
    }

    public static void toPlayer(ServerPlayer p, net.minecraft.network.protocol.common.custom.CustomPacketPayload m) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, m);
    }

    public static void toServer(net.minecraft.network.protocol.common.custom.CustomPacketPayload m) {
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(m);
    }

    public static void sendAll(Sync s) {
        toAll(s);
    }

    public static void send(ServerPlayer p, Sync s) {
        toPlayer(p, s);
    }
}
