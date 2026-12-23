package fr.modeminecraft.world.moon;

import fr.modeminecraft.ModeMinecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/** Empreintes et balises envoyées aux joueurs : tout l'état (reset) ou les nouvelles empreintes. */
public record MoonSyncPayload(boolean reset, List<BlockPos> beacons, List<MoonData.Print> prints) implements CustomPacketPayload {
    public static final Type<MoonSyncPayload> TYPE = new Type<>(ModeMinecraft.id("moon_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MoonSyncPayload> STREAM_CODEC =
            StreamCodec.of(MoonSyncPayload::write, MoonSyncPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, MoonSyncPayload p) {
        buf.writeBoolean(p.reset);
        buf.writeVarInt(p.beacons.size());
        p.beacons.forEach(buf::writeBlockPos);
        buf.writeVarInt(p.prints.size());
        for (MoonData.Print print : p.prints) {
            buf.writeFloat(print.x());
            buf.writeFloat(print.y());
            buf.writeFloat(print.z());
            buf.writeByte(print.yaw());
            buf.writeBoolean(print.left());
        }
    }

    private static MoonSyncPayload read(RegistryFriendlyByteBuf buf) {
        boolean reset = buf.readBoolean();
        List<BlockPos> beacons = new ArrayList<>();
        for (int i = buf.readVarInt(); i > 0; i--) {
            beacons.add(buf.readBlockPos());
        }
        List<MoonData.Print> prints = new ArrayList<>();
        for (int i = buf.readVarInt(); i > 0; i--) {
            prints.add(new MoonData.Print(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readByte(), buf.readBoolean()));
        }
        return new MoonSyncPayload(reset, beacons, prints);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MoonSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> fr.modeminecraft.client.space.MoonClient.receive(payload));
    }
}
