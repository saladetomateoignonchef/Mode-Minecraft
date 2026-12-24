package fr.modeminecraft.event;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.world.city.CityStructure;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Commande de test (opérateurs) : {@code /mmvariant <variante|off> [demi-taille]} impose la variante de ville construite par
 * {@code /place structure modeminecraft:city_plains ...} (par exemple desert, base, soviet, cartel...), pour vérifier chaque ville
 * sans chercher le bon biome. {@code off} rétablit la génération normale.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID)
public final class DebugCommands {
    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("mmvariant").requires(s -> s.hasPermission(2))
                .then(Commands.argument("variante", StringArgumentType.word())
                        .executes(c -> set(c.getSource(), StringArgumentType.getString(c, "variante"), 0))
                        .then(Commands.argument("demi_taille", IntegerArgumentType.integer(0, 40))
                                .executes(c -> set(c.getSource(), StringArgumentType.getString(c, "variante"), IntegerArgumentType.getInteger(c, "demi_taille"))))));
    }

    @SubscribeEvent
    public static void onRegisterAudit(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("mmaudit").requires(s -> s.hasPermission(2))
                .then(Commands.argument("x0", IntegerArgumentType.integer()).then(Commands.argument("z0", IntegerArgumentType.integer())
                        .then(Commands.argument("x1", IntegerArgumentType.integer()).then(Commands.argument("z1", IntegerArgumentType.integer())
                                .then(Commands.argument("nom", StringArgumentType.word()).executes(c -> audit(c.getSource(),
                                        IntegerArgumentType.getInteger(c, "x0"), IntegerArgumentType.getInteger(c, "z0"),
                                        IntegerArgumentType.getInteger(c, "x1"), IntegerArgumentType.getInteger(c, "z1"),
                                        StringArgumentType.getString(c, "nom")))))))));
    }

    /** {@code /mmitems} : liste chaque objet du mod avec son onglet créatif et sa clé de traduction (contrôle des catalogues). */
    @SubscribeEvent
    public static void onRegisterItems(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("mmitems").requires(s -> s.hasPermission(2)).executes(c -> {
            StringBuilder out = new StringBuilder();
            fr.modeminecraft.registry.ModCreativeTabs.allItems().forEach(i -> out
                    .append(fr.modeminecraft.registry.ModCreativeTabs.tabOf(i)).append('\t')
                    .append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i)).append('\t')
                    .append(i.getName(new net.minecraft.world.item.ItemStack(i)).getString()).append('\t')
                    .append(i.getDescriptionId()).append('\n'));
            try {
                java.nio.file.Files.createDirectories(java.nio.file.Path.of("audit"));
                java.nio.file.Files.writeString(java.nio.file.Path.of("audit", "items.txt"), out.toString());
            } catch (java.io.IOException e) {
                c.getSource().sendFailure(Component.literal(e.getMessage()));
                return 0;
            }
            c.getSource().sendSuccess(() -> Component.literal("audit/items.txt"), false);
            return 1;
        }));
    }

    /** {@code /mmlabo} : construit le laboratoire secret, l'origine du site à la position de la commande. */
    @SubscribeEvent
    public static void onRegisterLab(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("mmlabo").requires(s -> s.hasPermission(2)).executes(c -> {
            fr.modeminecraft.world.city.OutpostBuildings.debugLab(c.getSource().getLevel(),
                    net.minecraft.core.BlockPos.containing(c.getSource().getPosition()));
            c.getSource().sendSuccess(() -> Component.literal("Laboratoire construit"), false);
            return 1;
        }));
    }

    /** Contrôle de cohérence spatiale de la zone (chunks chargés) : rapport et image dans le dossier « audit » du serveur. */
    private static int audit(net.minecraft.commands.CommandSourceStack src, int x0, int z0, int x1, int z1, String name) {
        if (Math.abs(x1 - x0) > 640 || Math.abs(z1 - z0) > 640) {
            src.sendFailure(Component.literal("Zone trop grande (640 blocs au plus)"));
            return 0;
        }
        try {
            String summary = fr.modeminecraft.world.audit.SpatialAudit.run(src.getLevel(), x0, z0, x1, z1,
                    java.nio.file.Path.of("audit"), name);
            src.sendSuccess(() -> Component.literal(summary), false);
            return 1;
        } catch (java.io.IOException e) {
            src.sendFailure(Component.literal("Contrôle impossible : " + e.getMessage()));
            return 0;
        }
    }

    private static int set(net.minecraft.commands.CommandSourceStack src, String variant, int radius) {
        CityStructure.forceVariant = variant.equals("off") ? null : variant;
        CityStructure.forceRadius = radius;
        src.sendSuccess(() -> Component.literal("Variante de ville forcée : " + (CityStructure.forceVariant == null ? "aucune" : variant)), true);
        return 1;
    }

    private DebugCommands() {}
}
