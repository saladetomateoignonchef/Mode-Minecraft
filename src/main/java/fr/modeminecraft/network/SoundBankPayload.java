package fr.modeminecraft.network;

import fr.modeminecraft.ModeMinecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Serveur -> client : un son à la position donnée ; « layered » = couches proche / moyenne / lointaine. */
public record SoundBankPayload(String bank, double x, double y, double z, float volume, float pitch, float range, int sourceId,
                               boolean layered) implements CustomPacketPayload {
    public static final Type<SoundBankPayload> TYPE = new Type<>(ModeMinecraft.id("sound_bank"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SoundBankPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeUtf(p.bank);
                buf.writeDouble(p.x);
                buf.writeDouble(p.y);
                buf.writeDouble(p.z);
                buf.writeFloat(p.volume);
                buf.writeFloat(p.pitch);
                buf.writeFloat(p.range);
                buf.writeInt(p.sourceId);
                buf.writeBoolean(p.layered);
            },
            buf -> new SoundBankPayload(buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat(), buf.readInt(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SoundBankPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> fr.modeminecraft.client.audio.SoundRouter.play(payload));
    }
}
