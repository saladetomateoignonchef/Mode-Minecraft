package fr.modeminecraft.winter;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.bot.HumanBotEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Surveillance de la campagne, paix sur Terre et commande {@code /mmwinter start [us|urss] | status | next | stop}. */
@EventBusSubscriber(modid = ModeMinecraft.MODID)
public final class WinterEvents {
    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        Campaign.tick(event.getServer().overworld());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            PacketDistributor.sendToPlayer(p, new CampaignSyncPayload(Campaign.state(p.server.overworld())));
        }
    }

    /** Après la guerre, plus personne ne vise les joueurs : le défi est le froid et la logistique. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof Player && event.getEntity() instanceof HumanBotEntity bot
                && bot.level() instanceof net.minecraft.server.level.ServerLevel level && Campaign.active(level)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("mmwinter").requires(s -> s.hasPermission(2))
                .then(Commands.literal("start").executes(c -> start(c, null))
                        .then(Commands.literal("us").executes(c -> start(c, false)))
                        .then(Commands.literal("urss").executes(c -> start(c, true))))
                .then(Commands.literal("status").executes(c -> {
                    CampaignData d = CampaignData.get(c.getSource().getServer().overworld());
                    Quest q = d.current();
                    String text = !d.active ? "-" : q == null ? "Acte II : terminé" : "Quête " + q.number() + "/15, étape " + d.step
                            + (d.accepted ? "" : " (à accepter)") + ", pas de tir " + where(d.pad) + ", cible " + where(d.target);
                    c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(text), false);
                    return 1;
                }))
                .then(Commands.literal("next").executes(c -> {
                    Campaign.skip(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("stop").executes(c -> {
                    Campaign.stop(c.getSource().getServer().overworld());
                    return 1;
                })));
    }

    private static String where(net.minecraft.core.BlockPos p) {
        return p == null ? "-" : p.getX() + " " + p.getY() + " " + p.getZ();
    }

    private static int start(CommandContext<CommandSourceStack> c, Boolean soviet) throws CommandSyntaxException {
        Campaign.start(c.getSource().getPlayerOrException(), soviet);
        return 1;
    }

    private WinterEvents() {}
}
