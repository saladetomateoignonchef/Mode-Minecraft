package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.MountedGunEntity;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.entity.bot.HumanBotEntity;
import fr.modeminecraft.entity.military.MilType;
import fr.modeminecraft.entity.military.MilVehicleEntity;
import fr.modeminecraft.item.BossCardItem;
import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.registry.ModEntities;
import fr.modeminecraft.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Construction des structures maritimes, chunk par chunk (même hasard dans tous les chunks). Repère local (u, v) :
 * plateforme et porte-avions : depuis le coin de l'emprise ; base navale : u le long de la côte (0 à 160), v de la
 * terre (v négatif, le quai) vers le large (le port), repère tourné selon la côte. y = 0 : niveau de la mer.
 */
public class NavalPiece extends StructurePiece {
    private final String kind;
    private final boolean soviet;
    private final int ox, oz, dir;
    private final long seed;
    private static final int[][] DIRS = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

    public NavalPiece(BoundingBox box, String kind, boolean soviet, int ox, int oz, int dir, long seed) {
        super(ModStructures.NAVAL_PIECE.get(), 0, box);
        this.kind = kind;
        this.soviet = soviet;
        this.ox = ox;
        this.oz = oz;
        this.dir = dir;
        this.seed = seed;
    }

    public NavalPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.NAVAL_PIECE.get(), tag);
        kind = tag.getString("Kind");
        soviet = tag.getBoolean("Soviet");
        ox = tag.getInt("OX");
        oz = tag.getInt("OZ");
        dir = tag.getInt("Dir");
        seed = tag.getLong("Seed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putString("Kind", kind);
        tag.putBoolean("Soviet", soviet);
        tag.putInt("OX", ox);
        tag.putInt("OZ", oz);
        tag.putInt("Dir", dir);
        tag.putLong("Seed", seed);
    }

    /** Repère local vers le monde (x, z). */
    static int[] toWorld(String kind, int ox, int oz, int dir, int u, int v) {
        if (!kind.equals("naval_base")) {
            return new int[]{ox + u, oz + v};
        }
        int[] land = DIRS[dir];
        int ax = -land[1], az = land[0];                                   // le long de la côte
        int du = u - 80, dv = 70 - v;                                      // v = 70 : centre du port ; v décroissant vers la terre
        return new int[]{ox + ax * du + land[0] * dv, oz + az * du + land[1] * dv};
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        int sea = generator.getSeaLevel();
        B b = new B(level, chunkBox, ox, sea, oz, RandomSource.create(seed), sea);
        R r = new R(b);
        switch (kind) {
            case "oil_rig" -> oilRig(r);
            case "carrier" -> carrier(r);
            default -> NavalBase.build(r, soviet);
        }
    }

    // ------------------------------------------------------------------ repère tourné
    final class R {
        final B b;

        R(B b) {
            this.b = b;
        }

        int[] d(int u, int v) {
            int[] w = toWorld(kind, ox, oz, dir, u, v);
            return new int[]{w[0] - ox, w[1] - oz};
        }

        boolean inside(int u, int y, int v) {
            int[] p = d(u, v);
            return b.inside(p[0], y, p[1]);
        }

        void set(int u, int y, int v, BlockState s) {
            int[] p = d(u, v);
            b.set(p[0], y, p[1], s);
        }

        void set(int u, int y, int v, Block s) {
            set(u, y, v, s.defaultBlockState());
        }

        BlockState get(int u, int y, int v) {
            int[] p = d(u, v);
            return b.get(p[0], y, p[1]);
        }

        void fill(int u0, int y0, int v0, int u1, int y1, int v1, BlockState s) {
            int[] a = d(u0, v0), c = d(u1, v1);
            b.fill(Math.min(a[0], c[0]), y0, Math.min(a[1], c[1]), Math.max(a[0], c[0]), y1, Math.max(a[1], c[1]), s);
        }

        void fill(int u0, int y0, int v0, int u1, int y1, int v1, Block s) {
            fill(u0, y0, v0, u1, y1, v1, s.defaultBlockState());
        }

        void walls(int u0, int y0, int v0, int u1, int y1, int v1, Block s) {
            fill(u0, y0, v0, u1, y1, v0, s);
            fill(u0, y0, v1, u1, y1, v1, s);
            fill(u0, y0, v0, u0, y1, v1, s);
            fill(u1, y0, v0, u1, y1, v1, s);
        }

        /** Pilier de `top` jusqu'au fond (à travers l'eau). */
        void pillar(int u, int v, int top, BlockState s) {
            if (!inside(u, top, v)) {
                return;
            }
            for (int y = top; y > -90; y--) {
                BlockState cur = get(u, y, v);
                if (y < top && !cur.isAir() && cur.getFluidState().isEmpty() && !cur.canBeReplaced()) {
                    break;
                }
                set(u, y, v, s);
            }
        }

        /** Terre-plein : terrain rasé au-dessus, comblé en dessous (jusqu'au fond), revêtement à y = top. */
        void flatten(int u0, int v0, int u1, int v1, int top, BlockState surface, BlockState under) {
            for (int u = u0; u <= u1; u++) {
                for (int v = v0; v <= v1; v++) {
                    if (!inside(u, top, v)) {
                        continue;
                    }
                    for (int y = top + 1; y <= top + 40; y++) {
                        if (!get(u, y, v).isAir()) {
                            set(u, y, v, Blocks.AIR.defaultBlockState());
                        }
                    }
                    set(u, top, v, surface);
                    for (int y = top - 1; y > -50; y--) {
                        BlockState cur = get(u, y, v);
                        if (!cur.isAir() && cur.getFluidState().isEmpty() && !cur.canBeReplaced() && !cur.is(net.minecraft.tags.BlockTags.LEAVES)
                                && !cur.is(net.minecraft.tags.BlockTags.LOGS)) {
                            break;
                        }
                        set(u, y, v, under);
                    }
                }
            }
        }

        BlockPos pos(int u, int y, int v) {
            int[] p = d(u, v);
            return b.pos(p[0], y, p[1]);
        }

        HumanBotEntity bot(int u, int y, int v, Faction f, BotRole role, int home) {
            int[] p = d(u, v);
            return b.bot(p[0], y, p[1], f, role, home);
        }

        void pair(int u, int y, int v, Faction f, int home) {
            int[] p = d(u, v);
            b.pair(p[0], y, p[1], f, home);
        }

        void turret(int u, int y, int v, MountedGunEntity.Kind k, float yaw, Faction f) {
            int[] p = d(u, v);
            b.turret(p[0], y, p[1], k, yaw, f);
        }

        void chest(int u, int y, int v, String loot) {
            int[] p = d(u, v);
            b.chest(p[0], y, p[1], Direction.NORTH, loot, false);
        }

        /** Lacet Minecraft d'un cap local (du, dv). */
        float yaw(int du, int dv) {
            int[] a = d(0, 0), c = d(du, dv);
            return (float) Math.toDegrees(Math.atan2(-(c[0] - a[0]), c[1] - a[1]));
        }

        /** Navire à flot (équipage de bots si crew > 0), port d'attache `home`. */
        MilVehicleEntity ship(int u, int v, MilType t, float yaw, Faction f, int crew, boolean moored, int hu, int hv) {
            if (!inside(u, 0, v)) {
                return null;
            }
            ServerLevel sl = b.level.getLevel();
            BlockPos p = pos(u, 0, v);
            MilVehicleEntity s = MilVehicleEntity.create(sl, t, p.getX() + 0.5, b.sea - 0.1 - t.draft(), p.getZ() + 0.5, yaw);
            s.fillAmmo(1f);
            s.setFuel(1f);
            s.moored = moored;
            s.navalHome = pos(hu, 0, hv);
            s.autoDefense = crew > 0;
            for (int i = 0; i < crew; i++) {
                HumanBotEntity bot = ModEntities.HUMAN_BOT.get().create(sl);
                if (bot == null) {
                    break;
                }
                bot.moveTo(p.getX() + 0.5, b.sea + 2, p.getZ() + 0.5, yaw, 0);
                bot.setup(f, i == 0 ? BotRole.OFFICER : BotRole.SOLDIER, b.er);
                bot.battle = true;
                bot.setPersistenceRequired();
                bot.finalizeSpawn(b.level, b.level.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null);
                bot.startRiding(s, true);
            }
            b.level.addFreshEntityWithPassengers(s);
            return s;
        }

        /**
         * Grand bâtiment au mouillage, au large : à l'échelle 1:1 il dépasse l'emprise de la structure, il est donc créé sur le
         * fil du serveur (et non pendant la génération du chunk) quand le chunk du point d'ancrage (au, av) est construit.
         */
        void anchored(int au, int av, int u, int v, MilType t, float yaw, Faction f, int crew, int hu, int hv) {
            if (!inside(au, 0, av)) {
                return;
            }
            ServerLevel sl = b.level.getLevel();
            BlockPos p = pos(u, 0, v), home = pos(hu, 0, hv);
            double sea = b.sea;
            long seed = b.er.nextLong();
            sl.getServer().execute(() -> {
                MilVehicleEntity s = MilVehicleEntity.create(sl, t, p.getX() + 0.5, sea - 0.1 - t.draft(), p.getZ() + 0.5, yaw);
                s.fillAmmo(1f);
                s.setFuel(1f);
                s.moored = true;
                s.navalHome = home;
                s.autoDefense = crew > 0;
                net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(seed);
                for (int i = 0; i < crew; i++) {
                    HumanBotEntity bot = ModEntities.HUMAN_BOT.get().create(sl);
                    if (bot == null) {
                        break;
                    }
                    bot.moveTo(p.getX() + 0.5, sea + 2, p.getZ() + 0.5, yaw, 0);
                    bot.setup(f, i == 0 ? BotRole.OFFICER : BotRole.SOLDIER, random);
                    bot.battle = true;
                    bot.setPersistenceRequired();
                    bot.startRiding(s, true);
                }
                sl.addFreshEntityWithPassengers(s);
            });
        }

        /** Chasseur garé sur le pont d'envol (place d'appontage mémorisée). */
        void jet(int u, int y, int v, MilType t, float yaw, int lu, int lv) {
            if (!inside(u, y, v)) {
                return;
            }
            BlockPos p = pos(u, y, v);
            MilVehicleEntity j = MilVehicleEntity.create(b.level.getLevel(), t, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw);
            j.fillAmmo(1f);
            j.setFuel(1f);
            j.carrierSpot = p;
            j.carrierYaw = yaw;
            j.carrierLaunch = pos(lu, y, lv);
            b.level.addFreshEntity(j);
        }
    }

    private static BlockState st(Block b) {
        return b.defaultBlockState();
    }

    /** Cuve cylindrique verticale. */
    private static void tank(R r, int cu, int cv, int y0, int h, int rad, Block wall, Block top) {
        for (int u = -rad; u <= rad; u++) {
            for (int v = -rad; v <= rad; v++) {
                double d = Math.sqrt(u * u + v * v);
                if (d <= rad + 0.3) {
                    r.fill(cu + u, y0, cv + v, cu + u, y0 + h - 1, cv + v, d > rad - 0.7 ? wall : Blocks.AIR);
                    r.set(cu + u, y0 + h, cv + v, top);
                }
            }
        }
    }

    // ================================================================== plateforme pétrolière offshore (64 x 64)
    /** Pont principal à 15 blocs au-dessus de la mer, pont des puits à 10 ; 4 caissons octogonaux jusqu'au fond. */
    private void oilRig(R r) {
        Faction f = Faction.OFFSHORE;
        BlockState deck = st(Blocks.GRAY_CONCRETE), grate = st(Blocks.IRON_TRAPDOOR), rail = st(Blocks.IRON_BARS);
        BlockState steel = st(Blocks.IRON_BLOCK), yellow = st(Blocks.YELLOW_CONCRETE), white = st(Blocks.WHITE_CONCRETE);
        BlockState lantern = st(Blocks.SEA_LANTERN);
        // caissons jaunes de 9 de diamètre, rouillés sous l'eau
        int[][] caissons = {{12, 12}, {51, 12}, {12, 51}, {51, 51}};
        for (int[] l : caissons) {
            for (int du = -4; du <= 4; du++) {
                for (int dv = -4; dv <= 4; dv++) {
                    int sum = Math.abs(du) + Math.abs(dv);
                    if (sum > 6) {
                        continue;
                    }
                    int u = l[0] + du, v = l[1] + dv;
                    boolean shell = Math.abs(du) == 4 || Math.abs(dv) == 4 || sum == 6;
                    r.pillar(u, v, -4, shell ? st(Math.floorMod(du * 3 + dv, 4) == 0 ? Blocks.BROWN_TERRACOTTA : Blocks.WAXED_EXPOSED_COPPER) : steel);
                    r.fill(u, -3, v, u, 14, v, shell ? yellow : st(Blocks.AIR));
                    r.set(u, -3, v, steel);
                }
            }
        }
        for (int y : new int[]{-6, 5}) {                                     // entretoises
            r.fill(17, y, 12, 46, y, 12, steel);
            r.fill(17, y, 51, 46, y, 51, steel);
            r.fill(12, y, 17, 12, y, 46, steel);
            r.fill(51, y, 17, 51, y, 46, steel);
        }
        for (int u = 28; u <= 36; u += 4) {                                  // tubes conducteurs jusqu'au fond
            for (int v = 28; v <= 36; v += 4) {
                r.pillar(u, v, 9, rail);
                r.set(u, 11, v, Blocks.WAXED_EXPOSED_CUT_COPPER);             // têtes de puits
                r.set(u, 12, v, Blocks.LIGHTNING_ROD);
            }
        }
        // pont des puits (y = 10) : passerelles en caillebotis
        r.fill(10, 10, 10, 53, 10, 53, grate);
        r.fill(26, 10, 26, 38, 10, 38, deck);
        r.walls(9, 11, 9, 54, 11, 54, Blocks.IRON_BARS);
        // quai d'embarquement au ras de l'eau, échelle jusqu'au pont principal
        r.fill(14, 1, 59, 49, 1, 68, deck);
        r.fill(14, 2, 68, 49, 2, 68, rail);
        for (int u = 16; u <= 48; u += 8) {
            r.pillar(u, 68, 0, steel);
            r.set(u, 2, 68, Blocks.OAK_FENCE);
        }
        r.fill(31, 2, 58, 31, 15, 58, steel);
        // pont principal y = 15 : béton, caillebotis, ligne jaune, garde-corps, puits de lumière
        r.fill(6, 15, 6, 57, 15, 57, deck);
        for (int u = 14; u < 50; u += 8) {
            r.fill(u, 15, 10, u + 1, 15, 53, grate);
        }
        r.walls(7, 15, 7, 56, 15, 56, Blocks.YELLOW_CONCRETE);
        r.walls(6, 16, 6, 57, 16, 57, Blocks.IRON_BARS);
        for (int u = 10; u <= 54; u += 8) {
            for (int v = 10; v <= 54; v += 8) {
                r.set(u, 15, v, lantern);
                r.set(u + 3, 14, v + 3, lantern);                            // sous le pont, pour les passerelles
            }
        }
        r.fill(31, 2, 59, 31, 15, 59, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        r.set(31, 16, 57, Blocks.AIR);
        for (int[] c : new int[][]{{8, 8}, {55, 8}, {8, 55}, {55, 55}, {32, 8}, {55, 32}}) {   // projecteurs
            r.fill(c[0], 16, c[1], c[0], 18, c[1], rail);
            r.set(c[0], 19, c[1], lantern);
        }
        // derrick en treillis de 28 blocs, tige de forage à travers le pont jusqu'à la mer
        r.fill(31, 11, 31, 32, 15, 32, st(Blocks.AIR));
        for (int y = 16; y <= 43; y++) {
            int h = Math.max(1, 5 - (y - 16) / 6);
            for (int[] k : new int[][]{{-h, -h}, {h + 1, -h}, {-h, h + 1}, {h + 1, h + 1}}) {
                r.set(31 + k[0], y, 31 + k[1], Blocks.RED_CONCRETE);
            }
            if (y % 4 == 3) {
                r.walls(31 - h, y, 31 - h, 32 + h, y, 32 + h, Blocks.IRON_BARS);
            }
        }
        r.fill(30, 44, 30, 33, 44, 33, steel);
        r.set(31, 45, 31, lantern);
        r.fill(32, 0, 32, 32, 43, 32, Blocks.CHAIN);
        // torchère inclinée et sa flamme
        for (int k = 0; k <= 14; k++) {
            r.fill(56 + k, 15 + k, 8 - k, 57 + k, 15 + k, 8 - k, steel);
            r.set(56 + k, 16 + k, 8 - k, rail);
        }
        r.set(71, 30, -6, Blocks.NETHERRACK);
        r.set(71, 31, -6, Blocks.FIRE);
        r.set(70, 30, -6, Blocks.CAMPFIRE);
        // cuves et conteneurs à manutentionner
        tank(r, 50, 16, 16, 8, 3, Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE);
        tank(r, 50, 26, 16, 8, 3, Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE);
        tank(r, 14, 16, 16, 6, 3, Blocks.ORANGE_CONCRETE, Blocks.GRAY_CONCRETE);
        for (int[] c : new int[][]{{41, 10, 0}, {43, 10, 1}, {41, 13, 1}, {22, 8, 0}, {24, 8, 1}}) {
            r.set(c[0], 16, c[1], fr.modeminecraft.registry.ModBlocks.realism(c[2] == 0 ? "crate_stack" : "oil_drum").defaultBlockState());
        }
        quarters(r);
        lifeboats(r);
        helideck(r);
        // deux grues hydrauliques pilotables, sur piédestal, flèche vers la mer
        for (int[] c : new int[][]{{54, 36, -90}, {9, 24, 90}}) {
            r.fill(c[0] - 1, 16, c[1] - 1, c[0] + 1, 16, c[1] + 1, deck);
            r.fill(c[0] - 1, 17, c[1] - 1, c[0] + 1, 20, c[1] + 1, st(Blocks.AIR));
            if (r.inside(c[0], 17, c[1])) {
                var crane = ModEntities.OFFSHORE_CRANE.get().create(r.b.level.getLevel());
                if (crane != null) {
                    BlockPos p = r.pos(c[0], 17, c[1]);
                    crane.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, c[2], 0);
                    crane.setTurret(c[2]);
                    r.b.level.addFreshEntity(crane);
                }
            }
        }
        // salle de commandement (boss) et salle des serveurs
        r.fill(36, 16, 40, 50, 20, 52, st(Blocks.GRAY_CONCRETE));
        r.fill(37, 16, 41, 49, 19, 51, st(Blocks.AIR));
        r.fill(43, 16, 40, 44, 17, 40, st(Blocks.AIR));
        for (int u = 38; u <= 48; u += 2) {
            r.set(u, 18, 52, Blocks.GLASS);
        }
        for (int u = 39; u <= 47; u += 4) {
            r.set(u, 20, 44, lantern);
            r.set(u, 20, 49, lantern);
        }
        r.set(40, 16, 49, Blocks.CARTOGRAPHY_TABLE);
        r.set(46, 16, 49, Blocks.LECTERN);
        r.fill(36, 16, 53, 50, 20, 57, st(Blocks.BLACK_CONCRETE));
        r.fill(37, 16, 54, 49, 19, 56, st(Blocks.AIR));
        for (int u = 38; u <= 48; u += 2) {
            r.fill(u, 16, 56, u, 18, 56, st(Blocks.POLISHED_BLACKSTONE));       // baies de serveurs
            r.set(u, 20, 55, lantern);
        }
        r.fill(43, 16, 52, 44, 17, 53, st(Blocks.AIR));
        r.bot(42, 16, 46, f, BotRole.OFFICER, 6);
        r.bot(42, 16, 46, f, BotRole.BOSS, 6);                              // Blackwater-01
        int[] vault = r.d(43, 46);
        BossVaults.build(r.b, vault[0], 16, vault[1], 8, false, BossCardItem.VaultType.OFFSHORE_VAULT);
        // défense : M2 aux quatre coins, gardes, tireurs d'élite sur l'hélipad
        r.turret(8, 16, 10, MountedGunEntity.Kind.M2, 135, f);
        r.turret(55, 16, 10, MountedGunEntity.Kind.M2, -135, f);
        r.turret(8, 16, 34, MountedGunEntity.Kind.M2, 90, f);
        r.turret(55, 16, 55, MountedGunEntity.Kind.M2, -45, f);
        r.pair(22, 16, 22, f, 14);
        r.pair(44, 16, 34, f, 14);
        r.pair(30, 16, 50, f, 10);
        r.pair(24, 2, 63, f, 10);
        r.bot(6, 31, 44, f, BotRole.SNIPER, 4);
        r.bot(12, 31, 52, f, BotRole.SNIPER, 4);
        r.chest(55, 16, 30, "offshore_supplies");
        r.chest(16, 11, 16, "offshore_supplies");
        // embarcations au quai sud : semi-rigide en patrouille, intercepteur et drone explosif amarrés
        float east = r.yaw(1, 0);
        r.ship(14, 76, MilType.RHIB, east, f, 2, false, 32, 32);
        r.ship(34, 76, MilType.INTERCEPTOR_BOAT, east, f, 0, true, 32, 32);
        r.ship(52, 75, MilType.EXPLOSIVE_USV, east, f, 0, true, 32, 32);
    }

    /** Quartiers d'habitation sur trois étages (mess, dortoir, radio) et leur enseigne. */
    private void quarters(R r) {
        BlockState white = st(Blocks.WHITE_CONCRETE), floor = st(Blocks.LIGHT_GRAY_CONCRETE), lantern = st(Blocks.SEA_LANTERN);
        r.fill(9, 16, 36, 23, 27, 55, white);
        for (int level = 0; level < 3; level++) {
            int y = 16 + level * 4;
            r.fill(10, y, 37, 22, y + 2, 54, st(Blocks.AIR));
            if (level > 0) {
                r.fill(10, y - 1, 37, 22, y - 1, 54, floor);
            }
            for (int v = 39; v <= 52; v += 3) {
                r.fill(9, y + 1, v, 9, y + 1, v + 1, st(Blocks.GLASS));
                r.fill(23, y + 1, v, 23, y + 1, v + 1, st(Blocks.GLASS));
            }
            for (int u = 13; u <= 19; u += 6) {
                for (int v = 40; v <= 52; v += 6) {
                    r.set(u, y + 3, v, lantern);
                }
            }
        }
        r.fill(23, 16, 45, 23, 17, 46, st(Blocks.AIR));                       // porte est
        r.fill(22, 16, 54, 22, 25, 54, Blocks.LADDER.defaultBlockState().setValue(
                net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        for (int u = 12; u <= 18; u += 3) {
            r.set(u, 16, 40, Blocks.SPRUCE_FENCE);                            // tables du mess
            r.set(u, 17, 40, Blocks.SPRUCE_PRESSURE_PLATE);
            r.set(u, 20, 40, Blocks.RED_BED);
            r.set(u, 20, 48, Blocks.WHITE_BED);
        }
        r.set(12, 24, 40, Blocks.CARTOGRAPHY_TABLE);
        r.set(15, 24, 40, fr.modeminecraft.registry.ModBlocks.realism("radio_console_us").defaultBlockState());
        r.chest(10, 16, 52, "offshore_supplies");
        r.chest(10, 24, 52, "military_crate");
        for (int part = 0; part < 4; part++) {                                // « PLATFORM ALPHA-01 », lu depuis l'est
            r.set(23, 26, 47 - part, fr.modeminecraft.registry.ModBlocks.RIG_SIGN.get().defaultBlockState()
                    .setValue(fr.modeminecraft.block.offshore.RigSignBlock.PART, part));
        }
    }

    /** Trois canots de sauvetage orange sur leurs rampes de mise à l'eau. */
    private void lifeboats(R r) {
        for (int u : new int[]{39, 45, 51}) {
            for (int k = 0; k < 7; k++) {
                int v = 59 + k, y = 16 - (k + 1) / 2;
                boolean tip = k == 0 || k == 6;
                r.fill(tip ? u : u - 1, y, v, tip ? u : u + 1, y, v, st(Blocks.ORANGE_CONCRETE));
                if (!tip) {
                    r.fill(u - 1, y + 1, v, u + 1, y + 1, v, st(k == 5 ? Blocks.BLACK_STAINED_GLASS : Blocks.ORANGE_CONCRETE));
                    r.set(u, y + 2, v, Blocks.ORANGE_TERRACOTTA);
                }
                r.set(u - 1, y - 1, v, Blocks.IRON_BARS);
                r.set(u + 1, y - 1, v, Blocks.IRON_BARS);
            }
            r.fill(u - 1, 15, 57, u + 1, 15, 58, st(Blocks.GRAY_CONCRETE));
        }
    }

    /** Héliport octogonal de 19 blocs en porte-à-faux : H, filets, feux verts et manche à air. */
    private void helideck(R r) {
        int cu = 8, cv = 48, y = 30;
        for (int du = -10; du <= 10; du++) {
            for (int dv = -10; dv <= 10; dv++) {
                int a = Math.abs(du), c = Math.abs(dv), sum = a + c;
                if (a <= 9 && c <= 9 && sum <= 13) {
                    boolean edge = a == 9 || c == 9 || sum == 13;
                    boolean h = (a >= 3 && a <= 4 && c <= 5) || (a <= 2 && c == 0);
                    r.set(cu + du, y, cv + dv, edge ? (Math.floorMod(du + dv, 4) == 0 ? Blocks.VERDANT_FROGLIGHT : Blocks.YELLOW_CONCRETE)
                            : h ? Blocks.WHITE_CONCRETE : Blocks.GREEN_CONCRETE);
                } else if (a <= 10 && c <= 10 && sum <= 15) {
                    r.set(cu + du, y, cv + dv, Blocks.IRON_TRAPDOOR);          // filets de sécurité
                }
            }
        }
        for (int[] p : new int[][]{{10, 42}, {10, 54}, {16, 42}, {16, 54}}) {
            r.fill(p[0], 28, p[1], p[0], 29, p[1], st(Blocks.IRON_BLOCK));
        }
        for (int k = 0; k < 6; k++) {                                          // jambes de force sous le porte-à-faux
            r.set(8 - k, 29 - (5 - k), 44, Blocks.IRON_BLOCK);
            r.set(8 - k, 29 - (5 - k), 52, Blocks.IRON_BLOCK);
        }
        r.fill(17, y + 1, 40, 17, y + 4, 40, st(Blocks.IRON_BARS));
        r.set(18, y + 4, 40, Blocks.ORANGE_WOOL);
        r.set(19, y + 4, 40, Blocks.WHITE_WOOL);
        r.set(20, y + 4, 40, Blocks.ORANGE_WOOL);
        r.fill(21, 28, 54, 21, 30, 54, Blocks.LADDER.defaultBlockState().setValue(
                net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        r.fill(21, 28, 55, 21, 30, 55, st(Blocks.IRON_BLOCK));
        r.set(21, 31, 54, Blocks.AIR);
        r.set(22, 27, 54, Blocks.AIR);
    }

    // ================================================================== porte-avions au mouillage
    private void carrier(R r) {
        boolean kuz = soviet;
        int L = kuz ? 120 : 130, W = kuz ? 30 : 34, c = 17;
        Faction f = kuz ? Faction.SOVIET : Faction.GARRISON;
        BlockState hull = st(Blocks.GRAY_CONCRETE), red = st(Blocks.RED_CONCRETE), black = st(Blocks.BLACK_CONCRETE);
        BlockState deck = st(kuz ? Blocks.GRAY_CONCRETE : Blocks.CYAN_TERRACOTTA), air = st(Blocks.AIR);
        for (int x = 0; x < L; x++) {
            double bow = x > L - 28 ? Math.sqrt(Math.max(0.02, (L - x) / 28.0)) : 1;
            int dw = Math.max(1, (int) Math.round(W / 2.0 * Math.min(1, bow * 1.15)));     // pont d'envol (débordant)
            int hw = Math.max(1, (int) Math.round((W / 2.0 - 4) * bow));                    // coque
            if (ox + x < r.b.clip.minX() || ox + x > r.b.clip.maxX()) {
                continue;
            }
            // œuvres vives (rouge antifouling), flottaison noire, coque grise ; intérieur vidé de l'eau
            r.fill(x, -9, c - hw, x, -9, c + hw, red);
            r.fill(x, -8, c - hw, x, -2, c - hw, red);
            r.fill(x, -8, c + hw, x, -2, c + hw, red);
            r.fill(x, -1, c - hw, x, 0, c - hw, black);
            r.fill(x, -1, c + hw, x, 0, c + hw, black);
            r.fill(x, 1, c - hw, x, 3, c - hw, hull);
            r.fill(x, 1, c + hw, x, 3, c + hw, hull);
            r.fill(x, -8, c - hw + 1, x, 3, c + hw - 1, air);
            r.fill(x, 4, c - hw, x, 4, c + hw, hull);                       // pont du hangar
            r.fill(x, 4, c - dw, x, 11, c - dw, hull);
            r.fill(x, 4, c + dw, x, 11, c + dw, hull);
            r.fill(x, 5, c - dw + 1, x, 11, c + dw - 1, air);
            if (x == 0 || x == L - 1) {
                r.fill(x, 4, c - dw, x, 11, c + dw, hull);
            }
            r.fill(x, 4, c - dw, x, 4, c - hw, hull);
            r.fill(x, 4, c + hw, x, 4, c + dw, hull);
            int top = 12;
            if (kuz && x > L - 24) {
                // tremplin du Kouznetsov : un demi-bloc tous les 2 blocs (l'avion monte sans heurter de marche)
                int half = (x - (L - 24)) / 2;
                top = 12 + half / 2;
                r.fill(x, 12, c - dw, x, top, c + dw, hull);
                if (half % 2 == 1) {
                    r.fill(x, top + 1, c - dw, x, top + 1, c + dw, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
                }
            }
            r.fill(x, top, c - dw, x, top, c + dw, deck);
            if (x % 6 < 3) {
                r.set(x, top, c, Blocks.WHITE_CONCRETE);                    // axe du pont
            }
        }
        // marquages : piste oblique, catapultes (Ford) ou silos Granit (Kouznetsov), brins d'arrêt
        for (int x = 4; x < L * 0.55; x++) {
            int z = c - 8 + (int) ((x - 4) * 0.14);
            r.set(x, 12, z, Blocks.YELLOW_CONCRETE);
        }
        for (int x = 8; x <= 26; x += 6) {
            r.fill(x, 12, c - 8, x, 12, c + 4, Blocks.BLACK_CONCRETE);
        }
        if (!kuz) {
            for (int z : new int[]{c - 5, c + 3}) {
                r.fill(L - 70, 12, z, L - 6, 12, z, Blocks.POLISHED_BLACKSTONE);   // catapultes EMALS
            }
        } else {
            for (int x = L - 40; x < L - 28; x += 2) {
                for (int z = c - 4; z <= c + 4; z += 4) {
                    r.set(x, 12, z, Blocks.IRON_TRAPDOOR.defaultBlockState()          // trappes des 12 P-700 Granit, à fleur du pont
                            .setValue(net.minecraft.world.level.block.TrapDoorBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
                }
            }
        }
        // îlot à tribord : passerelle vitrée, radars, mât
        int ix = (int) (L * (kuz ? 0.52 : 0.6)), il = kuz ? 20 : 15, iz = c + (W / 2) - 7;
        r.fill(ix, 13, iz, ix + il, 28, iz + 5, Blocks.LIGHT_GRAY_CONCRETE);
        r.fill(ix + 1, 13, iz + 1, ix + il - 1, 27, iz + 4, Blocks.AIR);
        for (int y = 15; y <= 27; y += 4) {
            r.fill(ix, y, iz, ix + il, y, iz, Blocks.GLASS);
            r.fill(ix, y, iz + 5, ix + il, y, iz + 5, Blocks.GLASS);
            r.fill(ix + 1, y - 2, iz + 1, ix + il - 1, y - 2, iz + 4, Blocks.LIGHT_GRAY_CONCRETE);
        }
        r.fill(ix + 2, 13, iz, ix + 3, 14, iz, Blocks.AIR);
        r.fill(ix + 4, 13, iz + 2, ix + 4, 27, iz + 2, Blocks.SCAFFOLDING);
        r.fill(ix + il / 2, 29, iz + 2, ix + il / 2, 38, iz + 2, Blocks.IRON_BARS);
        r.fill(ix + il / 2 - 2, 33, iz + 1, ix + il / 2 + 2, 33, iz + 3, Blocks.GRAY_CONCRETE);
        r.fill(ix + 1, 24, iz - 1, ix + 3, 26, iz - 1, Blocks.GRAY_CONCRETE);      // panneaux radar
        r.fill(ix + il - 3, 24, iz - 1, ix + il - 1, 26, iz - 1, Blocks.GRAY_CONCRETE);
        r.chest(ix + 2, 13, iz + 3, "military_base");
        // défense rapprochée (Phalanx / Kortik) aux quatre coins du pont
        float out = r.yaw(0, 1);
        r.turret(4, 13, c - 14, MountedGunEntity.Kind.FLAK, r.yaw(0, -1), f);
        r.turret(4, 13, c + 14, MountedGunEntity.Kind.FLAK, out, f);
        r.turret(L - 34, 13, c - 12, MountedGunEntity.Kind.FLAK, r.yaw(0, -1), f);
        r.turret(L - 34, 13, c + 12, MountedGunEntity.Kind.FLAK, out, f);
        // chasseurs sur le pont (côté bâbord), nez vers l'étrave
        float bowYaw = r.yaw(1, 0);
        int n = 4 + r.b.r.nextInt(3);
        MilType[] pool = kuz ? new MilType[]{MilType.MIG_29, MilType.SU_57} : new MilType[]{MilType.F_16C, MilType.F_22};
        // garés en épi le long du bord bâbord ; catapultes sur l'axe dégagé du pont
        for (int i = 0; i < n; i++) {
            int x = 10 + i * 14;
            int launchX = kuz ? L - 64 : L - 72, launchZ = kuz ? c + (i % 2 == 0 ? -3 : 3) : (i % 2 == 0 ? c - 5 : c + 3);
            r.jet(x, 13, c - (W / 2) + 5, pool[i % 2], bowYaw, launchX - (i / 2) * 2, launchZ);
        }
        // équipage de pont, escorte
        r.pair(30, 13, c, f, 30);
        r.pair(70, 13, c + 4, f, 30);
        r.bot(ix + 2, 17, iz + 2, f, BotRole.OFFICER, 4);
        r.bot(ix + 6, 21, iz + 2, f, BotRole.SOLDIER, 4);
        MilType esc1 = kuz ? MilType.SLAVA : MilType.TICONDEROGA, esc2 = kuz ? MilType.UDALOY : MilType.ARLEIGH_BURKE;
        r.ship(L / 2, c - 60, esc1, bowYaw, f, 5, false, L / 2, c);
        r.ship(L / 2 - 20, c + 60, esc2, bowYaw, f, 5, false, L / 2, c);
    }
}
