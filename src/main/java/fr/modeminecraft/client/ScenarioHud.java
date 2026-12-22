package fr.modeminecraft.client;

import fr.modeminecraft.scenario.Grade;
import fr.modeminecraft.scenario.ScenarioClientState;
import fr.modeminecraft.scenario.Side;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

/** HUD du scénario (côté droit) : grade et réputation, jusqu'à 3 objectifs épinglés avec distance de la cible. */
public final class ScenarioHud {
    private ScenarioHud() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Side side = ScenarioClientState.side;
        if (side == null || mc.options.hideGui || mc.player == null || mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen)) {
            return;
        }
        float k = MilClient.panelScale();
        g.pose().pushPose();
        g.pose().scale(k, k, 1);
        int w = (int) (g.guiWidth() / k), x = w - 6, y = 6;
        Grade grade = Grade.of(ScenarioClientState.reputation);
        Grade next = grade.next();
        Component head = Component.translatable(grade.key(side)).append(next == null ? Component.literal("  " + ScenarioClientState.reputation + " rép.")
                : Component.literal("  " + ScenarioClientState.reputation + " / " + next.reputation + " rép."));
        int hw = mc.font.width(head);
        g.fill(x - hw - 4, y - 2, x + 2, y + 10, 0x90000000);
        g.drawString(mc.font, head, x - hw, y, side == Side.US ? 0xFF8EB4FF : 0xFFFF8E8E);
        y += 14;
        // programme nucléaire ennemi, bombardier en vol, brouilleur portatif
        CompoundTag en = ScenarioClientState.missions.getCompound("Enemy");
        long since = mc.level == null ? 0 : Math.max(0, mc.level.getGameTime() - ScenarioClientState.syncedAt);
        if (en.getBoolean("Bomber")) {
            long left = Math.max(0, en.getLong("Left") - since) / 20;
            double dx = en.getInt("BX") + 0.5 - mc.player.getX(), dz = en.getInt("BZ") + 0.5 - mc.player.getZ();
            String[] dirs = {"S", "SO", "O", "NO", "N", "NE", "E", "SE"};
            String dir = dirs[Math.floorMod(Math.round((float) (Math.toDegrees(Math.atan2(-dx, dz)) / 45)), 8)];
            Component b = Component.translatable(en.getBoolean("Depart") ? "hud.modeminecraft.bomber.inbound" : "hud.modeminecraft.bomber.holding",
                    (int) Math.hypot(dx, dz), dir, left / 60, String.format("%02d", left % 60));
            int bw = mc.font.width(b);
            boolean blink = mc.level != null && mc.level.getGameTime() / 10 % 2 == 0;
            g.fill(x - bw - 4, y - 2, x + 2, y + 10, blink ? 0xC0600000 : 0x90000000);
            g.drawString(mc.font, b, x - bw, y, 0xFFFF5050);
            y += 14;
        } else if (en.contains("Progress")) {
            int pr = en.getInt("Progress");
            Component b = Component.translatable("hud.modeminecraft.enemy_program", pr);
            int bw = mc.font.width(b);
            g.fill(x - bw - 4, y - 2, x + 2, y + 10, 0x90000000);
            g.drawString(mc.font, b, x - bw, y, pr >= 75 ? 0xFFFF6040 : pr >= 50 ? 0xFFFFB040 : 0xFFC0C0C0);
            y += 14;
        }
        long jam = ScenarioClientState.missions.getLong("Jam") - since;
        if (jam > 0) {
            Component b = Component.translatable("hud.modeminecraft.jammer", jam / 20);
            int bw = mc.font.width(b);
            g.fill(x - bw - 4, y - 2, x + 2, y + 10, 0x90000000);
            g.drawString(mc.font, b, x - bw, y, 0xFF40E0FF);
            y += 14;
        }
        var list = ScenarioClientState.missions.getList("Active", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            if (!e.getBoolean("Pinned")) {
                continue;
            }
            Component t = MissionText.title(e), o = MissionText.objective(e);
            String where = MissionText.where(e);
            int bw = Math.max(mc.font.width(t), mc.font.width(o) + (where.isEmpty() ? 0 : mc.font.width(where) + 8));
            g.fill(x - bw - 4, y - 2, x + 2, y + 20, 0x90000000);
            g.drawString(mc.font, t, x - mc.font.width(t), y, 0xFFFFE080);
            g.drawString(mc.font, o, x - bw, y + 10, 0xFFD0D0D0);
            if (!where.isEmpty()) {
                g.drawString(mc.font, where, x - mc.font.width(where), y + 10, 0xFF80E0FF);
            }
            y += 26;
        }
        g.pose().popPose();
        guide(g, mc);
    }

    /** Flèche et distance vers le donneur de quête (haut de l'écran) : « ! » quête disponible, « ? » quête à rendre. */
    private static void guide(GuiGraphics g, Minecraft mc) {
        CompoundTag quest = ScenarioClientState.missions.getCompound("Quest");
        var pos = net.minecraft.nbt.NbtUtils.readBlockPos(quest, "Pos").orElse(null);
        if (pos == null || mc.level == null || mc.level.dimension() != net.minecraft.world.level.Level.OVERWORLD) {
            return;
        }
        double dx = pos.getX() + 0.5 - mc.player.getX(), dz = pos.getZ() + 0.5 - mc.player.getZ(), dy = pos.getY() - mc.player.getY();
        double dist = Math.hypot(dx, dz);
        if (dist < 4 && Math.abs(dy) < 3) {
            return;                                                    // arrivé : le marqueur au-dessus du PNJ suffit
        }
        float angle = net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getViewYRot(1f));
        int cx = g.guiWidth() / 2, cy = 30;
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(angle));      // 0° = droit devant (flèche vers le haut)
        for (int row = 0; row < 8; row++) {
            g.fill(-row - 2, -10 + row, row + 2, -9 + row, 0xFF202020);        // liseré
            g.fill(-row - 1, -9 + row, row + 1, -8 + row, 0xFFF0C020);
        }
        g.fill(-4, -2, 4, 9, 0xFF202020);
        g.fill(-3, -2, 3, 8, 0xFFF0C020);
        g.pose().popPose();
        Component who = Component.translatable("hud.modeminecraft.quest." + quest.getString("Who"));
        Component line = Component.literal(quest.getString("Mark") + "  ").append(who)
                .append(Component.literal("  " + (int) dist + " m" + (dy > 3 ? "  ▲" : dy < -3 ? "  ▼" : "")));
        int w = mc.font.width(line);
        g.fill(cx - w / 2 - 4, cy + 13, cx + w / 2 + 4, cy + 25, 0x90000000);
        g.drawString(mc.font, line, cx - w / 2, cy + 15, 0xFFFFE080);
    }
}
