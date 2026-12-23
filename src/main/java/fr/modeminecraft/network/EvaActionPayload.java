package fr.modeminecraft.network;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.registry.ModDataComponents;
import fr.modeminecraft.registry.ModSounds;
import fr.modeminecraft.space.EvaSuitItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Casque EVA : action 0 = relever / abaisser la visière dorée, 1 = lampes. */
public record EvaActionPayload(int action) implements CustomPacketPayload {
    public static final Type<EvaActionPayload> TYPE = new Type<>(ModeMinecraft.id("eva_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EvaActionPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(EvaActionPayload::new, EvaActionPayload::action).cast();

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(EvaActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            var player = context.player();
            var helmet = player.getItemBySlot(EquipmentSlot.HEAD);
            if (!(helmet.getItem() instanceof EvaSuitItem)) {
                return;
            }
            if (payload.action() == 0) {
                long now = player.level().getGameTime();
                if (now - helmet.getOrDefault(ModDataComponents.HELMET_MODULE_TIME.get(), -100L) < 8) {
                    return;
                }
                boolean raised = !helmet.getOrDefault(ModDataComponents.HELMET_MODULE.get(), false);
                helmet.set(ModDataComponents.HELMET_MODULE.get(), raised);
                helmet.set(ModDataComponents.HELMET_MODULE_TIME.get(), now);
                player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), ModSounds.EVA_VISOR.get(),
                        SoundSource.PLAYERS, 0.9f, raised ? 1.1f : 0.95f);
            } else {
                boolean on = !helmet.getOrDefault(ModDataComponents.EVA_LAMP.get(), false);
                helmet.set(ModDataComponents.EVA_LAMP.get(), on);
                player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), ModSounds.FLASHLIGHT_CLICK.get(),
                        SoundSource.PLAYERS, 0.8f, on ? 1.0f : 0.85f);
            }
        });
    }
}
