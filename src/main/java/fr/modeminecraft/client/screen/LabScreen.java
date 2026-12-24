package fr.modeminecraft.client.screen;

import fr.modeminecraft.lab.LabActionPayload;
import fr.modeminecraft.lab.LabScreenPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** Écran des appareils du laboratoire : un terminal sombre, le texte en haut, les boutons en bas. */
public class LabScreen extends Screen {
    private LabScreenPayload data;
    private final List<FormattedCharSequence> text = new ArrayList<>();
    private int left, top, panelWidth, panelHeight;

    private LabScreen(LabScreenPayload data) {
        super(data.title());
        this.data = data;
    }

    public static void open(LabScreenPayload data) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof LabScreen screen && screen.data.pos().equals(data.pos()) && screen.data.kind().equals(data.kind())) {
            screen.data = data;
            screen.rebuildWidgets();
        } else {
            mc.setScreen(new LabScreen(data));
        }
    }

    @Override
    protected void init() {
        panelWidth = Math.min(320, width - 16);
        text.clear();
        for (Component line : data.lines()) {
            text.addAll(font.split(line, panelWidth - 24));
        }
        int perRow = panelWidth >= 300 ? 3 : 2;
        int rows = (data.buttons().size() + perRow - 1) / perRow;
        panelHeight = Math.min(height - 8, 36 + text.size() * 11 + rows * 22 + 10);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        int w = (panelWidth - 16) / perRow;
        for (int i = 0; i < data.buttons().size(); i++) {
            LabScreenPayload.Button b = data.buttons().get(i);
            addRenderableWidget(Button.builder(b.label(),
                            x -> PacketDistributor.sendToServer(new LabActionPayload(data.pos(), data.kind(), b.id())))
                    .bounds(left + 8 + (i % perRow) * w, top + panelHeight - 8 - (rows - i / perRow) * 22, w - 4, 20).build());
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.renderBackground(g, mouseX, mouseY, partial);
        g.fill(left - 2, top - 2, left + panelWidth + 2, top + panelHeight + 2, 0xFFB8C0C8);
        g.fill(left, top, left + panelWidth, top + panelHeight, 0xF0101820);
        g.fill(left, top, left + panelWidth, top + 20, 0xFF17324A);
        g.drawString(font, data.title(), left + 8, top + 6, 0x7FE8FF, false);
        int rows = data.buttons().isEmpty() ? 0 : (data.buttons().size() + (panelWidth >= 300 ? 2 : 1)) / (panelWidth >= 300 ? 3 : 2);
        int bottom = top + panelHeight - rows * 22 - 10;
        int y = top + 28;
        for (FormattedCharSequence line : text) {
            if (y + 9 > bottom) {
                break;
            }
            g.drawString(font, line, left + 12, y, 0xE0E8F0, false);
            y += 11;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
