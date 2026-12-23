package fr.modeminecraft.scenario;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.bot.Disguise;
import fr.modeminecraft.entity.bot.FactionRelations;
import fr.modeminecraft.entity.bot.HumanBotEntity;
import fr.modeminecraft.nuclear.NuclearExplosion;
import fr.modeminecraft.registry.ModItems;
import fr.modeminecraft.registry.ModSounds;
import fr.modeminecraft.registry.ModStructures;
import fr.modeminecraft.world.city.CityPlanner;
import fr.modeminecraft.world.city.OutpostBuildings;
import fr.modeminecraft.world.city.OutpostPiece;
import fr.modeminecraft.world.road.BorderPost;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Fonctions des sites isolés : pupitre du silo (lancer la frappe finale depuis le sien, saboter celui de l'ennemi),
 * table de commandement du bunker (le prendre d'assaut), documents du laboratoire secret, contrôle des papiers aux
 * postes frontière.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID)
public final class OutpostOps {
    private OutpostOps() {}

    private static final int LAUNCH_TICKS = 300, LIFTOFF = 120;

    /** Barrières ouvertes après un contrôle, à refermer. */
    private record Opened(ServerLevel level, BlockPos pos, long closeAt) {}

    private static final List<Opened> OPENED = new ArrayList<>();

    /** Centre du site le plus proche de ce genre (« silo_us », « bunker_soviet », « secret_lab »), ou null. */
    static BlockPos nearest(ServerLevel level, String id, BlockPos from) {
        var holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getHolder(ResourceKey.create(Registries.STRUCTURE, ModeMinecraft.id(
                        level.getChunkSource().getGenerator() instanceof fr.modeminecraft.world.map.MapChunkGenerator ? "map_" + id : id)));
        if (holder.isEmpty()) {
            return null;
        }
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(holder.get()), from, 60, false);
        if (found == null) {
            return null;
        }
        var cp = new net.minecraft.world.level.ChunkPos(found.getFirst());
        return new BlockPos(cp.getMiddleBlockX(), from.getY(), cp.getMiddleBlockZ());
    }

    private static CompoundTag store(ServerLevel level) {
        ScenarioData d = ScenarioData.get(level);
        CompoundTag t = d.global.getCompound("Outposts");
        d.global.put("Outposts", t);
        d.setDirty();
        return t;
    }

    private static void say(ServerPlayer p, String key, ChatFormatting colour, Object... args) {
        p.sendSystemMessage(Component.translatable("message.modeminecraft." + key, args).withStyle(colour));
    }

    // ------------------------------------------------------------------ interactions
    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        boolean gate = isBarrier(state);
        boolean lectern = state.is(Blocks.LECTERN) && event.getHand() == InteractionHand.MAIN_HAND;
        if (!gate && !lectern) {
            return;
        }
        if (lectern) {
            StructureStart start = level.structureManager().getStructureWithPieceAt(pos, ModStructures.OUTPOSTS);
            if (start.isValid() && start.getPieces().get(0) instanceof OutpostPiece piece) {
                if (console(p, level, piece, pos)) {
                    handled(event);
                }
                return;
            }
        }
        BorderPost post = BorderPost.at(CityPlanner.Env.of(level), pos);
        if (post == null) {
            return;
        }
        if (gate) {
            if (!p.isCreative()) {
                p.displayClientMessage(Component.translatable("message.modeminecraft.border.locked").withStyle(ChatFormatting.RED), true);
                handled(event);
            }
        } else {
            control(p, level, post);
            handled(event);
        }
    }

    private static void handled(PlayerInteractEvent.RightClickBlock event) {
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    private static boolean isBarrier(BlockState s) {
        return s.is(Blocks.MANGROVE_FENCE_GATE) || s.is(Blocks.BIRCH_FENCE_GATE);
    }

    /** Barrière forcée : alerte au poste. */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer p) || p.isCreative() || !isBarrier(event.getState())
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BorderPost post = BorderPost.at(CityPlanner.Env.of(level), event.getPos());
        if (post != null) {
            alarm(p, level, post);
        }
    }

    private static Side campOf(boolean soviet) {
        return soviet ? Side.SOVIET : Side.US;
    }

    private static void alarm(ServerPlayer p, ServerLevel level, BorderPost post) {
        // les siens ne tirent pas sur lui ; les autres se souviennent de l'affront
        FactionRelations.markHostile(p.getUUID(), campOf(post.soviet()).ally, level.getGameTime());
        level.playSound(null, p.blockPosition(), ModSounds.RADIO_CALL_CUT.get(), SoundSource.HOSTILE, 1.5f, 0.7f);
        say(p, "border.alarm", ChatFormatting.RED);
    }

    private static void control(ServerPlayer p, ServerLevel level, BorderPost post) {
        Side side = Scenario.side(p), camp = campOf(post.soviet());
        boolean ally = side == null || side == camp && !FactionRelations.isHostile(p.getUUID(), camp.ally, level.getGameTime());
        boolean disguised = Disguise.worn(p) == (post.soviet() ? Disguise.Outfit.SOVIET : Disguise.Outfit.SPECIAL_FORCES);
        if (!ally && !disguised) {
            alarm(p, level, post);
            return;
        }
        say(p, ally ? "border.pass" : "border.disguised", ChatFormatting.GREEN);
        for (BlockPos at : BlockPos.betweenClosed(post.x() - 4, post.y(), post.z() - 4, post.x() + 4, post.y(), post.z() + 4)) {
            BlockState s = level.getBlockState(at);
            if (isBarrier(s)) {
                level.setBlock(at, s.setValue(FenceGateBlock.OPEN, true), 2);
                OPENED.add(new Opened(level, at.immutable(), level.getGameTime() + 300));
            }
        }
        level.playSound(null, new BlockPos(post.x(), post.y(), post.z()), SoundEvents.FENCE_GATE_OPEN, SoundSource.BLOCKS, 1f, 0.8f);
    }

    /** Pupitre d'un site isolé ; false si ce lutrin n'est pas le sien. */
    private static boolean console(ServerPlayer p, ServerLevel level, OutpostPiece piece, BlockPos pos) {
        String kind = piece.kind();
        Side side = Scenario.side(p);
        int[] local = kind.startsWith("silo") ? OutpostBuildings.SILO_CONSOLE
                : kind.startsWith("bunker") ? OutpostBuildings.BUNKER_CONSOLE : OutpostBuildings.LAB_CONSOLE;
        if (!pos.equals(piece.world(local))) {
            return false;
        }
        if (side == null) {
            say(p, "outpost.civilian", ChatFormatting.GRAY);
            return true;
        }
        String key = piece.world(new int[]{0, 0, 0}).asLong() + "";
        if (kind.equals("secret_lab")) {
            documents(p, level, key);
            return true;
        }
        Side owner = campOf(kind.endsWith("soviet"));
        if (owner != side && guards(level, pos, owner) > 0) {
            say(p, "outpost.guards", ChatFormatting.RED, guards(level, pos, owner));
        } else if (kind.startsWith("silo")) {
            if (owner == side) {
                launch(p, level, piece, key);
            } else {
                sabotage(p, level, piece, key);
            }
        } else if (owner == side) {
            resupply(p, level, key);
        } else {
            capture(p, level, key);
        }
        return true;
    }

    private static int guards(ServerLevel level, BlockPos console, Side owner) {
        return level.getEntitiesOfClass(HumanBotEntity.class, new AABB(console).inflate(8, 2, 6),
                b -> b.isAlive() && b.faction() == owner.ally).size();
    }

    private static void documents(ServerPlayer p, ServerLevel level, String key) {
        boolean wanted = Missions.entry(p, Missions.Mission.LABORATORY.id()) != null;
        CompoundTag store = store(level);
        if (Missions.count(p, ModItems.LAB_DOCUMENTS.get()) > 0 || store.getBoolean(key) && !wanted) {
            say(p, "lab.empty", ChatFormatting.GRAY);
            return;
        }
        store.putBoolean(key, true);
        Missions.give(p, new ItemStack(ModItems.LAB_DOCUMENTS.get()));
        level.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.8f);
        say(p, wanted ? "lab.stolen" : "lab.found", ChatFormatting.GOLD);
    }

    private static void capture(ServerPlayer p, ServerLevel level, String key) {
        CompoundTag entry = Missions.entry(p, Missions.Mission.BUNKER.id());
        CompoundTag store = store(level);
        boolean first = !store.getBoolean(key);
        store.putBoolean(key, true);
        level.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.8f);
        if (entry != null) {
            say(p, "bunker.taken", ChatFormatting.GOLD);
            Missions.complete(p, entry, Missions.Mission.BUNKER);
        } else if (first) {
            say(p, "bunker.taken", ChatFormatting.GOLD);
            Missions.give(p, Missions.item("he_shell", 3), Missions.item("ap_i_belt", 1));
            Reputation.add(p, 100, "rep.modeminecraft.bunker");
        } else {
            say(p, "bunker.empty", ChatFormatting.GRAY);
        }
    }

    private static void resupply(ServerPlayer p, ServerLevel level, String key) {
        CompoundTag x = Scenario.record(p).extra;
        long now = level.getGameTime();
        if (x.getLong("BunkerSupply") > now) {
            say(p, "bunker.later", ChatFormatting.GRAY);
            return;
        }
        x.putLong("BunkerSupply", now + 24000);
        ScenarioData.get(level).setDirty();
        Missions.give(p, Missions.item("ammo_box_50", 2), new ItemStack(ModItems.MILITARY_RATION.get(), 4),
                new ItemStack(ModItems.BANDAGE.get(), 3));
        say(p, "bunker.supply", ChatFormatting.GREEN);
    }

    private static void sabotage(ServerPlayer p, ServerLevel level, OutpostPiece piece, String key) {
        CompoundTag store = store(level);
        if (store.getBoolean(key)) {
            say(p, "silo.dead", ChatFormatting.GRAY);
            return;
        }
        store.putBoolean(key, true);
        for (int[] c : fr.modeminecraft.world.city.SiloSite.missileCells()) {
            if (c[1] > -16 || (c[0] + c[1] + c[2]) % 3 == 0) {
                level.setBlock(piece.world(c), c[1] > -16 ? Blocks.AIR.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState(), 2);
            }
        }
        BlockPos mouth = piece.world(new int[]{24, -4, 24});
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, mouth.getX() + 0.5, mouth.getY(), mouth.getZ() + 0.5, 3, 2, 3, 2, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, mouth.getX() + 0.5, mouth.getY() + 3, mouth.getZ() + 0.5, 200, 3, 4, 3, 0.05);
        level.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 2f, 0.6f);
        say(p, "silo.sabotaged", ChatFormatting.GOLD);
        EnemyNuke.setback(p, 25);
        Reputation.add(p, 150, "rep.modeminecraft.silo");
    }

    private static void launch(ServerPlayer p, ServerLevel level, OutpostPiece piece, String key) {
        CompoundTag entry = Missions.entry(p, Missions.Mission.FINAL_STRIKE.id());
        CompoundTag store = store(level);
        if (store.getBoolean(key)) {
            say(p, "silo.empty", ChatFormatting.GRAY);
            return;
        }
        boolean soviet = piece.kind().endsWith("soviet");
        if (entry == null || !entry.getBoolean("HasTarget") || Missions.count(p, ModItems.NUCLEAR_BOMB.get()) == 0) {
            say(p, "silo.codes", ChatFormatting.GRAY);
            // sans codes de tir, le pupitre sert à l'exercice : ouvrir ou refermer la trappe
            BlockPos base = piece.world(new int[]{0, 0, 0});
            fr.modeminecraft.world.city.SiloSite.hatch(level, base, soviet,
                    fr.modeminecraft.world.city.SiloSite.hatchClosed(level, base, soviet));
            return;
        }
        Missions.take(p, ModItems.NUCLEAR_BOMB.get(), 1);
        store.putBoolean(key, true);
        CompoundTag t = new CompoundTag();
        t.putUUID("Owner", p.getUUID());
        t.putLong("Start", level.getGameTime());
        t.putLong("Silo", piece.world(new int[]{24, 0, 24}).asLong());
        t.putLong("Base", piece.world(new int[]{0, 0, 0}).asLong());
        t.putBoolean("Soviet", soviet);
        t.putInt("TX", entry.getInt("TX"));
        t.putInt("TZ", entry.getInt("TZ"));
        ListTag list = store.getList("Launches", Tag.TAG_COMPOUND);
        list.add(t);
        store.put("Launches", list);
        Cinematics.play(p, "final", 0, 0, 0, 0);
        say(p, "silo.launch", ChatFormatting.RED);
    }

    // ------------------------------------------------------------------ suite dans le temps
    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        long t = event.getServer().overworld().getGameTime();
        OPENED.removeIf(o -> {
            if (o.level().getGameTime() < o.closeAt()) {
                return o.level().getServer() != event.getServer();
            }
            BlockState s = o.level().getBlockState(o.pos());
            if (isBarrier(s)) {
                o.level().setBlock(o.pos(), s.setValue(FenceGateBlock.OPEN, false), 2);
            }
            return true;
        });
        ServerLevel level = event.getServer().overworld();
        CompoundTag outposts = ScenarioData.get(level).global.getCompound("Outposts");
        if (t % 2 != 0 || !outposts.contains("Launches")) {
            return;
        }
        ListTag list = outposts.getList("Launches", Tag.TAG_COMPOUND);
        for (int i = list.size() - 1; i >= 0; i--) {
            if (flight(level, list.getCompound(i))) {
                list.remove(i);
                ScenarioData.get(level).setDirty();
            }
        }
    }

    /** Vol du missile depuis le silo ; true quand la frappe a eu lieu. */
    private static boolean flight(ServerLevel level, CompoundTag t) {
        long age = level.getGameTime() - t.getLong("Start");
        BlockPos silo = BlockPos.of(t.getLong("Silo"));
        double x = silo.getX() + 0.5, z = silo.getZ() + 0.5;
        if (age < LIFTOFF) {
            BlockPos base = BlockPos.of(t.getLong("Base"));
            fr.modeminecraft.world.city.SiloSite.beacons(level, base, age % 10 < 5);
            if (age % 40 == 0) {
                level.playSound(null, silo, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 6f, 0.5f);
            }
            if (age >= 40) {
                fr.modeminecraft.world.city.SiloSite.hatch(level, base, t.getBoolean("Soviet"), true);
            }
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, silo.getY(), z, 8, 3, 0.5, 3, 0.02);
            if (age % 20 == 0) {
                level.playSound(null, silo, SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.BLOCKS, 4f, 0.6f);
            }
            return false;
        }
        if (!t.getBoolean("Lifted")) {
            t.putBoolean("Lifted", true);
            BlockPos base = BlockPos.of(t.getLong("Base"));
            fr.modeminecraft.world.city.SiloSite.beacons(level, base, true);
            for (BlockPos cell : BlockPos.betweenClosed(base.offset(22, -35, 22), base.offset(26, -2, 26))) {
                level.setBlock(cell, Blocks.AIR.defaultBlockState(), 2);
            }
            level.playSound(null, silo, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 8f, 0.4f);
        }
        if (age < LAUNCH_TICKS) {
            double y = silo.getY() - 10 + Math.pow(age - LIFTOFF, 1.6) * 0.06;
            level.sendParticles(ParticleTypes.FLAME, x, y, z, 60, 0.6, 2, 0.6, 0.05);
            level.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, x, y - 4, z, 12, 1, 2, 1, 0.01);
            return false;
        }
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(t.getUUID("Owner"));
        if (owner == null) {
            return false;                                           // la frappe attend son auteur
        }
        int tx = t.getInt("TX"), tz = t.getInt("TZ");
        level.getChunk(tx >> 4, tz >> 4);
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, tx, tz);
        NuclearExplosion.start(level, new BlockPos(tx, ground, tz), owner);
        return true;
    }
}
