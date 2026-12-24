package fr.modeminecraft.lab;

import fr.modeminecraft.nuclear.RadiationZones;
import fr.modeminecraft.winter.CampaignData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** Contenu et actions des écrans : microscope, synthèse, ordinateur, moniteur mural, serveur d'archives. */
public final class LabScreens {
    private LabScreens() {}

    private static final String LOG = "modeminecraft.lab_log";
    private static final String[] SAMPLES = {"regolith", "plant", "blood", "isotope"};

    private static final class Page {
        final List<Component> lines = new ArrayList<>();
        final List<LabScreenPayload.Button> buttons = new ArrayList<>();

        void line(String key, Object... args) {
            lines.add(Component.translatable("screen.modeminecraft.lab." + key, args));
        }

        void line(ChatFormatting color, String key, Object... args) {
            lines.add(Component.translatable("screen.modeminecraft.lab." + key, args).withStyle(color));
        }

        void button(String id, String key, Object... args) {
            buttons.add(new LabScreenPayload.Button(id, Component.translatable("screen.modeminecraft.lab." + key, args)));
        }
    }

    public static void open(ServerPlayer player, BlockPos pos, String kind) {
        send(player, pos, kind, "");
    }

    public static void action(ServerPlayer player, BlockPos pos, String kind, String action) {
        if (player.distanceToSqr(pos.getCenter()) > 64) {
            return;
        }
        Block block = player.serverLevel().getBlockState(pos).getBlock();
        boolean right = switch (kind) {
            case "microscope" -> block == LabRegistry.MICROSCOPE.get();
            case "synthesis" -> block == LabRegistry.GLASSWARE.get();
            case "laptop" -> block == LabRegistry.LAPTOP.get();
            case "monitor" -> block == LabRegistry.WALL_MONITOR.get();
            case "server" -> block == LabRegistry.SERVER_RACK.get();
            default -> false;
        };
        if (right) {
            send(player, pos, kind, action);
        }
    }

    private static void send(ServerPlayer player, BlockPos pos, String kind, String action) {
        Page page = new Page();
        ServerLevel level = player.serverLevel();
        switch (kind) {
            case "microscope" -> microscope(player, level, pos, action, page);
            case "synthesis" -> synthesis(player, level, pos, action, page);
            case "laptop" -> laptop(player, level, pos, action, page);
            case "monitor" -> monitor(level, pos, page);
            case "server" -> server(action, page);
            default -> {
                return;
            }
        }
        PacketDistributor.sendToPlayer(player, new LabScreenPayload(pos, kind,
                Component.translatable("screen.modeminecraft.lab.title_" + kind), page.lines, page.buttons));
    }

    // ------------------------------------------------------------------ microscope
    private static boolean matches(ItemStack s, String sample) {
        if (s.isEmpty()) {
            return false;
        }
        String path = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        return switch (sample) {
            case "regolith" -> path.contains("regolith");
            case "plant" -> s.is(ItemTags.FLOWERS) || s.is(ItemTags.SAPLINGS) || s.is(ItemTags.LEAVES) || s.is(Items.WHEAT)
                    || s.is(Items.KELP) || s.is(Items.VINE) || s.is(Items.FERN) || s.is(Items.SHORT_GRASS) || s.is(Items.CACTUS)
                    || s.is(Items.SUGAR_CANE) || s.is(Items.RED_MUSHROOM) || s.is(Items.BROWN_MUSHROOM) || path.contains("coca");
            case "blood" -> s.is(LabRegistry.BLOOD_SAMPLE.get()) || s.is(LabRegistry.BLOOD_PLASMA.get());
            case "isotope" -> s.is(LabRegistry.ISOTOPE.get()) || path.contains("uranium") || path.equals("helium3_sample");
            default -> false;
        };
    }

    private static ItemStack find(ServerPlayer player, String sample) {
        for (ItemStack s : player.getInventory().items) {
            if (matches(s, sample)) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void microscope(ServerPlayer player, ServerLevel level, BlockPos pos, String action, Page page) {
        if (action.startsWith("analyze:")) {
            String sample = action.substring(8);
            ItemStack stack = find(player, sample);
            if (!stack.isEmpty()) {
                List<Component> result = new ArrayList<>();
                for (int i = 1; i <= 3; i++) {
                    result.add(Component.translatable("screen.modeminecraft.lab.result_" + sample + "_" + i).withStyle(ChatFormatting.GRAY));
                }
                page.line(ChatFormatting.AQUA, "sample", stack.getHoverName());
                page.lines.addAll(result);
                if (record(player, sample)) {
                    player.giveExperiencePoints(15);
                    ItemStack report = LabItems.Report.of(Component.translatable("screen.modeminecraft.lab.name_" + sample), result);
                    if (!player.getInventory().add(report)) {
                        player.drop(report, false);
                    }
                    page.line(ChatFormatting.GREEN, "report_printed");
                }
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.7f, 1.5f);
            }
        }
        if (page.lines.isEmpty()) {
            page.line("microscope_hint");
        }
        boolean any = false;
        for (String sample : SAMPLES) {
            if (!find(player, sample).isEmpty()) {
                page.button("analyze:" + sample, "analyze_" + sample);
                any = true;
            }
        }
        if (!any) {
            page.line(ChatFormatting.DARK_GRAY, "no_sample");
        }
    }

    /** Note une analyse dans le journal du joueur ; vrai si c'est la première de cette sorte. */
    private static boolean record(ServerPlayer player, String sample) {
        CompoundTag data = player.getPersistentData();
        ListTag log = data.getList(LOG, Tag.TAG_COMPOUND);
        boolean first = true;
        for (int i = 0; i < log.size(); i++) {
            first &= !log.getCompound(i).getString("Sample").equals(sample);
        }
        if (first) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Sample", sample);
            entry.putLong("Day", player.level().getDayTime() / 24000 + 1);
            log.add(entry);
            data.put(LOG, log);
        }
        return first;
    }

    // ------------------------------------------------------------------ synthèse
    private record Recipe(String id, LabBlocks.Liquid colour, boolean toxic, Item out, int count, Object... needs) {}

    private static Recipe[] recipes() {
        return new Recipe[]{
                new Recipe("adrenaline", LabBlocks.Liquid.SERUM, false, fr.modeminecraft.registry.ModItems.ADRENALINE_SYRINGE.get(), 1,
                        Items.SUGAR, 1, LabRegistry.SYRINGE.get(), 1),
                new Recipe("morphine", LabBlocks.Liquid.SERUM, true, LabRegistry.MORPHINE.get(), 1,
                        Items.POPPY, 2, LabRegistry.SYRINGE.get(), 1),
                new Recipe("bandage", LabBlocks.Liquid.SALINE, false, fr.modeminecraft.registry.ModItems.BANDAGE.get(), 3,
                        Items.STRING, 2, Items.SUGAR, 1),
                new Recipe("syringe", LabBlocks.Liquid.SALINE, false, LabRegistry.SYRINGE.get(), 4,
                        Items.GLASS_PANE, 1, Items.IRON_NUGGET, 1),
                new Recipe("fuel", LabBlocks.Liquid.FUEL, true, fr.modeminecraft.registry.ModItems.ROCKET_FUEL_CELL.get(), 1,
                        Items.CHARCOAL, 4, Items.GUNPOWDER, 2)};
    }

    private static int count(ServerPlayer player, Item item) {
        return player.getInventory().countItem(item);
    }

    private static void synthesis(ServerPlayer player, ServerLevel level, BlockPos pos, String action, Page page) {
        BlockState state = level.getBlockState(pos);
        for (Recipe r : recipes()) {
            if (!action.equals("make:" + r.id())) {
                continue;
            }
            boolean ready = state.getValue(LabBlocks.CONTENT) == LabBlocks.Liquid.WATER;
            for (int i = 0; i < r.needs().length; i += 2) {
                ready &= player.isCreative() || count(player, (Item) r.needs()[i]) >= (int) r.needs()[i + 1];
            }
            if (!ready) {
                page.line(ChatFormatting.RED, "missing");
                break;
            }
            if (!player.isCreative()) {
                for (int i = 0; i < r.needs().length; i += 2) {
                    Item need = (Item) r.needs()[i];
                    player.getInventory().clearOrCountMatchingItems(s -> s.is(need), (int) r.needs()[i + 1],
                            player.inventoryMenu.getCraftSlots());
                }
            }
            state = state.setValue(LabBlocks.CONTENT, r.colour());
            level.setBlock(pos, state, 3);
            ItemStack out = new ItemStack(r.out(), r.count());
            Component name = out.getHoverName();
            if (!player.getInventory().add(out)) {
                player.drop(out, false);
            }
            level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.9f, 1.1f);
            page.line(ChatFormatting.GREEN, "made", name);
            if (r.toxic()) {
                if (LabBlocks.ventilated(level, pos)) {
                    page.line(ChatFormatting.AQUA, "fumes_extracted");
                } else {
                    page.line(ChatFormatting.RED, "fumes");
                    player.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
                    player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0));
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.SNEEZE, pos.getX() + 0.5, pos.getY() + 0.8,
                            pos.getZ() + 0.5, 40, 0.3, 0.4, 0.3, 0.02);
                }
            }
        }
        state = level.getBlockState(pos);
        LabBlocks.Liquid content = state.getValue(LabBlocks.CONTENT);
        page.line("content", Component.translatable("screen.modeminecraft.lab.liquid_" + content.getSerializedName()));
        if (content != LabBlocks.Liquid.WATER) {
            page.line(ChatFormatting.DARK_GRAY, "need_water");
        }
        for (Recipe r : recipes()) {
            MutableComponent needs = Component.empty();
            for (int i = 0; i < r.needs().length; i += 2) {
                needs.append(Component.literal((i > 0 ? " + " : "") + r.needs()[i + 1] + " × "))
                        .append(((Item) r.needs()[i]).getDescription());
            }
            page.lines.add(Component.translatable(r.out().getDescriptionId()).append(" : ").append(needs)
                    .withStyle(r.toxic() ? ChatFormatting.GOLD : ChatFormatting.GRAY));
            page.buttons.add(new LabScreenPayload.Button("make:" + r.id(), Component.translatable(r.out().getDescriptionId())));
        }
    }

    // ------------------------------------------------------------------ ordinateur portable
    private static void laptop(ServerPlayer player, ServerLevel level, BlockPos pos, String action, Page page) {
        CampaignData campaign = CampaignData.get(level);
        switch (action) {
            case "winter" -> {
                page.line(ChatFormatting.AQUA, "winter_title");
                page.line("winter_day", level.getDayTime() / 24000 + 1);
                page.line("winter_stage", campaign.winterStage, 5);
                page.line("winter_weather_" + (level.isThundering() ? "storm" : level.isRaining() ? "rain" : "clear"));
                page.line("radiation", String.format(java.util.Locale.ROOT, "%.2f",
                        RadiationZones.intensityAt(level, pos.getX(), pos.getY(), pos.getZ())));
            }
            case "rocket" -> {
                page.line(ChatFormatting.AQUA, "rocket_title");
                page.line("rocket_stage", campaign.rocketStage, 5);
                for (int i = 1; i <= 5; i++) {
                    page.line(i <= campaign.rocketStage ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY, "rocket_" + i);
                }
            }
            case "weapons" -> {
                page.line(ChatFormatting.AQUA, "weapons_title");
                for (int i = 1; i <= 4; i++) {
                    page.line("weapons_" + i);
                }
            }
            case "camera" -> {
                page.line(ChatFormatting.AQUA, "camera_title");
                AABB area = new AABB(pos).inflate(24, 6, 24);
                int players = 0, people = 0, animals = 0;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area)) {
                    if (e instanceof net.minecraft.world.entity.player.Player) {
                        players++;
                    } else if (e instanceof fr.modeminecraft.entity.bot.HumanBotEntity) {
                        people++;
                    } else {
                        animals++;
                    }
                }
                page.line("camera_players", players);
                page.line("camera_people", people);
                page.line("camera_other", animals);
            }
            case "lights" -> {
                LabBlocks.LightMode mode = lightMode(level, pos);
                LabBlocks.LightMode next = LabBlocks.LightMode.values()[(mode.ordinal() + 1) % 3];
                LabBlocks.lights(level, pos, next, false);
                page.line(ChatFormatting.GREEN, "lights_set", Component.translatable("screen.modeminecraft.lab.light_" + next.getSerializedName()));
            }
            default -> {
                page.line(ChatFormatting.AQUA, "journal_title");
                ListTag log = player.getPersistentData().getList(LOG, Tag.TAG_COMPOUND);
                for (int i = 0; i < log.size(); i++) {
                    CompoundTag e = log.getCompound(i);
                    page.line("journal_entry", e.getLong("Day"), Component.translatable("screen.modeminecraft.lab.name_" + e.getString("Sample")));
                }
                if (log.isEmpty()) {
                    page.line(ChatFormatting.DARK_GRAY, "journal_empty");
                }
            }
        }
        for (String b : new String[]{"journal", "winter", "rocket", "weapons", "camera", "lights"}) {
            page.button(b, "tab_" + b);
        }
    }

    /** Mode d'éclairage des pavés alentour. */
    private static LabBlocks.LightMode lightMode(ServerLevel level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-8, -1, -8), pos.offset(8, 5, 8))) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof LabBlocks.CeilingLight) {
                return s.getValue(LabBlocks.LIGHT);
            }
        }
        return LabBlocks.LightMode.WHITE;
    }

    // ------------------------------------------------------------------ moniteur mural
    private static void monitor(ServerLevel level, BlockPos pos, Page page) {
        int doors = 0, open = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-24, -3, -24), pos.offset(24, 3, 24))) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof LabBlocks.AirlockDoor && s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
                doors++;
                open += s.getValue(DoorBlock.OPEN) ? 1 : 0;
            }
        }
        double radiation = RadiationZones.intensityAt(level, pos.getX(), pos.getY(), pos.getZ());
        page.line(open == 0 ? ChatFormatting.GREEN : ChatFormatting.GOLD, open == 0 ? "airlock_sealed" : "airlock_open", open, doors);
        page.line("pressure", open == 0 ? "-50" : "-5");
        page.line(radiation > 0.05 ? ChatFormatting.RED : ChatFormatting.GREEN, "radiation",
                String.format(java.util.Locale.ROOT, "%.2f", radiation));
        page.line("power_ok");
        page.line("lights_state", Component.translatable("screen.modeminecraft.lab.light_" + lightMode(level, pos).getSerializedName()));
        page.button("refresh", "refresh");
    }

    // ------------------------------------------------------------------ serveur d'archives
    private static void server(String action, Page page) {
        String file = action.equals("space") || action.equals("incident") ? action : "nuclear";
        page.line(ChatFormatting.RED, "classified");
        for (int i = 1; i <= 4; i++) {
            page.line("archive_" + file + "_" + i);
        }
        page.button("nuclear", "file_nuclear");
        page.button("space", "file_space");
        page.button("incident", "file_incident");
    }
}
