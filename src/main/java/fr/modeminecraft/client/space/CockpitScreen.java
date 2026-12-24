package fr.modeminecraft.client.space;

import fr.modeminecraft.registry.ModSounds;
import fr.modeminecraft.space.rocket.LunarRocketEntity;
import fr.modeminecraft.space.rocket.RocketActionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tableau de bord : quatre interrupteurs de la check-list, un capot de sécurité puis le bouton rouge IGNITION. */
public class CockpitScreen extends Screen {
    private static final String[] ROWS = {"o2", "pressure", "fuel", "engines"};
    private static final boolean[] SWITCHES = new boolean[4];
    private static boolean cover;

    private final LunarRocketEntity rocket;

    public CockpitScreen(LunarRocketEntity rocket) {
        super(Component.translatable("screen.modeminecraft.rocket.title"));
        this.rocket = rocket;
    }

    static boolean switched(int i) {
        return SWITCHES[i];
    }

    static void reset() {
        java.util.Arrays.fill(SWITCHES, false);
        cover = false;
    }

    private int left() {
        return width / 2 - 130;
    }

    private int top() {
        return height / 2 - 90;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = left(), y = top();
        g.fill(x, y, x + 260, y + 180, 0xF0181C22);
        g.renderOutline(x, y, 260, 180, 0xFF6A7682);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = left(), y = top();
        g.drawCenteredString(font, title, width / 2, y + 8, 0xFFE8F0F8);
        for (int i = 0; i < 4; i++) {
            int ry = y + 28 + i * 24;
            boolean on = SWITCHES[i];
            g.fill(x + 14, ry, x + 44, ry + 16, 0xFF2A323A);
            g.fill(on ? x + 30 : x + 16, ry + 2, on ? x + 42 : x + 28, ry + 14, on ? 0xFF38E060 : 0xFF8A929A);
            g.drawString(font, Component.translatable("screen.modeminecraft.rocket." + ROWS[i]), x + 52, ry + 4, on ? 0xFFE8F0F8 : 0xFFA0A8B0);
        }
        // bouton d'allumage sous son capot
        boolean ready = SWITCHES[0] && SWITCHES[1] && SWITCHES[2] && SWITCHES[3];
        int bx = x + 180, by = y + 40;
        g.fill(bx - 6, by - 6, bx + 66, by + 66, 0xFFE8BA28);
        g.fill(bx - 2, by - 2, bx + 62, by + 62, 0xFF20242A);
        g.fill(bx + 6, by + 6, bx + 54, by + 54, ready && cover ? 0xFFE02418 : 0xFF70201A);
        g.drawCenteredString(font, Component.translatable("screen.modeminecraft.rocket.ignition"), bx + 30, by + 26, 0xFFFFFFFF);
        if (!cover) {
            g.fill(bx + 2, by + 2, bx + 58, by + 58, 0x90D03028);
            g.drawCenteredString(font, Component.translatable("screen.modeminecraft.rocket.cover"), bx + 30, by + 72, 0xFFFFD040);
        }
        g.drawString(font, Component.translatable("hud.modeminecraft.rocket.fuel", rocket.fuel()), x + 14, y + 132,
                rocket.fuel() < 30 ? 0xFFFF5A4A : 0xFF9CF0B0);
        g.fill(x + 14, y + 146, x + 246, y + 154, 0xFF2A323A);
        g.fill(x + 14, y + 146, x + 14 + rocket.fuel() * 232 / 100, y + 154, 0xFFE8BA28);
        // horizon artificiel
        g.fill(x + 190, y + 118, x + 246, y + 142, 0xFF2868B0);
        g.fill(x + 190, y + 130, x + 246, y + 142, 0xFF80542C);
        g.fill(x + 206, y + 129, x + 230, y + 131, 0xFFFFD040);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = left(), y = top();
        for (int i = 0; i < 4; i++) {
            if (mouseX >= x + 14 && mouseX < x + 170 && mouseY >= y + 28 + i * 24 && mouseY < y + 44 + i * 24) {
                SWITCHES[i] = !SWITCHES[i];
                click(SWITCHES[i] ? 1.2f : 0.9f);
                return true;
            }
        }
        int bx = x + 180, by = y + 40;
        if (mouseX >= bx - 6 && mouseX < bx + 66 && mouseY >= by - 6 && mouseY < by + 66) {
            if (!cover) {
                cover = true;
                click(0.7f);
            } else if (SWITCHES[0] && SWITCHES[1] && SWITCHES[2] && SWITCHES[3]) {
                PacketDistributor.sendToServer(new RocketActionPayload(0));
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.EVA_QUINDAR.get(), 1f));
                cover = false;
                onClose();
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void click(float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.LEVER_CLICK, pitch));
    }
}
