package fr.modeminecraft.space.rocket;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.world.city.LaunchComplex;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /mmpad <palier 1-5> [us|urss]} : construit (ou fait avancer) un complexe de lancement. Le joueur se tient devant
 * le futur portail, face au nord.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID)
public final class PadCommands {
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("mmpad").requires(s -> s.hasPermission(2))
                .then(Commands.argument("palier", IntegerArgumentType.integer(1, 5))
                        .executes(c -> run(c, false))
                        .then(Commands.literal("us").executes(c -> run(c, false)))
                        .then(Commands.literal("urss").executes(c -> run(c, true)))));
    }

    private static int run(CommandContext<CommandSourceStack> c, boolean soviet) {
        ServerLevel level = c.getSource().getLevel();
        BlockPos at = BlockPos.containing(c.getSource().getPosition());
        int stage = IntegerArgumentType.getInteger(c, "palier");
        LaunchPads pads = LaunchPads.get(level);
        LaunchPads.Pad pad = pads.near(at, 110);
        BlockPos origin = pad != null ? pad.origin : at.offset(-42, 0, -93);
        boolean side = pad != null ? pad.soviet : soviet;
        int from = pad == null ? 1 : Math.min(stage, pad.stage + 1);
        for (int s = from; s <= stage; s++) {
            LaunchComplex.build(level, origin, s, side);
        }
        c.getSource().sendSuccess(() -> Component.translatable("message.modeminecraft.pad.built", stage), true);
        return 1;
    }

    private PadCommands() {}
}
