package fr.modeminecraft.winter;

import fr.modeminecraft.ModeMinecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Serveur -> client : objectif en cours et intensité de l'hiver nucléaire. */
public record CampaignSyncPayload(CompoundTag data) implements CustomPacketPayload {
    public static final Type<CampaignSyncPayload> TYPE = new Type<>(ModeMinecraft.id("campaign_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CampaignSyncPayload> STREAM_CODEC =
            ByteBufCodecs.TRUSTED_COMPOUND_TAG.map(CampaignSyncPayload::new, CampaignSyncPayload::data).cast();

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CampaignSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> fr.modeminecraft.client.winter.WinterClient.receive(payload.data()));
    }
}
