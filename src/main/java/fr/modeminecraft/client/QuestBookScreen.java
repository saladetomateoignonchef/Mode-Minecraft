package fr.modeminecraft.client;

import fr.modeminecraft.scenario.Missions;
import fr.modeminecraft.scenario.Missions.Mission;
import fr.modeminecraft.scenario.ScenarioClientState;
import fr.modeminecraft.scenario.Story;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * Livre de quêtes : un onglet pour l'histoire (huit chapitres), un pour les missions secondaires et les petites tâches, un pour les
 * missions en cours. Liste à gauche, page lisible à droite (encre sombre sur papier, molette pour faire défiler).
 */
public class QuestBookScreen extends Screen {
    private static final int TITLE = 0xFF6A1B10, INK = 0xFF2A2016, SOFT = 0xFF75644A, GOAL = 0xFF7A4A00, OK = 0xFF1F6B22;
    private static final int LIST_W = 132;
    private static int tab, chosen = -1;
    private int scroll, maxScroll, seen = -1;

    private record Line(FormattedCharSequence text, int color, int gap) {}

    public QuestBookScreen() {
        super(Component.translatable("gui.modeminecraft.book.title"));
    }

    public static void open() {
        chosen = -1;
        Minecraft.getInstance().setScreen(new QuestBookScreen());
    }

    private int w() {
        return Math.min(430, width - 12);
    }

    private int h() {
        return Math.min(248, height - 12);
    }

    private int left() {
        return (width - w()) / 2;
    }

    private int top() {
        return (height - h()) / 2;
    }

    private static CompoundTag data() {
        return ScenarioClientState.missions;
    }

    private static int chapter() {
        return Math.max(1, data().getInt("Chapter"));
    }

    private static boolean done(Mission m) {
        return data().getCompound("Done").getInt(m.id()) > 0;
    }

    /** Missions de l'onglet secondaire : hors histoire, puis celles de l'histoire qu'on peut refaire. */
    private static List<Mission> side() {
        List<Mission> out = new ArrayList<>();
        for (Mission m : Mission.values()) {
            if (m.kind == Missions.Kind.STRATEGIC && Story.chapterOf(m) == 0) {
                out.add(m);
            }
        }
        for (Mission m : Mission.values()) {
            if (m.kind == Missions.Kind.STRATEGIC && Story.chapterOf(m) > 0 && done(m)) {
                out.add(m);
            }
        }
        return out;
    }

    private static ListView list() {
        List<Component> names = new ArrayList<>();
        if (tab == 0) {
            for (int i = 1; i <= Story.COUNT; i++) {
                MutableComponent name = Component.literal(i + ". ").append(Component.translatable("story.modeminecraft.ch" + i + ".title"));
                names.add(name.withStyle(i < chapter() ? ChatFormatting.GREEN : i == chapter() ? ChatFormatting.GOLD : ChatFormatting.GRAY));
            }
        } else if (tab == 1) {
            names.add(Component.translatable("gui.modeminecraft.book.tasks"));
            for (Mission m : side()) {
                names.add(Component.translatable("gui.modeminecraft.book.short." + m.id()));
            }
        } else {
            var active = data().getList("Active", Tag.TAG_COMPOUND);
            for (int i = 0; i < active.size(); i++) {
                names.add(MissionText.title(active.getCompound(i)));
            }
        }
        return new ListView(names);
    }

    private record ListView(List<Component> names) {}

    private int selection(int size) {
        if (chosen < 0) {
            return tab == 0 ? Math.min(chapter(), Story.COUNT) - 1 : 0;
        }
        return Math.min(chosen, Math.max(0, size - 1));
    }

    @Override
    protected void init() {
        clearWidgets();
        int x = left(), y = top();
        String[] tabs = {"story", "side", "active"};
        int tw = (w() - 16) / 3;
        for (int i = 0; i < 3; i++) {
            int t = i;
            Button b = Button.builder(Component.translatable("gui.modeminecraft.book.tab." + tabs[i]), btn -> {
                tab = t;
                chosen = -1;
                scroll = 0;
                init();
            }).bounds(x + 8 + i * tw, y + 6, tw - 4, 18).build();
            b.active = tab != i;
            addRenderableWidget(b);
        }
        var view = list();
        int sel = selection(view.names().size());
        for (int i = 0; i < view.names().size(); i++) {
            int n = i;
            Component name = sel == i ? Component.literal("> ").append(view.names().get(i)) : view.names().get(i);
            addRenderableWidget(Button.builder(name, btn -> {
                chosen = n;
                scroll = 0;
                init();
            }).bounds(x + 8, y + 30 + i * 21, LIST_W, 19).build());
        }
        seen = data().hashCode();
    }

    @Override
    public void tick() {
        if (data().hashCode() != seen) {
            init();
        }
    }

    // ------------------------------------------------------------------ contenu de la page
    private void add(List<Line> out, Component text, int color, int width, int gap) {
        var parts = font.split(text, width);
        for (int i = 0; i < parts.size(); i++) {
            out.add(new Line(parts.get(i), color, i == parts.size() - 1 ? gap : 0));
        }
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable(key, args);
    }

    /** État d'une mission pour le joueur, avec ce qu'il doit faire. */
    private void missionState(List<Line> out, Mission m, int width) {
        var active = data().getList("Active", Tag.TAG_COMPOUND);
        for (int i = 0; i < active.size(); i++) {
            CompoundTag e = active.getCompound(i);
            if (e.getString("Id").equals(m.id())) {
                add(out, tr("gui.modeminecraft.book.running"), GOAL, width, 1);
                add(out, MissionText.objective(e), INK, width, 1);
                String where = MissionText.where(e);
                if (!where.isEmpty()) {
                    add(out, tr("gui.modeminecraft.book.target", where), SOFT, width, 4);
                }
                return;
            }
        }
        String why = data().getCompound("Avail").getString(m.id());
        if (why.isEmpty()) {
            add(out, tr("gui.modeminecraft.book.take"), GOAL, width, 4);
        } else {
            add(out, tr("gui.modeminecraft.ops.state." + why), why.equals("done") ? OK : SOFT, width, 4);
        }
    }

    private List<Line> page(int sel, int width) {
        List<Line> out = new ArrayList<>();
        if (tab == 0) {
            int i = sel + 1, now = chapter();
            add(out, tr("story.modeminecraft.chapter", i).copy().append(" — ").append(tr("story.modeminecraft.ch" + i + ".title"))
                    .withStyle(ChatFormatting.BOLD), TITLE, width, 3);
            if (i > now) {
                add(out, tr("gui.modeminecraft.book.locked", i - 1), SOFT, width, 4);
                return out;
            }
            add(out, tr(i < now ? "gui.modeminecraft.book.finished" : "gui.modeminecraft.book.current"), i < now ? OK : GOAL, width, 5);
            add(out, tr("story.modeminecraft.ch" + i + ".text"), INK, width, 6);
            add(out, tr("story.modeminecraft.ch" + i + ".goal"), GOAL, width, 6);
            for (Mission m : Mission.values()) {
                if (Story.chapterOf(m) == i) {
                    add(out, tr("gui.modeminecraft.book.mission", tr("mission.modeminecraft." + m.id())).copy().withStyle(ChatFormatting.BOLD), TITLE, width, 2);
                    add(out, tr("mission.modeminecraft." + m.id() + ".desc"), INK, width, 3);
                    add(out, tr("gui.modeminecraft.ops.reward", m.reputation), OK, width, 1);
                    add(out, tr("mission.modeminecraft." + m.id() + ".loot"), SOFT, width, 4);
                    if (i == now) {
                        missionState(out, m, width);
                    }
                }
            }
            if (now > Story.COUNT && i == Story.COUNT) {
                add(out, tr("story.modeminecraft.epilogue"), TITLE, width, 4);
            }
        } else if (tab == 1) {
            if (sel == 0) {
                add(out, tr("gui.modeminecraft.book.tasks").copy().withStyle(ChatFormatting.BOLD), TITLE, width, 4);
                add(out, tr("gui.modeminecraft.book.tasks.desc"), INK, width, 6);
                var active = data().getList("Active", Tag.TAG_COMPOUND);
                for (int k = 0; k < active.size(); k++) {
                    CompoundTag e = active.getCompound(k);
                    if (e.getString("Id").equals("task")) {
                        add(out, tr("gui.modeminecraft.book.running"), GOAL, width, 1);
                        add(out, MissionText.title(e), INK, width, 1);
                        add(out, MissionText.objective(e), SOFT, width, 4);
                    }
                }
                return out;
            }
            Mission m = side().get(sel - 1);
            add(out, tr("mission.modeminecraft." + m.id()).copy().withStyle(ChatFormatting.BOLD), TITLE, width, 4);
            add(out, tr("mission.modeminecraft." + m.id() + ".desc"), INK, width, 4);
            add(out, tr("gui.modeminecraft.ops.reward", m.reputation), OK, width, 1);
            add(out, tr("mission.modeminecraft." + m.id() + ".loot"), SOFT, width, 5);
            missionState(out, m, width);
        } else {
            var active = data().getList("Active", Tag.TAG_COMPOUND);
            if (active.isEmpty()) {
                add(out, tr("gui.modeminecraft.book.none"), SOFT, width, 4);
                return out;
            }
            CompoundTag e = active.getCompound(sel);
            add(out, MissionText.title(e).copy().withStyle(ChatFormatting.BOLD), TITLE, width, 4);
            add(out, MissionText.objective(e), INK, width, 4);
            String where = MissionText.where(e);
            if (!where.isEmpty()) {
                add(out, tr("gui.modeminecraft.book.target", where), GOAL, width, 4);
            }
            Mission m = Mission.byId(e.getString("Id"));
            if (m != null) {
                add(out, tr("mission.modeminecraft." + m.id() + ".desc"), INK, width, 4);
                add(out, tr("mission.modeminecraft." + m.id() + ".loot"), SOFT, width, 4);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ dessin
    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        super.renderBackground(g, mx, my, partial);
        int x = left(), y = top(), w = w(), h = h();
        g.fill(x - 3, y - 3, x + w + 3, y + h + 3, 0xFF4A2A14);                 // couverture
        g.fill(x, y, x + w, y + h, 0xFF6B4423);
        g.fill(x + LIST_W + 14, y + 28, x + w - 6, y + h - 6, 0xFFF1E3C0);      // page
        g.fill(x + LIST_W + 14, y + 28, x + LIST_W + 17, y + h - 6, 0xFFD8C598); // reliure
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        var view = list();
        int x0 = left() + LIST_W + 24, y0 = top() + 34, x1 = left() + w() - 10, y1 = top() + h() - 10;
        List<Line> lines = page(selection(view.names().size()), x1 - x0 - 4);
        int total = 0;
        for (Line l : lines) {
            total += 10 + l.gap();
        }
        maxScroll = Math.max(0, total - (y1 - y0));
        scroll = Math.min(scroll, maxScroll);
        g.enableScissor(x0 - 2, y0, x1, y1);
        int y = y0 - scroll;
        for (Line l : lines) {
            g.drawString(font, l.text(), x0, y, l.color(), false);
            y += 10 + l.gap();
        }
        g.disableScissor();
        if (maxScroll > 0) {
            int span = y1 - y0, bar = Math.max(12, span * span / total), by = y0 + (span - bar) * scroll / maxScroll;
            g.fill(x1 + 1, y0, x1 + 3, y1, 0x40000000);
            g.fill(x1 + 1, by, x1 + 3, by + bar, 0xFF6B4423);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (dy * 20)));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
