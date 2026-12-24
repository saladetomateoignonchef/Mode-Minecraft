package fr.modeminecraft.lab;

import fr.modeminecraft.ModeMinecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> serveur : un bouton de l'écran d'un appareil. */
public record LabActionPayload(BlockPos pos, String kind, String action) implements CustomPacketPayload {
    public static final Type<LabActionPayload> TYPE = new Type<>(ModeMinecraft.id("lab_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LabActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, LabActionPayload::pos, ByteBufCodecs.stringUtf8(32), LabActionPayload::kind,
            ByteBufCodecs.stringUtf8(64), LabActionPayload::action, LabActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LabActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                LabScreens.action(player, payload.pos(), payload.kind(), payload.action());
            }
        });
    }
}
