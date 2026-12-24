package fr.modeminecraft.lab;

import fr.modeminecraft.ModeMinecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/** Serveur -> client : contenu de l'écran d'un appareil du laboratoire (lignes et boutons). */
public record LabScreenPayload(BlockPos pos, String kind, Component title, List<Component> lines, List<Button> buttons)
        implements CustomPacketPayload {
    public record Button(String id, Component label) {
        static final StreamCodec<RegistryFriendlyByteBuf, Button> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Button::id, ComponentSerialization.TRUSTED_STREAM_CODEC, Button::label, Button::new);
    }

    public static final Type<LabScreenPayload> TYPE = new Type<>(ModeMinecraft.id("lab_screen"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LabScreenPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, LabScreenPayload::pos, ByteBufCodecs.STRING_UTF8, LabScreenPayload::kind,
            ComponentSerialization.TRUSTED_STREAM_CODEC, LabScreenPayload::title,
            ComponentSerialization.TRUSTED_STREAM_CODEC.apply(ByteBufCodecs.list()), LabScreenPayload::lines,
            Button.CODEC.apply(ByteBufCodecs.list()), LabScreenPayload::buttons, LabScreenPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LabScreenPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> fr.modeminecraft.client.screen.LabScreen.open(payload));
    }
}
