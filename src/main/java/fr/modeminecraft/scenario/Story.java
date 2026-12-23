package fr.modeminecraft.scenario;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.scenario.Missions.Mission;
import fr.modeminecraft.world.city.CityPlanner;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Trame principale « Course à l'arme nucléaire » en huit chapitres. Elle met dans l'ordre les missions principales : chacune ne
 * s'ouvre qu'une fois son chapitre atteint. Le premier chapitre est une tâche rendue à l'officier des tâches ; les missions qui
 * ne font pas partie de l'histoire (convoi, sous-marin) restent toujours accessibles.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID)
public final class Story {
    /** Mission qui conclut chaque chapitre (null : le premier, une tâche rendue). */
    private static final Mission[] CHAPTERS = {null, Mission.OIL, Mission.ESPIONAGE, Mission.YELLOWCAKE, Mission.SCIENTIST,
            Mission.COMPONENTS, Mission.SEAD, Mission.FINAL_STRIKE};
    public static final int COUNT = CHAPTERS.length;

    /** Pupitres de la salle de briefing et du bureau du renseignement (repère de leur bâtiment). */
    public static final int[] BRIEFING_LECTERN = {7, 0, 5}, INTEL_LECTERN = {7, 0, 9};

    private Story() {}

    private static boolean completed(ServerPlayer p, int chapter) {
        if (chapter == 1) {
            CompoundTag x = Scenario.record(p).extra;
            return x.getInt("TaskIndex") > 0 || !x.getCompound("Done").isEmpty();       // les anciennes parties passent ce chapitre
        }
        return Missions.done(p, CHAPTERS[chapter - 1]);
    }

    /** Chapitre en cours (1 à 8), ou 9 si l'histoire est terminée. */
    public static int current(ServerPlayer p) {
        for (int i = 1; i <= COUNT; i++) {
            if (!completed(p, i)) {
                return i;
            }
        }
        return COUNT + 1;
    }

    /** Numéro du chapitre que conclut cette mission, ou 0 si elle est secondaire. */
    public static int chapterOf(Mission m) {
        for (int i = 1; i < COUNT; i++) {
            if (CHAPTERS[i] == m) {
                return i + 1;
            }
        }
        return 0;
    }

    static boolean locked(ServerPlayer p, Mission m) {
        int ch = chapterOf(m);
        return ch > 0 && !Missions.done(p, m) && ch > current(p);
    }

    private static Component title(int chapter) {
        return Component.translatable("story.modeminecraft.ch" + chapter + ".title");
    }

    /** Annonce le nouveau chapitre quand le joueur l'atteint. */
    static void advance(ServerPlayer p) {
        CompoundTag x = Scenario.record(p).extra;
        int now = current(p), seen = Math.max(1, x.getInt("ChapterSeen"));
        if (now <= seen) {
            return;
        }
        x.putInt("ChapterSeen", now);
        if (now > COUNT) {
            return;                                                  // la victoire a sa propre mise en scène
        }
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
                Component.translatable("story.modeminecraft.chapter", now).withStyle(ChatFormatting.GOLD)));
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(title(now)));
        brief(p);
    }

    /** Raconte le chapitre en cours (salle de briefing, ou à son ouverture). */
    static void brief(ServerPlayer p) {
        int ch = current(p);
        if (ch > COUNT) {
            p.sendSystemMessage(Component.translatable("story.modeminecraft.epilogue").withStyle(ChatFormatting.GOLD));
            return;
        }
        p.sendSystemMessage(Component.translatable("story.modeminecraft.chapter", ch).append(" — ").append(title(ch))
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        p.sendSystemMessage(Component.translatable("story.modeminecraft.ch" + ch + ".text").withStyle(ChatFormatting.GRAY));
        p.sendSystemMessage(Component.translatable("story.modeminecraft.ch" + ch + ".goal").withStyle(ChatFormatting.YELLOW));
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.9f);
    }

    /** Rapport du bureau du renseignement : programme adverse et opérations possibles. */
    static void intel(ServerPlayer p) {
        CompoundTag enemy = EnemyNuke.hud(p);
        p.sendSystemMessage(Component.translatable("message.modeminecraft.intel.title").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        p.sendSystemMessage(Component.translatable("hud.modeminecraft.enemy_program", enemy.getInt("Progress")).withStyle(ChatFormatting.RED));
        boolean any = false;
        for (Mission m : Mission.values()) {
            if (m.kind == Missions.Kind.STRATEGIC && Missions.availability(p, m).isEmpty()) {
                any = true;
                p.sendSystemMessage(Component.literal("• ").append(Component.translatable("mission.modeminecraft." + m.id())).withStyle(ChatFormatting.WHITE));
            }
        }
        p.sendSystemMessage(Component.translatable(any ? "message.modeminecraft.intel.accept" : "message.modeminecraft.intel.none")
                .withStyle(ChatFormatting.GRAY));
        Side side = Scenario.side(p);
        BlockPos silo = side == null ? null : OutpostOps.nearest(p.serverLevel(), "silo_" + side.opposite().id, p.blockPosition());
        if (silo != null) {
            p.sendSystemMessage(Component.translatable("message.modeminecraft.intel.silo", silo.getX(), silo.getZ()).withStyle(ChatFormatting.GOLD));
        }
    }

    @SubscribeEvent
    public static void onUseLectern(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getHand() != InteractionHand.MAIN_HAND
                || !event.getLevel().getBlockState(event.getPos()).is(Blocks.LECTERN)) {
            return;
        }
        Side side = Scenario.side(p);
        CityPlanner.City c = side == null ? null : Quarters.base(p);
        if (c == null) {
            return;
        }
        BlockPos pos = event.getPos();
        if (pos.equals(ScenarioSites.at(c, side, ScenarioSites.Site.BRIEFING_ROOM, BRIEFING_LECTERN))) {
            brief(p);
        } else if (pos.equals(ScenarioSites.at(c, side, ScenarioSites.Site.INTEL_OFFICE, INTEL_LECTERN))) {
            intel(p);
        } else {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
}
