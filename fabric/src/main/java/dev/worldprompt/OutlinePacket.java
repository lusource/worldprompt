package dev.worldprompt;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** The empty job key denotes the current selection. Only the owner gets its corners. */
record OutlinePacket(Identifier dimension, String job, BlockPos a, BlockPos b) implements CustomPacketPayload {
    static final Type<OutlinePacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("worldprompt", "outline_v1"));
    @Override public Type<OutlinePacket> type() { return TYPE; }

    void write(FriendlyByteBuf buf) {
        buf.writeIdentifier(dimension);
        buf.writeUtf(job, 64);
        buf.writeNullable(a, (out, pos) -> out.writeBlockPos(pos));
        buf.writeNullable(b, (out, pos) -> out.writeBlockPos(pos));
    }

    static OutlinePacket read(FriendlyByteBuf buf) {
        return new OutlinePacket(buf.readIdentifier(), buf.readUtf(64),
                buf.readNullable(in -> in.readBlockPos()), buf.readNullable(in -> in.readBlockPos()));
    }

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE,
                CustomPacketPayload.codec(OutlinePacket::write, OutlinePacket::read));
        Feedback.outline = (player, selection, job) -> {
            if (!ServerPlayNetworking.canSend(player, TYPE)) return false;
            ServerPlayNetworking.send(player, new OutlinePacket(selection.dimension().identifier(),
                    job, selection.a(), selection.b()));
            return true;
        };
    }
}
