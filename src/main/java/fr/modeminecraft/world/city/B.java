package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.MountedGunEntity;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.entity.bot.HumanBotEntity;
import fr.modeminecraft.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Outil de construction procédurale : coordonnées locales à l'origine du bâtiment (x, z) et au niveau de la rue (y = 0),
 * blocs posés uniquement dans le chunk en cours de génération (les bâtiments sur plusieurs chunks sont construits
 * morceau par morceau, avec le même hasard).
 */
public final class B {
    final WorldGenLevel level;
    final BoundingBox clip;
    final int ox, oy, oz, sea;
    final RandomSource r;
    /** Hasard séparé pour les bots et le butin (ne décale pas le hasard des bâtiments sur plusieurs chunks). */
    final RandomSource er = RandomSource.create();
    /** Position de ce chunk dans le bâtiment (en chunks) et taille du bâtiment (blocs). */
    int px, pz, w = 16, d = 16;

    B(WorldGenLevel level, BoundingBox clip, int ox, int oy, int oz, RandomSource r, int sea) {
        this.level = level;
        this.clip = clip;
        this.ox = ox;
        this.oy = oy;
        this.oz = oz;
        this.r = r;
        this.sea = sea;
    }

    void part(int px, int pz, int w, int d) {
        this.px = px;
        this.pz = pz;
        this.w = w;
        this.d = d;
    }

    /** Orientation d'un ouvrage carré de côté `span` : sa façade « -X » (ouest) peut être tournée vers le sud, l'est ou le nord. */
    private Direction front = Direction.WEST;
    private int span;

    void orient(Direction front, int span) {
        this.front = front;
        this.span = span;
    }

    /** Cap d'un véhicule posé dans un ouvrage orienté. */
    float yaw(float yaw) {
        return front == Direction.SOUTH ? yaw - 90 : front == Direction.NORTH ? yaw + 90 : front == Direction.EAST ? -yaw : yaw;
    }

    BlockPos pos(int x, int y, int z) {
        if (front == Direction.SOUTH) {
            return new BlockPos(ox + z, oy + y, oz + span - 1 - x);
        }
        if (front == Direction.NORTH) {
            return new BlockPos(ox + span - 1 - z, oy + y, oz + x);
        }
        return new BlockPos(ox + (front == Direction.EAST ? span - 1 - x : x), oy + y, oz + z);
    }

    boolean inside(int x, int y, int z) {
        return clip.isInside(pos(x, y, z));
    }

    /** Qui interdit l'accès : détermine le texte des panneaux posés sur les clôtures de ce site. */
    fr.modeminecraft.block.security.SecurityFenceBlock.Sign zone = fr.modeminecraft.block.security.SecurityFenceBlock.Sign.CIVIL;

    void set(int x, int y, int z, BlockState s) {
        place(x, y, z, s);
        if (s.getBlock() instanceof fr.modeminecraft.lab.LabBlocks.Tall) {
            place(x, y + 1, z, fr.modeminecraft.lab.LabRegistry.UPPER.get().defaultBlockState());
        }
        // toute porte en fer reçoit un bouton de chaque côté (posé avec le battant du haut, les murs sont déjà là)
        if (s.is(Blocks.IRON_DOOR) && s.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF)
                == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER) {
            doorButtons(x, y, z, s.getValue(BlockStateProperties.HORIZONTAL_FACING));
        }
    }

    private void doorButtons(int x, int y, int z, Direction facing) {
        for (Direction side : new Direction[]{facing, facing.getOpposite()}) {
            for (Direction along : new Direction[]{side.getClockWise(), side.getCounterClockWise()}) {
                int wx = x + along.getStepX(), wz = z + along.getStepZ();
                int bx = wx + side.getStepX(), bz = wz + side.getStepZ();
                BlockState wall = get(wx, y, wz);
                if (inside(bx, y, bz) && wall.isSolid() && !(wall.getBlock() instanceof net.minecraft.world.level.block.DoorBlock)
                        && get(bx, y, bz).isAir()) {
                    place(bx, y, bz, B.facing(Blocks.STONE_BUTTON, side));
                    break;
                }
            }
        }
    }

    private void place(int x, int y, int z, BlockState s) {
        if (inside(x, y, z)) {
            s = fr.modeminecraft.world.night.NightOps.cityLight(s);   // éclairage qui s'allume la nuit
            s = solidGlass(s);                                         // vitres pleines sur tous les bâtiments
            if (front == Direction.SOUTH) {
                s = s.rotate(net.minecraft.world.level.block.Rotation.COUNTERCLOCKWISE_90);
            } else if (front == Direction.NORTH) {
                s = s.rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90);
            } else if (front == Direction.EAST) {
                s = s.mirror(net.minecraft.world.level.block.Mirror.FRONT_BACK);
            }
            BlockPos p = pos(x, y, z);
            level.setBlock(p, s, 2);
            if (fr.modeminecraft.world.night.NightOps.isCityLight(s)) {
                level.scheduleTick(p, s.getBlock(), 1 + er.nextInt(20));
            } else if (s.getBlock() instanceof fr.modeminecraft.entity.drone.JammerTowerBlock) {
                level.scheduleTick(p, s.getBlock(), 20);
            }
        }
    }

    /** Les vitres fines (panneaux) deviennent des blocs de verre pleins (teintés ou non), pour des façades nettes. */
    static BlockState solidGlass(BlockState s) {
        Block b = s.getBlock();
        if (b == Blocks.GLASS_PANE) {
            return Blocks.GLASS.defaultBlockState();
        }
        if (b instanceof net.minecraft.world.level.block.StainedGlassPaneBlock pane) {
            return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(
                    pane.getColor().getName() + "_stained_glass")).defaultBlockState();
        }
        return s;
    }

    void set(int x, int y, int z, Block b) {
        set(x, y, z, b.defaultBlockState());
    }

    /** Feu clignotant : posé pendant la génération, son premier battement doit être programmé ici. */
    void blink(int x, int y, int z, Block lamp) {
        set(x, y, z, lamp);
        if (inside(x, y, z)) {
            level.scheduleTick(pos(x, y, z), lamp, 20);
        }
    }

    BlockState get(int x, int y, int z) {
        return inside(x, y, z) ? level.getBlockState(pos(x, y, z)) : Blocks.AIR.defaultBlockState();
    }

    void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        boolean turned = front != Direction.WEST;                       // orienté : set() filtre au chunk
        int ax = turned ? Math.min(x0, x1) : Math.max(Math.min(x0, x1), clip.minX() - ox);
        int bx = turned ? Math.max(x0, x1) : Math.min(Math.max(x0, x1), clip.maxX() - ox);
        int az = turned ? Math.min(z0, z1) : Math.max(Math.min(z0, z1), clip.minZ() - oz);
        int bz = turned ? Math.max(z0, z1) : Math.min(Math.max(z0, z1), clip.maxZ() - oz);
        for (int x = ax; x <= bx; x++) {
            for (int z = az; z <= bz; z++) {
                for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                    set(x, y, z, s);
                }
            }
        }
    }

    void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
        fill(x0, y0, z0, x1, y1, z1, b.defaultBlockState());
    }

    /** Murs (4 côtés) d'un pavé. */
    void walls(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        fill(x0, y0, z0, x1, y1, z0, s);
        fill(x0, y0, z1, x1, y1, z1, s);
        fill(x0, y0, z0, x0, y1, z1, s);
        fill(x1, y0, z0, x1, y1, z1, s);
    }

    void walls(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
        walls(x0, y0, z0, x1, y1, z1, b.defaultBlockState());
    }

    /**
     * Prépare le sol de la parcelle : fondations jusqu'au terrain (vallées comblées), relief dégagé au-dessus
     * (jusqu'à `clear` blocs), puis le revêtement en y = -1.
     */
    /** Génération normale : carte de hauteur de génération ; /place sur un chunk déjà fini : carte de hauteur finale. */
    net.minecraft.world.level.levelgen.Heightmap.Types surfaceType(int x, int z) {
        return level.getChunk(x >> 4, z >> 4) instanceof net.minecraft.world.level.chunk.LevelChunk
                ? net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE : net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG;
    }

    void ground(int x0, int z0, int x1, int z1, BlockState surface, BlockState under, int clear) {
        boolean turned = front != Direction.WEST;
        int ax = turned ? x0 : Math.max(x0, clip.minX() - ox), bx = turned ? x1 : Math.min(x1, clip.maxX() - ox);
        int az = turned ? z0 : Math.max(z0, clip.minZ() - oz), bz = turned ? z1 : Math.min(z1, clip.maxZ() - oz);
        for (int x = ax; x <= bx; x++) {
            for (int z = az; z <= bz; z++) {
                if (turned && !inside(x, 0, z)) {
                    continue;
                }
                // tout ce qui dépasse le niveau de la rue est rasé, jusqu'au sommet de la colline (60 blocs au plus)
                BlockPos at = pos(x, 0, z);
                int top = level.getHeight(surfaceType(at.getX(), at.getZ()), at.getX(), at.getZ()) - oy;
                int limit = Math.max(clear, Math.min(60, top));
                for (int y = 0; y <= limit; y++) {
                    BlockPos p = pos(x, y, z);
                    if (!level.getBlockState(p).isAir()) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
                set(x, -1, z, surface);
                for (int y = -2; y > -24; y--) {
                    BlockState s = level.getBlockState(pos(x, y, z));
                    if (!s.isAir() && !s.canBeReplaced() && s.getFluidState().isEmpty() && !s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS)) {
                        break;
                    }
                    set(x, y, z, under);
                }
            }
        }
    }

    // ------------------------------------------------------------------ blocs orientés
    static BlockState stairs(Block b, Direction facing) {
        return b.defaultBlockState().setValue(StairBlock.FACING, facing);
    }

    static BlockState stairsTop(Block b, Direction facing) {
        return stairs(b, facing).setValue(StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP);
    }

    static BlockState slab(Block b, boolean top) {
        return b.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    static BlockState facing(Block b, Direction dir) {
        BlockState s = b.defaultBlockState();
        if (s.hasProperty(HorizontalDirectionalBlock.FACING)) {
            return s.setValue(HorizontalDirectionalBlock.FACING, dir);
        }
        if (s.hasProperty(BlockStateProperties.FACING)) {
            return s.setValue(BlockStateProperties.FACING, dir);
        }
        return s;
    }

    static BlockState lit(Block b) {
        BlockState s = b.defaultBlockState();
        return s.hasProperty(BlockStateProperties.LIT) ? s.setValue(BlockStateProperties.LIT, true) : s;
    }

    /** Volets / vitres connectés : pose simple (le jeu recalcule les connexions au chargement). */
    void pane(int x, int y, int z, Block b) {
        set(x, y, z, b.defaultBlockState());
    }

    // ------------------------------------------------------------------ coffres, bots, tourelles
    /** Coffre (ou tonneau) rempli par une table de butin du mod (loot_table/chests/<nom>.json). */
    void chest(int x, int y, int z, Direction facing, String loot, boolean barrel) {
        if (!inside(x, y, z)) {
            return;
        }
        BlockState s = barrel ? Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP)
                : Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        set(x, y, z, s);
        ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, fr.modeminecraft.ModeMinecraft.id("chests/" + loot));
        RandomizableContainer.setBlockEntityLootTable(level, er, pos(x, y, z), key);
    }

    /** Coffre au contenu fixé (pas de table de butin), avec un nom affiché à l'ouverture. */
    void itemChest(int x, int y, int z, Direction facing, java.util.List<net.minecraft.world.item.ItemStack> items, net.minecraft.network.chat.Component name) {
        if (!inside(x, y, z)) {
            return;
        }
        set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing));
        if (level.getBlockEntity(pos(x, y, z)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            int slot = 11;                                                  // au centre de la rangée du milieu
            for (var it : items) {
                chest.setItem(slot++, it);
            }
            var tag = chest.saveWithoutMetadata(level.registryAccess());
            tag.putString("CustomName", net.minecraft.network.chat.Component.Serializer.toJson(name, level.registryAccess()));
            chest.loadWithComponents(tag, level.registryAccess());
            chest.setChanged();
        }
    }

    /** Vivres garantis d'un bâtiment de la base (voir MessStock) : conteneurs nommés et remplis. */
    void messStock(fr.modeminecraft.scenario.ScenarioSites.Site site) {
        for (var spot : fr.modeminecraft.scenario.MessStock.SPOTS) {
            if (spot.site() != site || !inside(spot.x(), spot.y(), spot.z())) {
                continue;
            }
            set(spot.x(), spot.y(), spot.z(), spot.state());
            if (level.getBlockEntity(pos(spot.x(), spot.y(), spot.z())) instanceof net.minecraft.world.level.block.entity.BaseContainerBlockEntity box) {
                fr.modeminecraft.scenario.MessStock.name(box, spot, level.registryAccess());
                fr.modeminecraft.scenario.MessStock.fill(box, spot);
            }
        }
    }

    /** Table de butin d'un conteneur déjà posé (casier de police...). */
    void lootAt(int x, int y, int z, String loot) {
        if (!inside(x, y, z)) {
            return;
        }
        ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, fr.modeminecraft.ModeMinecraft.id("chests/" + loot));
        RandomizableContainer.setBlockEntityLootTable(level, er, pos(x, y, z), key);
    }

    /** Bot de faction (posé seulement par le chunk qui contient sa position). */
    /** Programme le premier tick d'un bloc actif posé à la construction (la pose en génération ne l'appelle pas). */
    void schedule(int x, int y, int z, net.minecraft.world.level.block.Block block, int delay) {
        if (inside(x, y, z)) {
            level.scheduleTick(pos(x, y, z), block, delay);
        }
    }

    HumanBotEntity bot(int x, int y, int z, Faction f, BotRole role, int homeRadius) {
        return bot(x, y, z, f, role, homeRadius, null);
    }

    /** Bot préparé par `init` avant son ajout (en génération, l'entité est enregistrée telle quelle dans le chunk). */
    HumanBotEntity bot(int x, int y, int z, Faction f, BotRole role, int homeRadius, java.util.function.Consumer<HumanBotEntity> init) {
        if (!inside(x, y, z)) {
            return null;
        }
        HumanBotEntity bot = ModEntities.HUMAN_BOT.get().create(level.getLevel());
        if (bot == null) {
            return null;
        }
        BlockPos p = pos(x, y, z);
        bot.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, er.nextFloat() * 360, 0);
        bot.setup(f, role, er);
        bot.home = p;
        bot.homeRadius = homeRadius;
        bot.setPersistenceRequired();
        bot.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null);
        if (init != null) {
            init.accept(bot);
        }
        level.addFreshEntityWithPassengers(bot);
        return bot;
    }

    /** Animal persistant (chien de garde, zèbre...), posé seulement par le chunk qui contient sa position. */
    void animal(int x, int y, int z, net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob> type) {
        if (!inside(x, y, z)) {
            return;
        }
        var mob = type.create(level.getLevel());
        if (mob == null) {
            return;
        }
        BlockPos p = pos(x, y, z);
        mob.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, er.nextFloat() * 360, 0);
        mob.setPersistenceRequired();
        level.addFreshEntityWithPassengers(mob);
    }

    /** Patrouille en binôme : le second suit le premier. */
    void pair(int x, int y, int z, Faction f, int homeRadius) {
        HumanBotEntity a = bot(x, y, z, f, r.nextFloat() < 0.3f ? BotRole.OFFICER : BotRole.SOLDIER, homeRadius);
        HumanBotEntity b = bot(x + 1, y, z, f, BotRole.SOLDIER, homeRadius);
        if (a != null && b != null) {
            b.partner = a.getUUID();
        }
    }

    /** Tourelle fixe déjà déployée, avec son servant. */
    void turret(int x, int y, int z, MountedGunEntity.Kind kind, float yaw, Faction f) {
        if (!inside(x, y, z)) {
            return;
        }
        BlockPos p = pos(x, y, z);
        MountedGunEntity t = new MountedGunEntity(level.getLevel(), kind, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, kind.capacity);
        t.deployNow();
        HumanBotEntity g = ModEntities.HUMAN_BOT.get().create(level.getLevel());
        if (g != null) {
            g.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, 0);
            g.setup(f, BotRole.GUNNER, er);
            g.setPersistenceRequired();
            g.home = p;
            g.startRiding(t, true);
        }
        level.addFreshEntityWithPassengers(t);
    }

    // Les entités posées ici sont créées pendant la génération, sur un fil de travail, avec le ServerLevel : leur constructeur
    // et leur setup ne doivent jamais toucher à level.random (partagé avec le serveur : « Accessing LegacyRandomSource from
    // multiple threads » ferme la partie). Utiliser le hasard de l'entité (random) ou celui du bâtisseur.

    /** Véhicule garé (posé seulement par le chunk qui contient sa position). */
    fr.modeminecraft.entity.VehicleEntity vehicle(int x, int y, int z, fr.modeminecraft.entity.VehicleEntity.Type type, float yaw) {
        return vehicle(x, y, z, type, yaw, v -> {
        });
    }

    fr.modeminecraft.entity.VehicleEntity vehicle(int x, int y, int z, fr.modeminecraft.entity.VehicleEntity.Type type, float yaw,
                                                  java.util.function.Consumer<fr.modeminecraft.entity.VehicleEntity> setup) {
        if (!inside(x, y, z)) {
            return null;
        }
        BlockPos p = pos(x, y, z);
        fr.modeminecraft.entity.VehicleEntity v = fr.modeminecraft.entity.VehicleEntity.create(level.getLevel(), type, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw);
        setup.accept(v);                                   // avant l'ajout : la génération enregistre l'entité aussitôt
        level.addFreshEntity(v);
        return v;
    }

    // ------------------------------------------------------------------ manutention : engins pilotables
    /** Charge (palette, conteneur) posée au point monde (le bas), tournée vers `yaw` monde. */
    void cargoAt(double x, double y, double z, fr.modeminecraft.entity.cargo.CargoEntity.Kind kind, int color, float yaw, String loot) {
        if (!clip.isInside(BlockPos.containing(x, y, z))) {
            return;
        }
        var c = fr.modeminecraft.entity.cargo.CargoRegistry.CARGO.get().create(level.getLevel());
        if (c != null) {
            c.setPos(x, y, z);
            c.setup(kind, color, yaw, loot);
            level.addFreshEntity(c);
        }
    }

    void pallet(int x, int y, int z, float yaw) {
        BlockPos p = pos(x, y, z);
        cargoAt(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, fr.modeminecraft.entity.cargo.CargoEntity.Kind.PALLET, 0, yaw(yaw), "military_base");
    }

    /** Chariot élévateur, fourches vers `yaw`. */
    void forklift(int x, int y, int z, float yaw) {
        if (!inside(x, y, z)) {
            return;
        }
        var f = fr.modeminecraft.entity.cargo.CargoRegistry.FORKLIFT.get().create(level.getLevel());
        if (f != null) {
            BlockPos p = pos(x, y, z);
            f.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            f.setup(yaw(yaw));
            level.addFreshEntity(f);
        }
    }

    /** Portique ou pont roulant ancré au point local, « avant » vers `yaw`. */
    void gantry(int x, int y, int z, float yaw, fr.modeminecraft.entity.cargo.GantryEntity.Kind kind, float height, float span, float travel) {
        if (!inside(x, y, z)) {
            return;
        }
        var g = fr.modeminecraft.entity.cargo.CargoRegistry.GANTRY.get().create(level.getLevel());
        if (g != null) {
            BlockPos p = pos(x, y, z);
            g.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            g.setup(kind, yaw(yaw), height, span, travel);
            level.addFreshEntity(g);
        }
    }

    /** Grue hydraulique pilotable (chantiers, quais, ponts), flèche vers `yaw`. */
    void crane(int x, int y, int z, float yaw) {
        if (!inside(x, y, z)) {
            return;
        }
        var crane = fr.modeminecraft.registry.ModEntities.OFFSHORE_CRANE.get().create(level.getLevel());
        if (crane != null) {
            BlockPos p = pos(x, y, z);
            crane.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw(yaw), 0);
            crane.setTurret(yaw(yaw));
            level.addFreshEntity(crane);
        }
    }

    /** Supercar garée au point local (x + dx, y + dy, z + dz), nez selon `yaw`. */
    void supercar(int x, int y, int z, double dx, double dy, double dz, fr.modeminecraft.supercar.CarModel model, float yaw,
                  java.util.function.Consumer<fr.modeminecraft.supercar.SupercarEntity> setup) {
        if (!inside(x, y, z)) {
            return;
        }
        var car = fr.modeminecraft.supercar.CarRegistry.SUPERCAR.get().create(level.getLevel());
        if (car == null) {
            return;
        }
        // le décalage suit l'orientation de l'ouvrage
        BlockPos p = pos(x, y, z), ex = pos(x + 1, y, z).subtract(p), ez = pos(x, y, z + 1).subtract(p);
        double wx = p.getX() + 0.5 + ex.getX() * (dx - 0.5) + ez.getX() * (dz - 0.5);
        double wz = p.getZ() + 0.5 + ex.getZ() * (dx - 0.5) + ez.getZ() * (dz - 0.5);
        car.setPos(wx, p.getY() + dy, wz);
        car.setup(model, yaw(yaw));
        setup.accept(car);
        level.addFreshEntity(car);
    }

    /** Véhicule militaire garé (réservoir partiellement rempli, soutes à moitié pleines). */
    void milVehicle(int x, int y, int z, fr.modeminecraft.entity.military.MilType type, float yaw) {
        if (!inside(x, y, z)) {
            return;
        }
        BlockPos p = pos(x, y, z);
        var v = fr.modeminecraft.entity.military.MilVehicleEntity.create(level.getLevel(), type, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw(yaw));
        v.fillAmmo(0.5f);
        // scénario : réservoirs à sec, il faut voler du carburant (plateformes offshore, raffineries)
        v.setFuel(level.getLevel().getGameRules().getBoolean(fr.modeminecraft.scenario.Scenario.RULE) ? 0 : 0.25f + r.nextFloat() * 0.3f);
        level.addFreshEntity(v);
    }

    /** Complexe lance-missiles déployé (objectif prioritaire) : S-400 en défense aérienne automatique, Iskander armé. */
    void strategic(int x, int y, int z, fr.modeminecraft.entity.military.MilType type, float yaw) {
        if (!inside(x, y, z)) {
            return;
        }
        BlockPos p = pos(x, y, z);
        var v = fr.modeminecraft.entity.military.MilVehicleEntity.create(level.getLevel(), type, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw);
        v.fillAmmo(1f);
        v.setFuel(0.5f);
        v.deployNow();
        v.autoDefense = type != fr.modeminecraft.entity.military.MilType.ISKANDER;
        level.addFreshEntity(v);
    }

    /** Batterie fixe de 12 tubes de 122 mm (chargée), tubes orientés vers l'extérieur du périmètre. */
    void rocketBattery(int x, int y, int z, int outX, int outZ) {
        if (!inside(x, y, z)) {
            return;
        }
        BlockPos p = pos(x, y, z);
        float yaw = (float) Math.toDegrees(Math.atan2(-outX, outZ));
        level.addFreshEntity(new fr.modeminecraft.entity.military.RocketLauncherEntity(level.getLevel(),
                fr.modeminecraft.entity.military.RocketLauncherEntity.Kind.BATTERY, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, true));
    }

    /** Mine antichar posée (champ de mines). */
    void mine(int x, int y, int z, boolean soviet) {
        if (!inside(x, y, z)) {
            return;
        }
        BlockPos p = pos(x, y, z);
        level.addFreshEntity(new fr.modeminecraft.entity.PlacedExplosiveEntity(level.getLevel(),
                soviet ? fr.modeminecraft.entity.PlacedExplosiveEntity.Kind.TM62 : fr.modeminecraft.entity.PlacedExplosiveEntity.Kind.M15,
                net.minecraft.world.phys.Vec3.atBottomCenterOf(p), r.nextFloat() * 360, null));
    }

    int nextInt(int n) {
        return r.nextInt(n);
    }

    boolean chance(float p) {
        return r.nextFloat() < p;
    }
}
