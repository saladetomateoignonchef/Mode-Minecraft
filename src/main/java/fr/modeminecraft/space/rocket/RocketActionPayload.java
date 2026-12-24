package fr.modeminecraft.space.rocket;

import fr.modeminecraft.ModeMinecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Tableau de bord : action 0 = IGNITION. */
public record RocketActionPayload(int action) implements CustomPacketPayload {
    public static final Type<RocketActionPayload> TYPE = new Type<>(ModeMinecraft.id("rocket_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RocketActionPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(RocketActionPayload::new, RocketActionPayload::action).cast();

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RocketActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p && p.getVehicle() instanceof LunarRocketEntity rocket && payload.action() == 0) {
                rocket.ignite(p);
            }
        });
    }
}
