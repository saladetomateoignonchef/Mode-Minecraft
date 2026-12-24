package fr.modeminecraft.block.city;

import fr.modeminecraft.block.police.FacingDecoBlock;
import fr.modeminecraft.entity.SeatEntity;
import fr.modeminecraft.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.Map;
import java.util.Set;

/**
 * Le clic droit sur les meubles et décors : chaque objet a une action selon sa famille (s'asseoir, se laver, boire un café,
 * cuisiner, ramasser, jouer d'un instrument, lire l'heure...). Les rangements et les lampes ont leur propre classe de bloc.
 */
public final class DecoInteractions {
    private DecoInteractions() {}

    private static Set<String> set(String ids) {
        return Set.of(ids.trim().split("\\s+"));
    }

    /** Sièges et lits : identifiant → hauteur d'assise. */
    private static final Map<String, Double> SEATS = seats(
            "sofa .45 armchair .45 office_chair .55 gaming_chair .55 dining_chair .5 picnic_table .5 swing .55 toilet .45 low_divan .3 "
            + "throne .6 sheikh_throne .6 silk_gold_divan .35 abandoned_couch .4 leopard_sofa .45 boss_leather_chair .5 "
            + "corner_sofa_grey .4 corner_sofa_navy .4 corner_sofa_beige .4 prayer_bench .35 interrogation_chair .55 punishment_stool .55 "
            + "deck_chair .35 pool_lounger .35 pool_bar_stools .75 folding_chair_row .5 pouf_stack .55 hammock .5 hammock_lounge .5 "
            + "tree_hammock .5 hammock_bunk_row .5 beach_hammock .5 refuge_bench .5 wheelchair .55 steam_bench .5 school_desk .5 "
            + "barracks_table_set .5 prison_bench .5 rocking_chair .45");
    private static final Map<String, Double> BEDS = seats(
            "army_cot .35 iron_bed .5 folding_cot .35 barracks_bunk_frame .5 hospital_stretcher .7 dispensary_cot .45");
    private static final Set<String> WATER = set(
            "kitchen_sink bathtub shower_cabin bathroom_sink walk_in_shower collective_sink ablution_fountain palace_fountain "
            + "hammam_basin water_trough bird_bath irrigation_channel water_jug_stand ranch_pump shaduf_well ruined_well "
            + "wild_caravan_well prison_toilet_sink waterskin_rack");
    private static final Set<String> DRINKS = set(
            "coffee_machine coffee_urn samovar toaster_kettle kettle_stove dallah_coffee_pot tea_tray tea_seller_cart tea_vodka_corner "
            + "kvas_tank tequila_bar_c tequila_cabinet bar_counter mini_bar_trolley champagne_fountain");
    private static final Set<String> COOKING = set(
            "kitchen_stove microwave bbq_grill gas_stove tagine_stove clay_bread_oven burger_grill camp_bbq campfire_pot big_cauldron "
            + "oven_induction hotdog_stand jungle_field_kitchen fish_smoker campfire_us nomad_fire cartel_campfire camp_fire_ring "
            + "tile_stove fireplace banya_stove");
    private static final Set<String> PICKUP = set(
            "books_magazines keys_wallet console_white vr_headset sunglasses_tray bluetooth_speaker digital_alarm_clock perfume_bottles "
            + "jewelry_box luxury_watch_case necklace_bust smart_watch_dock smartphone_charging folded_flag_case purple_heart_case");
    private static final String[] CHANNELS = {"wall_tv_off", "wall_tv_news", "wall_tv_game"};

    /** Instruments, sonneries et appareils : identifiant → son. */
    private static final Map<String, SoundEvent> SOUNDS = Map.ofEntries(
            Map.entry("upright_piano", SoundEvents.NOTE_BLOCK_HARP.value()), Map.entry("oud_stand", SoundEvents.NOTE_BLOCK_GUITAR.value()),
            Map.entry("guitar_stand_c", SoundEvents.NOTE_BLOCK_GUITAR.value()), Map.entry("accordion", SoundEvents.NOTE_BLOCK_FLUTE.value()),
            Map.entry("norteno_accordion", SoundEvents.NOTE_BLOCK_FLUTE.value()), Map.entry("balalaika_stand", SoundEvents.NOTE_BLOCK_BANJO.value()),
            Map.entry("darbouka_drums", SoundEvents.NOTE_BLOCK_BASEDRUM.value()), Map.entry("festival_drum", SoundEvents.NOTE_BLOCK_BASEDRUM.value()),
            Map.entry("jukebox", SoundEvents.NOTE_BLOCK_PLING.value()), Map.entry("neon_jukebox", SoundEvents.NOTE_BLOCK_PLING.value()),
            Map.entry("vinyl_player", SoundEvents.NOTE_BLOCK_CHIME.value()), Map.entry("radio_set", SoundEvents.NOTE_BLOCK_BIT.value()),
            Map.entry("tube_radio", SoundEvents.NOTE_BLOCK_BIT.value()), Map.entry("cartel_radio_set", SoundEvents.NOTE_BLOCK_BIT.value()),
            Map.entry("call_bell", SoundEvents.NOTE_BLOCK_BELL.value()), Map.entry("crank_telephone", SoundEvents.NOTE_BLOCK_BELL.value()),
            Map.entry("red_hotline_phone", SoundEvents.NOTE_BLOCK_BELL.value()), Map.entry("phone_booth", SoundEvents.NOTE_BLOCK_BELL.value()),
            Map.entry("satellite_phone", SoundEvents.NOTE_BLOCK_BIT.value()), Map.entry("little_church", fr.modeminecraft.audio.Audio.event("prop.church_bell")),
            Map.entry("wall_siren", SoundEvents.BELL_RESONATE), Map.entry("street_loudspeaker", SoundEvents.BELL_RESONATE));

    private static Map<String, Double> seats(String list) {
        String[] t = list.split("\\s+");
        java.util.HashMap<String, Double> out = new java.util.HashMap<>();
        for (int i = 0; i + 1 < t.length; i += 2) {
            out.put(t[i], Double.parseDouble(t[i + 1]));
        }
        return out;
    }

    private static String id(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
    }

    private static boolean done(Level level, BlockPos pos, SoundEvent sound, float pitch) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.9f, pitch);
        return true;
    }

    /** Clic avec un objet en main : cuisson sur un appareil, remplissage d'un seau ou d'une fiole à un point d'eau. */
    public static boolean useItem(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
        String id = id(state);
        if (WATER.contains(id) && (stack.is(Items.BUCKET) || stack.is(Items.GLASS_BOTTLE))) {
            if (!level.isClientSide) {
                ItemStack filled = stack.is(Items.BUCKET) ? new ItemStack(Items.WATER_BUCKET) : PotionContents.createItemStack(Items.POTION, Potions.WATER);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, filled));
                done(level, pos, SoundEvents.BUCKET_FILL, 1f);
            }
            return true;
        }
        if (COOKING.contains(id)) {
            var recipe = level.getRecipeManager().getRecipeFor(RecipeType.SMOKING, new SingleRecipeInput(stack), level);
            if (recipe.isPresent()) {
                if (!level.isClientSide) {
                    ItemStack cooked = recipe.get().value().getResultItem(level.registryAccess()).copy();
                    stack.consume(1, player);
                    if (!player.getInventory().add(cooked)) {
                        player.drop(cooked, false);
                    }
                    done(level, pos, SoundEvents.SMOKER_SMOKE, 1f);
                    ((ServerLevel) level).sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 12, 0.2, 0.1, 0.2, 0.01);
                }
                return true;
            }
        }
        return false;
    }

    public static InteractionResult use(BlockState state, Level level, BlockPos pos, Player player) {
        String id = id(state);
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        ServerLevel server = (ServerLevel) level;
        Double seat = SEATS.get(id), bed = BEDS.get(id);
        if (seat != null || bed != null) {
            if (bed != null && player.isShiftKeyDown() && player instanceof ServerPlayer sp) {
                sp.setRespawnPosition(level.dimension(), pos, player.getYRot(), false, true);
            } else {
                sit(server, pos, state, player, seat != null ? seat : bed);
            }
            return InteractionResult.CONSUME;
        }
        for (int i = 0; i < CHANNELS.length; i++) {
            if (CHANNELS[i].equals(id)) {                                        // la télé change de chaîne
                Block next = fr.modeminecraft.registry.ModBlocks.realism(CHANNELS[(i + 1) % CHANNELS.length]);
                level.setBlock(pos, next.defaultBlockState().setValue(FacingDecoBlock.FACING, state.getValue(FacingDecoBlock.FACING)), 3);
                done(level, pos, SoundEvents.LEVER_CLICK, 1.6f);
                return InteractionResult.CONSUME;
            }
        }
        if (BOATS.contains(id)) {                                                // la barque se met à l'eau : on embarque
            launch(server, pos, player);
        } else if (id.equals("bell_rope")) {                                            // la corde sonne la cloche au-dessus
            for (int k = 1; k <= 24; k++) {
                BlockPos up = pos.above(k);
                if (level.getBlockState(up).getBlock() instanceof net.minecraft.world.level.block.BellBlock bell) {
                    bell.attemptToRing(level, up, level.getBlockState(up).getValue(net.minecraft.world.level.block.BellBlock.FACING));
                    break;
                }
            }
        } else if (PICKUP.contains(id) && player.getMainHandItem().isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(state.getBlock()));
            level.removeBlock(pos, false);
            done(level, pos, SoundEvents.ITEM_PICKUP, 1f);
        } else if (WATER.contains(id)) {
            done(level, pos, id.contains("sink") || id.contains("shower") || id.contains("bath") ? fr.modeminecraft.audio.Audio.event("prop.faucet")
                    : SoundEvents.BUCKET_EMPTY, 1f);
            server.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 30, 0.25, 0.2, 0.25, 0.1);
            player.clearFire();
        } else if (DRINKS.contains(id)) {
            long now = level.getGameTime(), ready = player.getPersistentData().getLong("modeminecraft.drink");
            if (now >= ready) {
                player.getPersistentData().putLong("modeminecraft.drink", now + 1200);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 0));
                player.getFoodData().eat(1, 0.3f);
                done(level, pos, SoundEvents.GENERIC_DRINK, 1f);
            } else {
                done(level, pos, SoundEvents.BOTTLE_EMPTY, 1f);
            }
        } else if (COOKING.contains(id)) {
            done(level, pos, SoundEvents.FURNACE_FIRE_CRACKLE, 1f);
            server.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0.01);
        } else if (SOUNDS.containsKey(id)) {
            done(level, pos, SOUNDS.get(id), 0.6f + level.random.nextFloat() * 0.9f);
            server.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5, 1, 0, 0, 0, level.random.nextFloat());
        } else if (id.equals("wall_extinguisher")) {
            done(level, pos, SoundEvents.FIRE_EXTINGUISH, 0.8f);
            server.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1, player.getZ(), 60, 1.2, 0.6, 1.2, 0.05);
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, -2, -4), pos.offset(4, 2, 4))) {
                if (level.getBlockState(p).getBlock() instanceof BaseFireBlock) {
                    level.removeBlock(p, false);
                }
            }
            for (var entity : level.getEntities(null, new AABB(pos).inflate(4))) {
                entity.clearFire();
            }
        } else if (id.contains("clock") || id.equals("sundial_stele") || id.equals("sundial_hourglass")) {
            long t = (level.getDayTime() + 6000) % 24000;
            say(player, Component.translatable("message.modeminecraft.deco.time", String.format("%02d:%02d", t / 1000, t % 1000 * 60 / 1000)));
        } else if (id.contains("calendar")) {
            say(player, Component.translatable("message.modeminecraft.deco.day", level.getDayTime() / 24000 + 1));
        } else if (id.equals("rain_gauge_post") || id.equals("wind_sock") || id.equals("wind_banner_pole")) {
            say(player, Component.translatable("message.modeminecraft.deco.weather_" + (level.isThundering() ? "storm" : level.isRaining() ? "rain" : "clear")));
        } else if (id.equals("dartboard") || id.equals("ping_pong_table") || id.equals("billiard_table") || id.equals("foosball_table")
                || id.equals("arcade_cabinet") || id.equals("punching_bag") || id.equals("basketball_hoop")) {
            say(player, Component.translatable("message.modeminecraft.deco.score", level.random.nextInt(101)));
            done(level, pos, SoundEvents.NOTE_BLOCK_HAT.value(), 1.4f);
        } else if (id.contains("computer") || id.contains("console") || id.contains("server_rack") || id.contains("terminal")
                || id.contains("radar_screen")) {
            done(level, pos, fr.modeminecraft.audio.Audio.event("prop.console_boot"), 1f);
            say(player, state.getBlock().getName());
        } else {                                                                 // à défaut : on l'examine
            say(player, state.getBlock().getName());
            done(level, pos, state.getSoundType(level, pos, player).getHitSound(), 1f);
        }
        return InteractionResult.CONSUME;
    }

    private static final Set<String> BOATS = set("canoe pedalo moored_rowboat");

    private static void launch(ServerLevel level, BlockPos pos, Player player) {
        var boat = new net.minecraft.world.entity.vehicle.Boat(level, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5);
        boat.setYRot(player.getYRot());
        level.removeBlock(pos, false);
        level.addFreshEntity(boat);
        player.startRiding(boat);
        done(level, pos, SoundEvents.BOAT_PADDLE_WATER, 1f);
    }

    private static void say(Player player, Component text) {
        player.displayClientMessage(text, true);
    }

    private static void sit(ServerLevel level, BlockPos pos, BlockState state, Player player, double height) {
        if (player.isPassenger() || !level.getEntitiesOfClass(SeatEntity.class, new AABB(pos)).isEmpty()) {
            return;
        }
        Direction front = state.hasProperty(FacingDecoBlock.FACING) ? state.getValue(FacingDecoBlock.FACING) : Direction.NORTH;
        SeatEntity seat = new SeatEntity(ModEntities.SEAT.get(), level);
        seat.moveTo(pos.getX() + 0.5, pos.getY() + height, pos.getZ() + 0.5, front.toYRot(), 0);
        level.addFreshEntity(seat);
        player.setYRot(front.toYRot());
        player.startRiding(seat);
    }
}
