package fr.modeminecraft.network;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.cargo.ForkliftEntity;
import fr.modeminecraft.entity.cargo.PilotCrane;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Commandes d'un engin de levage : latéral, avant / arrière, haut / bas (-1, 0, 1) et saisie / largage. */
public record CraneControlPayload(int x, int z, int y, boolean grab) implements CustomPacketPayload {
    public static final Type<CraneControlPayload> TYPE = new Type<>(ModeMinecraft.id("crane_control"));
    public static final StreamCodec<ByteBuf, CraneControlPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CraneControlPayload::x, ByteBufCodecs.VAR_INT, CraneControlPayload::z,
            ByteBufCodecs.VAR_INT, CraneControlPayload::y, ByteBufCodecs.BOOL, CraneControlPayload::grab, CraneControlPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CraneControlPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().getVehicle() instanceof PilotCrane crane && crane.operator() == context.player()) {
                crane.input(payload.x(), payload.z(), payload.y(), payload.grab());
            } else if (context.player().getVehicle() instanceof ForkliftEntity forklift && forklift.driver() == context.player()) {
                forklift.command(payload.y(), payload.grab());
            }
        });
    }
}
