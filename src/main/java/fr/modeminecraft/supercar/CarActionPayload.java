package fr.modeminecraft.supercar;

import fr.modeminecraft.ModeMinecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Commandes au volant : démarrage, phares, clignotants, mode, klaxon, capote, antipatinage, surboost. */
public record CarActionPayload(int action) implements CustomPacketPayload {
    public static final int ENGINE = 0, LIGHTS = 1, LEFT = 2, RIGHT = 3, HAZARD = 4, MODE = 5, HORN = 6, ROOF = 7, ESP = 8, BOOST = 9;

    public static final Type<CarActionPayload> TYPE = new Type<>(ModeMinecraft.id("car_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CarActionPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(CarActionPayload::new, CarActionPayload::action).cast();

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CarActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().getVehicle() instanceof SupercarEntity car && car.getControllingPassenger() == context.player()) {
                car.action(payload.action(), context.player());
            }
        });
    }
}
