package fr.modeminecraft.network;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.crane.CraneEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Commandes de la grue : rotation, flèche, treuil (-1, 0, 1) et saisie / largage. */
public record CraneControlPayload(int rotate, int boom, int winch, boolean grab) implements CustomPacketPayload {
    public static final Type<CraneControlPayload> TYPE = new Type<>(ModeMinecraft.id("crane_control"));
    public static final StreamCodec<ByteBuf, CraneControlPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CraneControlPayload::rotate, ByteBufCodecs.VAR_INT, CraneControlPayload::boom,
            ByteBufCodecs.VAR_INT, CraneControlPayload::winch, ByteBufCodecs.BOOL, CraneControlPayload::grab, CraneControlPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CraneControlPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().getVehicle() instanceof CraneEntity crane && crane.operator() == context.player()) {
                crane.input(payload.rotate(), payload.boom(), payload.winch());
                if (payload.grab()) {
                    crane.toggleGrab(context.player());
                }
            }
        });
    }
}
