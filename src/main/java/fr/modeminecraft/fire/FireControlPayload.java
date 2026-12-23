package fr.modeminecraft.fire;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.FireVehicleEntity;
import fr.modeminecraft.registry.ModItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Commandes des pompiers envoyées par le client : stabilisateurs, gyrophares, mât, canon, sirène, jet et échelle. */
public record FireControlPayload(int action, int turn, int lift, int extend) implements CustomPacketPayload {
    public static final int STABILIZERS = 0, BEACONS = 1, MAST = 2, MONITOR = 3, SIREN = 4, JET = 5, LADDER = 6;
    public static final Type<FireControlPayload> TYPE = new Type<>(ModeMinecraft.id("fire_control"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FireControlPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FireControlPayload::action, ByteBufCodecs.VAR_INT, FireControlPayload::turn,
            ByteBufCodecs.VAR_INT, FireControlPayload::lift, ByteBufCodecs.VAR_INT, FireControlPayload::extend, FireControlPayload::new);

    public FireControlPayload(int action) {
        this(action, 0, 0, 0);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FireControlPayload m, IPayloadContext context) {
        context.enqueueWork(() -> {
            var player = context.player();
            if (m.action == JET) {
                for (InteractionHand hand : InteractionHand.values()) {
                    if (player.getItemInHand(hand).is(ModItems.FIRE_HOSE.get())) {
                        FireHoseItem.cycle(player, player.getItemInHand(hand));
                        return;
                    }
                }
            }
            if (!(player.getVehicle() instanceof FireVehicleEntity v)) {
                return;
            }
            boolean crew = v.getControllingPassenger() == player || v.inBasket(player);
            switch (m.action) {
                case STABILIZERS -> {
                    if (crew) v.toggleStabilizers(player);
                }
                case BEACONS -> v.toggleBeacons();
                case MAST -> v.toggleMast(player);
                case MONITOR -> v.toggleMonitor(player);
                case SIREN -> {
                    if (v.getControllingPassenger() == player) v.toggleSiren();
                }
                case LADDER -> {
                    if (crew) v.moveLadder(sign(m.turn), sign(m.lift), sign(m.extend));
                }
                default -> { }
            }
        });
    }

    private static int sign(int v) {
        return Integer.signum(v);
    }
}
