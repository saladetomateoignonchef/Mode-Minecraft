package fr.modeminecraft.winter;

import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.registry.ModItems;
import fr.modeminecraft.registry.ModSounds;
import fr.modeminecraft.scenario.Missions;
import fr.modeminecraft.scenario.Scenario;
import fr.modeminecraft.scenario.Side;
import fr.modeminecraft.space.EvaSuitItem;
import fr.modeminecraft.world.city.LaunchComplex;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Déroulement de l'Acte II : l'hiver nucléaire et le programme spatial. Une seule campagne par monde, partagée par tous les
 * joueurs : quinze quêtes, le pas de tir qui grandit, les scientifiques qui arrivent, puis le décollage vers la Lune.
 */
public final class Campaign {
    private static final int DEICE_TICKS = 1800, AIRLOCK_TICKS = 200;

    private Campaign() {}

    private static ServerLevel overworld(MinecraftServer server) {
        return server.overworld();
    }

    static CampaignData data(ServerPlayer p) {
        return CampaignData.get(p.serverLevel());
    }

    public static boolean active(ServerLevel level) {
        return CampaignData.get(level).active;
    }

    // ------------------------------------------------------------------ messages
    private static Component name(CampaignData d, Role role) {
        return Component.translatable("entity.modeminecraft.campaign." + role.id());
    }

    private static void say(ServerLevel level, Role role, Component text) {
        CampaignData d = CampaignData.get(level);
        MutableComponent line = Component.literal("« ").append(name(d, role)).append(" » ").withStyle(ChatFormatting.AQUA)
                .append(Component.empty().append(text).withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            p.sendSystemMessage(line);
        }
    }

    private static void radio(ServerLevel level, Role role, String key, Object... args) {
        say(level, role, Component.translatable(key, args));
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            p.playNotifySound(ModSounds.EVA_QUINDAR.get(), SoundSource.PLAYERS, 0.8f, 1f);
        }
    }

    private static void bar(ServerPlayer p, String key, Object... args) {
        p.displayClientMessage(Component.translatable(key, args), true);
    }

    // ------------------------------------------------------------------ départ, administration
    public static void start(ServerPlayer p, Boolean soviet) {
        ServerLevel level = overworld(p.server);
        CampaignData d = CampaignData.get(level);
        if (d.active) {
            return;
        }
        Side side = Scenario.side(p);
        d.active = true;
        d.soviet = soviet != null ? soviet : side == Side.SOVIET;
        d.quest = 0;
        d.step = 0;
        d.accepted = false;
        d.launched = false;
        d.winterStage = 1;
        d.rocketStage = 0;
        d.pad = null;
        d.target = null;
        d.progress = new CompoundTag();
        d.npcs = new CompoundTag();
        BlockPos at = p.blockPosition().relative(p.getDirection(), 3);
        d.start = p.level() == level ? new BlockPos(at.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()), at.getZ())
                : level.getSharedSpawnPos();
        d.setDirty();
        for (ServerPlayer o : level.getServer().getPlayerList().getPlayers()) {
            o.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
                    Component.translatable("campaign.modeminecraft.title").withStyle(ChatFormatting.GRAY)));
            o.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(
                    Component.translatable("campaign.modeminecraft.subtitle." + (d.soviet ? "urss" : "us"))));
        }
        radio(level, Role.OFFICER, "campaign.modeminecraft.intro." + (d.soviet ? "urss" : "us"));
        ensureNpcs(level, d);
        sync(level);
    }

    public static void stop(ServerLevel level) {
        CampaignData d = CampaignData.get(level);
        d.active = false;
        d.winterStage = 0;
        d.setDirty();
        sync(level);
    }

    /** Termine la quête en cours sans la jouer (commande d'administration). */
    public static void skip(ServerPlayer p) {
        ServerLevel level = overworld(p.server);
        CampaignData d = CampaignData.get(level);
        Quest q = d.current();
        if (q == null) {
            return;
        }
        if (d.pad == null) {
            BlockPos at = p.blockPosition();
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
            d.pad = new BlockPos(at.getX() - 45, y, at.getZ() - 45);
        }
        removeTargets(level, d);
        complete(level, d, q);
    }

    // ------------------------------------------------------------------ discussions
    static void talk(ServerPlayer p, CampaignNpc npc) {
        ServerLevel level = overworld(p.server);
        CampaignData d = CampaignData.get(level);
        Role role = npc.role();
        Quest q = d.current();
        if (q == null) {
            say(level, role, Component.translatable(d.launched ? "campaign.modeminecraft.after_launch" : "campaign.modeminecraft.flavor." + role.id()));
            return;
        }
        boolean concerned = q.giver == role || q == Quest.LAUNCH && role == Role.OFFICER;
        if (!concerned) {
            say(level, role, Component.translatable("campaign.modeminecraft.flavor." + role.id()));
            bar(p, "campaign.modeminecraft.see", name(d, q.giver));
            return;
        }
        if (!d.accepted) {
            accept(level, d, false);
        } else if (d.step >= q.steps.size()) {
            complete(level, d, q);
        } else {
            say(level, role, Component.translatable(q.key() + ".remind"));
        }
    }

    private static void accept(ServerLevel level, CampaignData d, boolean byRadio) {
        Quest q = d.current();
        d.accepted = true;
        d.step = 0;
        d.progress = new CompoundTag();
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            p.sendSystemMessage(Component.translatable("campaign.modeminecraft.quest", q.number(), Component.translatable(q.key()))
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
        if (byRadio) {
            radio(level, q.giver, q.key() + ".brief");
        } else {
            say(level, q.giver, Component.translatable(q.key() + ".brief"));
        }
        startStep(level, d);
        d.setDirty();
        sync(level);
    }

    private static void giveAll(ServerLevel level, ItemStack stack) {
        List<ServerPlayer> players = level.getServer().getPlayerList().getPlayers();
        if (!players.isEmpty()) {
            Missions.give(players.get(0), stack);
        }
    }

    private static BlockPos origin(CampaignData d) {
        return d.pad != null ? d.pad : d.start;
    }

    private static BlockPos center(CampaignData d) {
        return d.pad != null ? d.pad.offset(45, 0, 45) : d.start;
    }

    private static void startStep(ServerLevel level, CampaignData d) {
        Quest.Step s = d.currentStep();
        d.cachesPlaced = false;
        d.target = null;
        d.timer = 0;
        if (s == null) {
            return;
        }
        switch (s.type()) {
            case BEACON -> giveAll(level, new ItemStack(ModItems.SURVEY_BEACON.get()));
            case SALVAGE -> {
                d.target = CampaignSites.find(level, s.site(), d.soviet, center(d));
                if (s.site() == Quest.Site.RUINS) {
                    for (String piece : new String[]{"helmet", "chestplate", "leggings", "boots"}) {
                        giveAll(level, new ItemStack(ModItems.RAD_SUITS.get("nbc_suit_" + piece).get()));
                    }
                }
            }
            case INSTALL -> {
                for (SalvageKind kind : s.needs().keySet()) {
                    for (BlockPos at : installSpots(d, kind)) {
                        level.setBlock(at, salvage(kind, false), 3);
                    }
                    if (kind.item != null) {
                        giveAll(level, new ItemStack(ModItems.QUEST_ITEMS.get(kind).get(), s.needs().get(kind)));
                    }
                }
            }
            case STATIONS -> giveAll(level, new ItemStack(ModItems.WEATHER_BALLOON.get(), s.needs().get(SalvageKind.STATION)));
            case SUIT_TEST -> {
                for (var item : d.soviet
                        ? List.of(ModItems.EVA_HELMET_SOVIET, ModItems.EVA_CHESTPLATE_SOVIET, ModItems.EVA_LEGGINGS_SOVIET, ModItems.EVA_BOOTS_SOVIET)
                        : List.of(ModItems.EVA_HELMET_US, ModItems.EVA_CHESTPLATE_US, ModItems.EVA_LEGGINGS_US, ModItems.EVA_BOOTS_US)) {
                    giveAll(level, new ItemStack(item.get()));
                }
            }
            case DEICE -> {
                if (d.pad != null) {
                    level.setBlock(valveSpot(d), salvage(SalvageKind.FROZEN_VALVE, false), 3);
                }
            }
            default -> {}
        }
    }

    private static BlockState salvage(SalvageKind kind, boolean done) {
        return ModBlocks.SALVAGE_CACHE.get().defaultBlockState().setValue(SalvageBlock.KIND, kind).setValue(SalvageBlock.DONE, done);
    }

    /** Emplacements des installations du pas de tir (repère du complexe). */
    private static List<BlockPos> installSpots(CampaignData d, SalvageKind kind) {
        int[][] local = switch (kind) {
            case ANTENNA -> new int[][]{{26, 0, 20}, {64, 0, 34}, {30, 0, 50}};
            case CONSOLE -> new int[][]{{66, 0, 68}};
            case VALVE -> new int[][]{{33, 7, 40}, {36, 7, 42}, {33, 7, 24}};
            default -> new int[0][];
        };
        List<BlockPos> out = new ArrayList<>();
        for (int[] l : local) {
            out.add(origin(d).offset(l[0], l[1], l[2]));
        }
        return out;
    }

    private static BlockPos valveSpot(CampaignData d) {
        return d.pad.offset(35, 38, 32);                           // palier d'embarquement, au sommet de la tour
    }

    private static int count(CampaignData d, SalvageKind kind) {
        return d.progress.getInt(kind.getSerializedName());
    }

    private static boolean stepDone(CampaignData d, Quest.Step s) {
        for (Map.Entry<SalvageKind, Integer> need : s.needs().entrySet()) {
            if (count(d, need.getKey()) < need.getValue()) {
                return false;
            }
        }
        return true;
    }

    private static void nextStep(ServerLevel level, CampaignData d) {
        Quest q = d.current();
        d.step++;
        d.progress = new CompoundTag();
        if (d.step < q.steps.size()) {
            say(level, q.giver, Component.translatable(q.key() + ".next"));
            startStep(level, d);
        } else if (q == Quest.DEICE) {
            complete(level, d, q);                                   // radio : la validation est immédiate
            return;
        } else {
            radio(level, q.giver, "campaign.modeminecraft.report");
        }
        d.setDirty();
        sync(level);
    }

    /** Compte un élément obtenu ; true s'il était attendu. */
    private static boolean advance(ServerLevel level, CampaignData d, ServerPlayer p, SalvageKind kind) {
        Quest.Step s = d.accepted ? d.currentStep() : null;
        if (s == null || !s.needs().containsKey(kind) || count(d, kind) >= s.needs().get(kind)) {
            bar(p, "campaign.modeminecraft.not_needed");
            return false;
        }
        d.progress.putInt(kind.getSerializedName(), count(d, kind) + 1);
        d.setDirty();
        bar(p, "campaign.modeminecraft.progress", Component.translatable("salvage.modeminecraft." + kind.getSerializedName()),
                count(d, kind), s.needs().get(kind));
        if (stepDone(d, s)) {
            nextStep(level, d);
        } else {
            sync(level);
        }
        return true;
    }

    // ------------------------------------------------------------------ interactions avec le terrain
    static void use(ServerPlayer p, BlockPos pos, BlockState state) {
        ServerLevel level = p.serverLevel();
        CampaignData d = CampaignData.get(level);
        SalvageKind kind = state.getValue(SalvageBlock.KIND);
        if (!d.active || state.getValue(SalvageBlock.DONE) || level.dimension() != net.minecraft.world.level.Level.OVERWORLD) {
            return;
        }
        Quest.Step s = d.accepted ? d.currentStep() : null;
        if (s != null && s.site() == Quest.Site.RUINS && !fr.modeminecraft.nuclear.RadiationSuitItem.fullyProtected(p) && !p.isCreative()) {
            bar(p, "campaign.modeminecraft.need_nbc");
            return;
        }
        if (kind == SalvageKind.FROZEN_VALVE && d.timer < 0) {
            bar(p, "campaign.modeminecraft.deice_aborted");
            return;
        }
        if (kind == SalvageKind.CONSOLE && s != null && s.needs().containsKey(SalvageKind.ANTENNA)) {
            bar(p, "campaign.modeminecraft.antennas_first");
            return;
        }
        if (!advance(level, d, p, kind)) {
            return;
        }
        level.playSound(null, pos, kind.fixed() ? SoundEvents.PISTON_EXTEND : SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7f, 1.2f);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 16, 0.4, 0.3, 0.4, 0.1);
        level.setBlock(pos, kind.fixed() ? state.setValue(SalvageBlock.DONE, true) : Blocks.AIR.defaultBlockState(), 3);
        if (kind.item != null && !kind.fixed()) {
            Missions.give(p, new ItemStack(ModItems.QUEST_ITEMS.get(kind).get()));
        }
        if (kind == SalvageKind.ANTENNA) {
            take(p, ModItems.QUEST_ITEMS.get(kind).get(), 1);
        }
    }

    private static void take(ServerPlayer p, net.minecraft.world.item.Item item, int n) {
        for (int i = 0; i < p.getInventory().getContainerSize() && n > 0; i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st.is(item)) {
                int k = Math.min(n, st.getCount());
                st.shrink(k);
                n -= k;
            }
        }
    }

    static boolean placeBeacon(ServerPlayer p, BlockPos pos) {
        ServerLevel level = p.serverLevel();
        CampaignData d = CampaignData.get(level);
        Quest.Step s = d.accepted ? d.currentStep() : null;
        if (s == null || s.type() != Quest.Type.BEACON) {
            bar(p, "campaign.modeminecraft.not_needed");
            return false;
        }
        String refusal = CampaignSites.refuse(level, pos);
        if (refusal != null) {
            bar(p, "campaign.modeminecraft.refuse." + refusal);
            return false;
        }
        List<Integer> heights = new ArrayList<>();
        for (int dx = -40; dx <= 40; dx += 10) {
            for (int dz = -40; dz <= 40; dz += 10) {
                heights.add(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX() + dx, pos.getZ() + dz));
            }
        }
        java.util.Collections.sort(heights);
        d.pad = new BlockPos(pos.getX() - 45, heights.get(heights.size() / 2), pos.getZ() - 45);
        level.setBlock(pos, salvage(SalvageKind.STATION, true), 3);
        RandomSource r = level.getRandom();
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + r.nextDouble() * 0.6, dist = 5 + r.nextDouble() * 7;
            BlockPos at = CampaignSites.spot(level, pos.offset((int) Math.round(Math.cos(a) * dist), 0, (int) Math.round(Math.sin(a) * dist)), r, 1, false);
            level.setBlock(at, salvage(SalvageKind.DEBRIS, false), 3);
        }
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1f, 1f);
        radio(level, Role.OFFICER, "campaign.modeminecraft.beacon");
        nextStep(level, d);
        ensureNpcs(level, d);
        return true;
    }

    static boolean deployStation(ServerPlayer p, BlockPos pos) {
        ServerLevel level = p.serverLevel();
        CampaignData d = CampaignData.get(level);
        Quest.Step s = d.accepted ? d.currentStep() : null;
        if (s == null || s.type() != Quest.Type.STATIONS || level.dimension() != net.minecraft.world.level.Level.OVERWORLD) {
            bar(p, "campaign.modeminecraft.not_needed");
            return false;
        }
        ListTag stations = d.progress.getList("At", net.minecraft.nbt.Tag.TAG_LONG);
        boolean near = Math.sqrt(pos.distSqr(center(d))) < 200;
        for (int i = 0; i < stations.size(); i++) {
            near |= Math.sqrt(pos.distSqr(BlockPos.of(((net.minecraft.nbt.LongTag) stations.get(i)).getAsLong()))) < 200;
        }
        if (near) {
            bar(p, "campaign.modeminecraft.station_far");
            return false;
        }
        level.setBlock(pos, salvage(SalvageKind.STATION, true), 3);
        for (int y = 1; y <= 12; y++) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + y, pos.getZ() + 0.5, 2, 0.1, 0.3, 0.1, 0.01);
        }
        stations.add(net.minecraft.nbt.LongTag.valueOf(pos.asLong()));
        d.progress.put("At", stations);
        advance(level, d, p, SalvageKind.STATION);
        return true;
    }

    // ------------------------------------------------------------------ récompenses
    private static void complete(ServerLevel level, CampaignData d, Quest q) {
        say(level, q.giver, Component.translatable(q.key() + ".done"));
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6f, 1f);
            for (Quest.Step s : q.steps) {
                for (var need : s.needs().entrySet()) {
                    if (need.getKey().item != null) {
                        take(p, ModItems.QUEST_ITEMS.get(need.getKey()).get(), need.getValue());
                    }
                }
            }
        }
        reward(level, d, q);
        d.quest++;
        d.step = 0;
        d.accepted = false;
        d.progress = new CompoundTag();
        d.target = null;
        Quest next = d.current();
        if (next != null) {
            d.winterStage = next.phase;
            ensureNpcs(level, d);
            if (next == Quest.DEICE || next == Quest.LAUNCH) {
                accept(level, d, true);
            }
        }
        d.setDirty();
        sync(level);
    }

    private static void reward(ServerLevel level, CampaignData d, Quest q) {
        BlockPos pad = d.pad;
        if (pad == null) {
            return;
        }
        switch (q) {
            case REQUISITION -> stage(level, d, 1);
            case STEEL -> LaunchComplex.part(level, pad, d.soviet, "table");
            case POWER -> LaunchComplex.part(level, pad, d.soviet, "power");
            case TOWER -> stage(level, d, 2);
            case RADARS -> LaunchComplex.part(level, pad, d.soviet, "radars");
            case ALLOYS -> LaunchComplex.part(level, pad, d.soviet, "rocket_body");
            case OFFSHORE -> stage(level, d, 3);
            case ZONE_ZERO -> stage(level, d, 4);
            case AIRLOCK -> {
                stage(level, d, 5);
                level.playSound(null, pad.offset(45, 7, 33), ModSounds.ROCKET_SIREN.get(), SoundSource.BLOCKS, 1f, 1f);
            }
            default -> {}
        }
    }

    private static void stage(ServerLevel level, CampaignData d, int stage) {
        LaunchComplex.build(level, d.pad, stage, d.soviet);
        d.rocketStage = stage;
        d.setDirty();
    }

    private static void removeTargets(ServerLevel level, CampaignData d) {
        if (d.pad == null) {
            return;
        }
        for (SalvageKind kind : new SalvageKind[]{SalvageKind.ANTENNA, SalvageKind.CONSOLE, SalvageKind.VALVE}) {
            for (BlockPos at : installSpots(d, kind)) {
                if (level.getBlockState(at).is(ModBlocks.SALVAGE_CACHE.get())) {
                    level.removeBlock(at, false);
                }
            }
        }
        if (level.getBlockState(valveSpot(d)).is(ModBlocks.SALVAGE_CACHE.get())) {
            level.removeBlock(valveSpot(d), false);
        }
    }

    // ------------------------------------------------------------------ décollage
    /** Allumage depuis le pas de tir : chaque scientifique annonce « GO ». */
    public static void onCountdown(ServerLevel level, BlockPos rocket) {
        CampaignData d = CampaignData.get(level);
        if (d.current() == Quest.LAUNCH && d.pad != null && rocket.distSqr(d.pad.offset(45, 7, 33)) < 16) {
            d.timer = 1;
            d.setDirty();
        }
    }

    public static void onLiftoff(ServerLevel level, BlockPos rocket) {
        CampaignData d = CampaignData.get(level);
        if (d.current() == Quest.LAUNCH && d.pad != null && rocket.distSqr(d.pad.offset(45, 7, 33)) < 16) {
            d.launched = true;
            d.quest = Quest.values().length;
            d.accepted = false;
            d.timer = 0;
            d.winterStage = 5;
            d.setDirty();
            radio(level, Role.DIRECTOR, "campaign.modeminecraft.liftoff");
            sync(level);
        }
    }

    // ------------------------------------------------------------------ surveillance
    static void tick(ServerLevel level) {
        CampaignData d = CampaignData.get(level);
        if (!d.active) {
            return;
        }
        long time = level.getGameTime();
        Quest.Step s = d.accepted ? d.currentStep() : null;
        if (s != null) {
            switch (s.type()) {
                case SUIT_TEST -> airlock(level, d);
                case DEICE -> deice(level, d);
                case SALVAGE -> {
                    if (!d.cachesPlaced && time % 20 == 0) {
                        placeCaches(level, d, s);
                    }
                }
                default -> {}
            }
        }
        if (d.current() == Quest.LAUNCH && d.timer > 0) {
            int t = d.timer++;
            Role[] go = {Role.ENGINEER, Role.CHEMIST, Role.BIOLOGIST, Role.PHYSICIST, Role.DIRECTOR, Role.OFFICER};
            if (t % 16 == 4 && t / 16 < go.length) {
                radio(level, go[t / 16], "campaign.modeminecraft.go." + go[t / 16].id());
            }
            if (t > 400) {
                d.timer = 0;
            }
        }
        if (d.launched && d.winterStage > 2 && d.timer == 0 && level.players().isEmpty()) {
            d.winterStage = 2;                                         // l'Arche partie, la tempête finit par se calmer
            d.setDirty();
        }
        if (time % 20 == 7) {
            ensureNpcs(level, d);
            sync(level);
        }
    }

    private static void placeCaches(ServerLevel level, CampaignData d, Quest.Step s) {
        if (d.target == null) {
            d.target = CampaignSites.find(level, s.site(), d.soviet, center(d));
        }
        boolean near = false;
        for (ServerPlayer p : level.players()) {
            near |= Math.hypot(p.getX() - d.target.getX(), p.getZ() - d.target.getZ()) < 80;
        }
        if (!near || !level.isPositionEntityTicking(d.target.atY(level.getSeaLevel()))) {
            return;
        }
        RandomSource r = level.getRandom();
        for (var need : s.needs().entrySet()) {
            for (int i = count(d, need.getKey()); i < need.getValue(); i++) {
                BlockPos at = CampaignSites.spot(level, d.target, r, 16, need.getKey() == SalvageKind.SCHEMATICS);
                if (!level.getBlockState(at.below()).isCollisionShapeFullBlock(level, at.below())) {
                    level.setBlock(at.below(), Blocks.SPRUCE_PLANKS.defaultBlockState(), 3);
                }
                level.setBlock(at, salvage(need.getKey(), false), 3);
            }
        }
        d.cachesPlaced = true;
        d.setDirty();
    }

    private static void airlock(ServerLevel level, CampaignData d) {
        if (d.pad == null) {
            return;
        }
        ServerPlayer inside = null;
        for (ServerPlayer p : level.players()) {
            BlockPos local = p.blockPosition().subtract(d.pad);
            if (local.getX() >= 67 && local.getX() <= 71 && local.getZ() >= 74 && local.getZ() <= 79 && local.getY() >= -1 && local.getY() <= 4) {
                inside = p;
            }
        }
        if (inside == null) {
            d.timer = 0;
            return;
        }
        if (!EvaSuitItem.sealed(inside)) {
            if (level.getGameTime() % 20 == 0) {
                bar(inside, "campaign.modeminecraft.airlock_suit");
            }
            d.timer = 0;
            return;
        }
        d.timer++;
        if (d.timer % 20 == 1) {
            bar(inside, "campaign.modeminecraft.airlock_test", d.timer * 100 / AIRLOCK_TICKS);
            level.playSound(null, inside.blockPosition(), ModSounds.EVA_HISS.get(), SoundSource.BLOCKS, 0.6f, 1f);
        }
        if (d.timer >= AIRLOCK_TICKS) {
            d.timer = 0;
            nextStep(level, d);
        }
    }

    /** Le chrono démarre quand un joueur s'engage dans la tour ; à zéro, le tir est suspendu et il faut redescendre. */
    private static void deice(ServerLevel level, CampaignData d) {
        if (d.pad == null) {
            return;
        }
        boolean high = false;
        for (ServerPlayer p : level.players()) {
            BlockPos local = p.blockPosition().subtract(d.pad);
            high |= local.getY() >= 14 && local.getX() >= 28 && local.getX() <= 45 && local.getZ() >= 26 && local.getZ() <= 40;
        }
        if (d.timer < 0) {
            d.timer = high ? -1 : 0;                                   // après un abandon, redescendre d'abord
            return;
        }
        if (d.timer == 0 && !high) {
            return;
        }
        if (d.timer == 0) {
            radio(level, Role.ENGINEER, "campaign.modeminecraft.deice_start", DEICE_TICKS / 20);
        }
        d.timer++;
        d.setDirty();
        if (d.timer % 20 == 0) {
            for (ServerPlayer p : level.players()) {
                bar(p, "campaign.modeminecraft.deice_timer", (DEICE_TICKS - d.timer) / 20);
                if (d.timer > DEICE_TICKS - 200) {
                    p.playNotifySound(ModSounds.EVA_ALARM.get(), SoundSource.PLAYERS, 0.7f, 1f);
                }
            }
        }
        if (d.timer >= DEICE_TICKS) {
            d.timer = -1;
            radio(level, Role.ENGINEER, "campaign.modeminecraft.deice_abort");
        }
    }

    // ------------------------------------------------------------------ PNJ
    private record Post(String slot, Role role, int[] local) {}

    private static List<Post> posts(CampaignData d) {
        List<Post> out = new ArrayList<>();
        int q = d.quest;
        boolean bunker = d.rocketStage >= 5;                           // évacuation : tout le monde au poste de tir
        out.add(new Post("officer", Role.OFFICER, bunker ? new int[]{54, 0, 70} : new int[]{34, 0, 60}));
        if (q >= 1) {
            out.add(new Post("director", Role.DIRECTOR, bunker ? new int[]{57, 0, 72} : new int[]{31, 0, 59}));
            out.add(new Post("technician0", Role.TECHNICIAN, bunker ? new int[]{53, 0, 77} : new int[]{28, 0, 63}));
            out.add(new Post("technician1", Role.TECHNICIAN, bunker ? new int[]{55, 0, 77} : new int[]{34, 0, 63}));
        }
        if (q >= 5) {
            out.add(new Post("engineer", Role.ENGINEER, bunker ? new int[]{59, 0, 72} : new int[]{34, 7, 40}));
            out.add(new Post("chemist", Role.CHEMIST, bunker ? new int[]{61, 0, 72} : new int[]{24, 0, 33}));
            out.add(new Post("operator0", Role.OPERATOR, new int[]{55, 0, 68}));
            out.add(new Post("operator1", Role.OPERATOR, new int[]{59, 0, 68}));
            out.add(new Post("operator2", Role.OPERATOR, new int[]{63, 0, 68}));
        }
        if (q >= 9) {
            out.add(new Post("biologist", Role.BIOLOGIST, bunker ? new int[]{58, 0, 75} : new int[]{27, 0, 71}));
        }
        if (q >= 11) {
            out.add(new Post("physicist", Role.PHYSICIST, new int[]{61, 0, 75}));
        }
        return out;
    }

    private static BlockPos place(ServerLevel level, CampaignData d, Post post) {
        if (d.pad != null && d.rocketStage >= 1) {
            return d.pad.offset(post.local()[0], post.local()[1], post.local()[2]);
        }
        BlockPos base = d.pad != null ? d.pad.offset(46, 0, 47) : d.start;        // avant le chantier : près de la balise
        if (!level.hasChunkAt(base)) {
            return base;
        }
        int x = base.getX() + (post.role() == Role.OFFICER ? 0 : 2);
        return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, base.getZ()), base.getZ());
    }

    static void ensureNpcs(ServerLevel level, CampaignData d) {
        for (Post post : posts(d)) {
            BlockPos at = place(level, d, post);
            if (!level.isPositionEntityTicking(at) || !level.areEntitiesLoaded(ChunkPos.asLong(at))) {
                continue;
            }
            CampaignNpc npc = d.npcs.hasUUID(post.slot()) && level.getEntity(d.npcs.getUUID(post.slot())) instanceof CampaignNpc n
                    && n.isAlive() ? n : null;
            if (npc == null) {
                npc = WinterRegistry.NPC.get().create(level);
                if (npc == null) {
                    continue;
                }
                npc.setup(post.role(), d.soviet, post.slot());
                npc.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                d.npcs.putUUID(post.slot(), npc.getUUID());
                d.setDirty();
                level.addFreshEntity(npc);
            } else if (npc.distanceToSqr(at.getX() + 0.5, at.getY(), at.getZ() + 0.5) > 4) {
                npc.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            }
            String mark = mark(d, post.role());
            Component label = Component.literal(mark.isEmpty() ? "" : mark + " ").append(name(d, post.role()))
                    .withStyle(mark.isEmpty() ? ChatFormatting.WHITE : ChatFormatting.GOLD);
            npc.setCustomName(label);
            npc.setCustomNameVisible(true);
        }
    }

    private static String mark(CampaignData d, Role role) {
        Quest q = d.current();
        if (q == null || !(q.giver == role || q == Quest.LAUNCH && role == Role.OFFICER)) {
            return "";
        }
        return !d.accepted ? "!" : d.step >= q.steps.size() ? "?" : "";
    }

    // ------------------------------------------------------------------ état envoyé aux joueurs
    static CompoundTag state(ServerLevel level) {
        CampaignData d = CampaignData.get(level);
        CompoundTag out = new CompoundTag();
        if (!d.active) {
            return out;
        }
        out.putInt("Winter", d.winterStage);
        Quest q = d.current();
        if (q == null) {
            return out;
        }
        out.putInt("Quest", q.number());
        ListTag lines = new ListTag();
        BlockPos target = null;
        Quest.Step s = d.accepted ? d.currentStep() : null;
        if (s == null) {
            CompoundTag line = new CompoundTag();
            line.putString("Key", d.accepted ? "campaign.modeminecraft.hud.report" : "campaign.modeminecraft.hud.talk");
            line.putString("Arg", "entity.modeminecraft.campaign." + q.giver.id());
            lines.add(line);
            for (Post post : posts(d)) {
                if (post.role() == q.giver) {
                    target = place(level, d, post);
                    break;
                }
            }
        } else {
            for (var need : s.needs().entrySet()) {
                CompoundTag line = new CompoundTag();
                line.putString("Key", "campaign.modeminecraft.hud.count");
                line.putString("Arg", "salvage.modeminecraft." + need.getKey().getSerializedName());
                line.putInt("Have", count(d, need.getKey()));
                line.putInt("Need", need.getValue());
                lines.add(line);
            }
            if (s.needs().isEmpty()) {
                CompoundTag line = new CompoundTag();
                line.putString("Key", "campaign.modeminecraft.hud." + s.type().name().toLowerCase(java.util.Locale.ROOT));
                lines.add(line);
            }
            target = switch (s.type()) {
                case SALVAGE -> d.target;
                case INSTALL -> center(d);
                case SUIT_TEST -> origin(d).offset(68, 0, 76);
                case DEICE -> d.pad == null ? null : valveSpot(d);
                case LAUNCH -> origin(d).offset(45, 37, 33);
                case CLEAR -> center(d);
                default -> null;
            };
        }
        out.put("Lines", lines);
        if (target != null) {
            out.put("Pos", NbtUtils.writeBlockPos(target));
        }
        return out;
    }

    static void sync(ServerLevel level) {
        CompoundTag state = state(level);
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            PacketDistributor.sendToPlayer(p, new CampaignSyncPayload(state));
        }
    }
}
