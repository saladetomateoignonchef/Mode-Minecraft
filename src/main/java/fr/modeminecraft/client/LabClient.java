package fr.modeminecraft.client;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.lab.LabBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** Ambiance bleu nuit sous l'éclairage UV du laboratoire. */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class LabClient {
    private LabClient() {}

    private static boolean underUv;

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            underUv = false;
            return;
        }
        if (mc.player.tickCount % 10 != 0) {
            return;
        }
        underUv = false;
        BlockPos eye = BlockPos.containing(mc.player.getEyePosition());
        for (BlockPos p : BlockPos.betweenClosed(eye.offset(-2, 1, -2), eye.offset(2, 6, 2))) {
            BlockState s = mc.level.getBlockState(p);
            if (s.getBlock() instanceof LabBlocks.CeilingLight) {
                underUv = s.getValue(LabBlocks.LIGHT) == LabBlocks.LightMode.UV;
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Pre event) {
        if (underUv) {
            var g = event.getGuiGraphics();
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0x422A1FE0);
        }
    }
}
