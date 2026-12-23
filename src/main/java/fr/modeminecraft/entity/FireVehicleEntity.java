package fr.modeminecraft.entity;

import fr.modeminecraft.entity.bot.HumanBotEntity;
import fr.modeminecraft.fire.FireSpray;
import fr.modeminecraft.fire.SectionalDoorBlock;
import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.registry.ModEntities;
import fr.modeminecraft.registry.ModItems;
import fr.modeminecraft.registry.ModSounds;
import fr.modeminecraft.world.city.CityPiece;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Optional;

/**
 * Engins de sapeurs-pompiers : FPT (3000 L d'eau, 200 L de mousse, lance, canon de toit, mât d'éclairage),
 * EPA (stabilisateurs, échelle pivotante de 8 à 30 blocs avec nacelle) et VSAV (soins, brancard, hôpital).
 */
public class FireVehicleEntity extends VehicleEntity {
    public static final int MAX_WATER = 3000, MAX_FOAM = 200;
    /** Échelle repliée (longueur), longueur maximale, inclinaison maximale. */
    public static final float REST = 5f, MAX_LEN = 30f, MAX_ELEV = 75f;
    /** Portée du raccordement d'alimentation. */
    public static final double SUPPLY_RANGE = 20;

    private static final EntityDataAccessor<Integer> WATER = data(EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FOAM = data(EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BEACON = data(EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> MAST = data(EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> STAB = data(EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> MONITOR = data(EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> LADDER_YAW = data(EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LADDER_ELEV = data(EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LADDER_LEN = data(EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Optional<BlockPos>> SUPPLY = data(EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Integer> SUPPLY_TRUCK = data(EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BASKET_A = data(EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BASKET_B = data(EntityDataSerializers.INT);

    /** Déploiement affiché (client) des stabilisateurs et du mât, de 0 à 1. */
    public float jacks, jacksO, mast, mastO;
    private boolean stowing;
    private BlockPos mastLight;

    private static <T> EntityDataAccessor<T> data(net.minecraft.network.syncher.EntityDataSerializer<T> s) {
        return SynchedEntityData.defineId(FireVehicleEntity.class, s);
    }

    public FireVehicleEntity(EntityType<? extends FireVehicleEntity> type, Level level) {
        super(type, level);
    }

    public FireVehicleEntity(Level level, Type type, double x, double y, double z, float yaw) {
        super(ModEntities.FIRE_VEHICLE.get(), level, type, x, y, z, yaw);
        entityData.set(WATER, type == Type.FPT ? MAX_WATER : 0);
        entityData.set(FOAM, type == Type.FPT ? MAX_FOAM : 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(WATER, 0).define(FOAM, 0).define(BEACON, false).define(MAST, false).define(STAB, false).define(MONITOR, false)
                .define(LADDER_YAW, 0f).define(LADDER_ELEV, 0f).define(LADDER_LEN, REST).define(SUPPLY, Optional.empty())
                .define(SUPPLY_TRUCK, 0).define(BASKET_A, 0).define(BASKET_B, 0);
    }

    // ------------------------------------------------------------------ état
    public int water() {
        return entityData.get(WATER);
    }

    public int foam() {
        return entityData.get(FOAM);
    }

    public boolean beacons() {
        return entityData.get(BEACON) || sirenOn();
    }

    public boolean stabilized() {
        return entityData.get(STAB);
    }

    public boolean mastOn() {
        return entityData.get(MAST);
    }

    public boolean monitorOn() {
        return entityData.get(MONITOR);
    }

    public float ladderYaw() {
        return entityData.get(LADDER_YAW);
    }

    public float ladderElevation() {
        return entityData.get(LADDER_ELEV);
    }

    public float ladderLength() {
        return entityData.get(LADDER_LEN);
    }

    public Optional<BlockPos> supply() {
        return entityData.get(SUPPLY);
    }

    public FireVehicleEntity supplyTruck() {
        int id = entityData.get(SUPPLY_TRUCK);
        return id != 0 && level().getEntity(id) instanceof FireVehicleEntity f && f.isAlive() ? f : null;
    }

    public boolean inBasket(Entity e) {
        return e.getId() == entityData.get(BASKET_A) || e.getId() == entityData.get(BASKET_B);
    }

    /** Vecteur « avant » du véhicule. */
    private Vec3 forward() {
        double r = Math.toRadians(getYRot());
        return new Vec3(-Math.sin(r), 0, Math.cos(r));
    }

    /** Point du véhicule : avant / hauteur / droite, en blocs. */
    public Vec3 point(double front, double up, double right) {
        Vec3 f = forward();
        front *= type().stretch();                                          // positions dessinées avant la mise à l'échelle
        return position().add(f.x * front - f.z * right, up, f.z * front + f.x * right);
    }

    /** Pivot de l'échelle (tourelle à l'arrière). */
    public Vec3 pivot() {
        return point(-1.4, 3.0, 0);
    }

    /** Direction de l'échelle. */
    public Vec3 ladderDirection() {
        double yaw = Math.toRadians(getYRot() + ladderYaw()), el = Math.toRadians(ladderElevation());
        return new Vec3(-Math.sin(yaw) * Math.cos(el), Math.sin(el), Math.cos(yaw) * Math.cos(el));
    }

    /** Plancher de la nacelle, au bout de l'échelle. */
    public Vec3 basket() {
        return pivot().add(ladderDirection().scale(ladderLength())).add(0, -0.3, 0);
    }

    // ------------------------------------------------------------------ eau
    /** Peut-il alimenter une lance ? Retire les litres demandés (mousse = réserve d'émulseur + un peu d'eau). */
    public boolean draw(int litres, boolean foamMode) {
        FireVehicleEntity source = pump();
        if (source == null || source.water() < litres || foamMode && source.foam() < 1) {
            return false;
        }
        source.entityData.set(WATER, source.water() - litres);
        if (foamMode) {
            source.entityData.set(FOAM, source.foam() - 1);
        }
        return true;
    }

    /** Le camion qui fournit l'eau : lui-même, sinon celui auquel il est raccordé, sinon un FPT tout proche. */
    public FireVehicleEntity pump() {
        if (water() > 0) {
            return this;
        }
        FireVehicleEntity other = supplyTruck();
        if (other != null && other.water() > 0) {
            return other;
        }
        if (type() == Type.EPA) {
            return level().getEntitiesOfClass(FireVehicleEntity.class, getBoundingBox().inflate(SUPPLY_RANGE), f -> f.type() == Type.FPT && f.water() > 0)
                    .stream().findFirst().orElse(null);
        }
        return null;
    }

    /** Raccorde l'orifice d'alimentation à un poteau d'incendie ou à un plan d'eau. */
    public void connect(BlockPos pos) {
        entityData.set(SUPPLY, Optional.of(pos.immutable()));
        entityData.set(SUPPLY_TRUCK, 0);
    }

    public void connect(FireVehicleEntity source) {
        entityData.set(SUPPLY_TRUCK, source.getId());
        entityData.set(SUPPLY, Optional.empty());
    }

    public void disconnect() {
        entityData.set(SUPPLY, Optional.empty());
        entityData.set(SUPPLY_TRUCK, 0);
    }

    public static boolean waterSource(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.FIRE_HYDRANT.get()) || level.getFluidState(pos).is(FluidTags.WATER);
    }

    // ------------------------------------------------------------------ commandes
    public void toggleBeacons() {
        entityData.set(BEACON, !entityData.get(BEACON));
    }

    public void toggleMast(Player p) {
        if (type() != Type.FPT) {
            return;
        }
        entityData.set(MAST, !mastOn());
        say(p, mastOn() ? "message.modeminecraft.fire.mast_up" : "message.modeminecraft.fire.mast_down");
    }

    public void toggleMonitor(Player p) {
        if (type() == Type.VSAV) {
            return;
        }
        if (!monitorOn() && pump() == null) {
            say(p, "message.modeminecraft.fire.dry");
            return;
        }
        entityData.set(MONITOR, !monitorOn());
    }

    public void toggleStabilizers(Player p) {
        if (type() != Type.EPA) {
            return;
        }
        if (stabilized()) {
            stowing = true;                                            // l'échelle rentre d'abord
            say(p, "message.modeminecraft.fire.stowing");
        } else if (Math.abs(speed()) > 0.02f || !onGround()) {
            say(p, "message.modeminecraft.fire.stop_first");
        } else {
            entityData.set(STAB, true);
            stowing = false;
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 1.2f, 0.6f);
            say(p, "message.modeminecraft.fire.stabilized");
        }
    }

    /** Pupitre de l'échelle : rotation, inclinaison, télescopage (-1, 0 ou 1). */
    public void moveLadder(int turn, int lift, int extend) {
        if (type() != Type.EPA || !stabilized() || stowing) {
            return;
        }
        float elev = Mth.clamp(ladderElevation() + lift * 1.2f, 0, MAX_ELEV);
        float len = Mth.clamp(ladderLength() + extend * 0.35f, REST, MAX_LEN);
        float yaw = Mth.wrapDegrees(ladderYaw() + turn * 2f);
        entityData.set(LADDER_ELEV, elev);
        entityData.set(LADDER_LEN, len);
        entityData.set(LADDER_YAW, yaw);
        if (tickCount % 6 == 0) {
            level().playSound(null, getX(), getY() + 2, getZ(), SoundEvents.PISTON_CONTRACT, SoundSource.NEUTRAL, 0.25f, 1.6f);
        }
    }

    private static void say(Player p, String key, Object... args) {
        if (p != null) {
            p.displayClientMessage(Component.translatable(key, args).withStyle(ChatFormatting.GOLD), true);
        }
    }

    // ------------------------------------------------------------------ boucle
    @Override
    public void tick() {
        jacksO = jacks;
        mastO = mast;
        super.tick();
        if (level().isClientSide) {
            jacks = Mth.clamp(jacks + (stabilized() ? 0.04f : -0.04f), 0, 1);
            mast = Mth.clamp(mast + (mastOn() ? 0.04f : -0.04f), 0, 1);
            flash();
            return;
        }
        if (isRemoved()) {
            return;
        }
        refill();
        if (stowing) {
            stow();
        }
        if (monitorOn()) {
            monitor();
        }
        lightMast();
        if (type() == Type.VSAV && tickCount % 40 == 0) {
            care();
        }
        if (tickCount % 5 == 0) {
            openDoors();
            for (EntityDataAccessor<Integer> seat : java.util.List.of(BASKET_A, BASKET_B)) {
                Entity e = entityData.get(seat) == 0 ? null : level().getEntity(entityData.get(seat));
                if (entityData.get(seat) != 0 && (e == null || e.getVehicle() != this)) {
                    entityData.set(seat, 0);
                }
            }
        }
    }

    private void flash() {
        if (!beacons() || tickCount % 3 != 0) {
            return;
        }
        boolean left = (tickCount / 6) % 2 == 0;
        double front = type() == Type.VSAV ? 1.2 : 2.3, up = type() == Type.VSAV ? 2.4 : 3.2;
        Vec3 a = point(front, up, left ? -0.8 : 0.8), b = point(type() == Type.VSAV ? -2.0 : -2.6, up - 0.2, left ? 0.8 : -0.8);
        DustParticleOptions blue = new DustParticleOptions(new Vector3f(0.15f, 0.35f, 1f), 1.6f);
        level().addParticle(blue, a.x, a.y, a.z, 0, 0, 0);
        level().addParticle(blue, b.x, b.y, b.z, 0, 0, 0);
    }

    private void refill() {
        BlockPos pos = supply().orElse(null);
        if (pos != null) {
            if (pos.getCenter().distanceTo(position()) > SUPPLY_RANGE + 2 || level().isLoaded(pos) && !waterSource(level(), pos)) {
                disconnect();
                if (getFirstPassenger() instanceof Player p) {
                    say(p, "message.modeminecraft.fire.unplugged");
                }
            } else if (type() == Type.FPT || type() == Type.EPA) {
                entityData.set(WATER, MAX_WATER);
            }
        }
        FireVehicleEntity source = supplyTruck();
        if (source != null) {
            if (source.distanceTo(this) > SUPPLY_RANGE + 2) {
                disconnect();
            } else if (type() == Type.FPT && water() < MAX_WATER && source.water() > 0) {
                int moved = Math.min(20, Math.min(source.water(), MAX_WATER - water()));
                entityData.set(WATER, water() + moved);
                source.entityData.set(WATER, source.water() - moved);
            }
        }
    }

    private void stow() {
        float yaw = Mth.approach(ladderYaw(), 0, 4f);
        float len = Mth.approach(ladderLength(), REST, 0.6f);
        float elev = len > REST + 6 ? ladderElevation() : Mth.approach(ladderElevation(), 0, 2f);
        entityData.set(LADDER_YAW, yaw);
        entityData.set(LADDER_LEN, len);
        entityData.set(LADDER_ELEV, elev);
        if (yaw == 0 && len == REST && elev == 0) {
            stowing = false;
            entityData.set(STAB, false);
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.PISTON_CONTRACT, SoundSource.NEUTRAL, 1.2f, 0.6f);
        }
    }

    /** Canon à eau du toit (FPT) ou de la nacelle (EPA), dirigé par le regard. */
    private void monitor() {
        Player aim = null;
        for (Entity e : getPassengers()) {
            if (e instanceof Player p && (aim == null || inBasket(p))) {
                aim = p;
            }
        }
        if (aim == null || !draw(4, false)) {
            entityData.set(MONITOR, false);
            if (aim != null) {
                say(aim, "message.modeminecraft.fire.dry");
            }
            return;
        }
        Vec3 nozzle = type() == Type.EPA ? basket().add(ladderDirectionFlat().scale(0.9)).add(0, 0.9, 0) : point(0.4, 3.7, 0);
        FireSpray.spray((ServerLevel) level(), nozzle, aim.getLookAngle(), 35, FireSpray.Mode.MONITOR, aim);
    }

    private Vec3 ladderDirectionFlat() {
        double yaw = Math.toRadians(getYRot() + ladderYaw());
        return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    /** Mât d'éclairage : un bloc de lumière invisible au sommet du mât, retiré dès qu'on roule. */
    private void lightMast() {
        BlockPos want = mastOn() && Math.abs(speed()) < 0.02f ? BlockPos.containing(point(0.2, 6.5, 0)) : null;
        if (mastLight != null && !mastLight.equals(want)) {
            if (level().getBlockState(mastLight).is(Blocks.LIGHT)) {
                level().removeBlock(mastLight, false);
            }
            mastLight = null;
        }
        if (want != null && mastLight == null && level().getBlockState(want).isAir()) {
            level().setBlock(want, Blocks.LIGHT.defaultBlockState(), 3);
            mastLight = want;
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && mastLight != null && reason.shouldDestroy() && level().getBlockState(mastLight).is(Blocks.LIGHT)) {
            level().removeBlock(mastLight, false);
        }
        super.remove(reason);
    }

    /** Les portes sectionnelles s'ouvrent devant un engin qui a un équipage. */
    private void openDoors() {
        if (getPassengers().isEmpty()) {
            return;
        }
        for (double d : new double[]{4.5, -4.5, 6.5}) {
            BlockPos p = BlockPos.containing(point(d, 1.2, 0));
            if (level().getBlockState(p).getBlock() instanceof SectionalDoorBlock) {
                SectionalDoorBlock.open((ServerLevel) level(), p, 100);
            }
        }
    }

    // ------------------------------------------------------------------ VSAV
    /** Soins à bord et autour ; le blessé du brancard est pris en charge à l'hôpital. */
    private void care() {
        if (Math.abs(speed()) < 0.05f && beacons()) {
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3))) {
                if (e instanceof Player || e instanceof HumanBotEntity b && b.getTarget() == null) {
                    e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1));
                }
            }
        }
        LivingEntity patient = null;
        for (Entity e : getPassengers()) {
            if (e instanceof LivingEntity le) {
                le.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0));
                if (le instanceof HumanBotEntity) {
                    patient = le;
                }
            }
        }
        if (patient != null && Math.abs(speed()) < 0.05f && atHospital()) {
            patient.stopRiding();
            patient.setHealth(patient.getMaxHealth());
            if (getControllingPassenger() instanceof Player p) {
                spawnAtLocation(new ItemStack(Items.EMERALD, 3));
                say(p, "message.modeminecraft.fire.delivered");
            }
        }
    }

    private boolean atHospital() {
        ServerLevel sl = (ServerLevel) level();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos p = blockPosition().offset(dx * 12, 0, dz * 12);
                StructureStart start = sl.structureManager().getStructureWithPieceAt(p,
                        (java.util.function.Predicate<net.minecraft.core.Holder<net.minecraft.world.level.levelgen.structure.Structure>>) h -> h.value() instanceof fr.modeminecraft.world.city.CityStructure);
                if (start == null || !start.isValid()) {
                    continue;
                }
                for (StructurePiece piece : start.getPieces()) {
                    if (piece instanceof CityPiece c && c.getBoundingBox().isInside(p) && c.plotType().contains("hospital")) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Charge le blessé le plus proche sur le brancard. */
    private void loadPatient(Player p) {
        HumanBotEntity best = null;
        for (HumanBotEntity b : level().getEntitiesOfClass(HumanBotEntity.class, getBoundingBox().inflate(5),
                b -> b.isAlive() && !b.isPassenger() && b.getTarget() == null && b.getHealth() < b.getMaxHealth())) {
            if (best == null || b.distanceToSqr(this) < best.distanceToSqr(this)) {
                best = b;
            }
        }
        if (best != null && getPassengers().size() < type().seats && best.startRiding(this)) {
            say(p, "message.modeminecraft.fire.loaded");
        } else {
            say(p, "message.modeminecraft.fire.no_patient");
        }
    }

    // ------------------------------------------------------------------ passagers et coffres
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(ModItems.SUPPLY_HOSE.get()) && type() != Type.VSAV) {
            if (!level().isClientSide) {
                fr.modeminecraft.fire.SupplyHoseItem.clickTruck(player, held, this);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (player.isSecondaryUseActive()) {
            if (!level().isClientSide) {
                if (type() == Type.VSAV) {
                    loadPatient(player);
                } else {
                    openCompartments(player);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (type() == Type.EPA && stabilized() && !hasPassenger(player)) {
            if (!level().isClientSide) {
                EntityDataAccessor<Integer> seat = entityData.get(BASKET_A) == 0 ? BASKET_A : entityData.get(BASKET_B) == 0 ? BASKET_B : null;
                if (seat != null) {
                    entityData.set(seat, player.getId());
                    if (!player.startRiding(this)) {
                        entityData.set(seat, 0);
                    } else {
                        say(player, "message.modeminecraft.fire.basket");
                    }
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.interact(player, hand);
    }

    /** Coffres latéraux à rideaux : le matériel se sert à volonté. */
    private void openCompartments(Player player) {
        SimpleContainer kit = new SimpleContainer(27);
        ItemStack[] content = {new ItemStack(ModItems.FIRE_HOSE.get()), new ItemStack(ModItems.SUPPLY_HOSE.get()),
                new ItemStack(ModItems.EXTINGUISHER.get()), new ItemStack(ModItems.EXTINGUISHER.get()), new ItemStack(ModItems.FIRE_AXE.get()),
                new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(fr.modeminecraft.ModeMinecraft.id("traffic_cone")), 16), new ItemStack(ModItems.BREATHING_APPARATUS.get()), new ItemStack(ModItems.FIRE_SUIT.get())};
        for (int i = 0; i < content.length; i++) {
            kit.setItem(i, content[i]);
        }
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> ChestMenu.threeRows(id, inv, kit),
                Component.translatable("container.modeminecraft.fire_compartments")));
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.NEUTRAL, 1f, 0.7f);
    }

    @Override
    public LivingEntity getControllingPassenger() {
        for (Entity e : getPassengers()) {
            if (inBasket(e) || type() == Type.VSAV && e instanceof HumanBotEntity) {
                continue;                                              // nacelle et brancard ne conduisent pas
            }
            return e instanceof Player || e instanceof HumanBotEntity ? (LivingEntity) e : null;
        }
        return null;
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (hasPassenger(passenger) && inBasket(passenger)) {
            double side = passenger.getId() == entityData.get(BASKET_A) ? -0.35 : 0.35;
            Vec3 flat = ladderDirectionFlat(), b = basket();
            move.accept(passenger, b.x - flat.z * side, b.y + 0.1, b.z + flat.x * side);
            return;
        }
        if (hasPassenger(passenger) && type() == Type.VSAV && passenger instanceof HumanBotEntity) {
            Vec3 bed = point(-1.5, 0.9, 0);                            // blessé sur le brancard
            move.accept(passenger, bed.x, bed.y, bed.z);
            return;
        }
        super.positionRider(passenger, move);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return inBasket(passenger) ? basket().add(0, 0.3, 0) : super.getDismountLocationForPassenger(passenger);
    }

    @Override
    protected boolean immobile() {
        return stabilized();
    }

    @Override
    protected SoundEvent sirenSound() {
        return ModSounds.FIRE_SIREN.get();
    }

    @Override
    protected boolean sirenDust() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160 * 160;
    }

    /** L'échelle et les tuyaux dépassent largement du véhicule : boîte utilisée pour décider de le dessiner. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(32);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(WATER, tag.getInt("Water"));
        entityData.set(FOAM, tag.getInt("Foam"));
        entityData.set(STAB, tag.getBoolean("Stab"));
        entityData.set(MAST, tag.getBoolean("Mast"));
        entityData.set(LADDER_YAW, tag.getFloat("LadderYaw"));
        entityData.set(LADDER_ELEV, tag.getFloat("LadderElev"));
        entityData.set(LADDER_LEN, tag.contains("LadderLen") ? tag.getFloat("LadderLen") : REST);
        if (tag.contains("Supply")) {
            entityData.set(SUPPLY, Optional.of(BlockPos.of(tag.getLong("Supply"))));
        }
        mastLight = tag.contains("MastLight") ? BlockPos.of(tag.getLong("MastLight")) : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Water", water());
        tag.putInt("Foam", foam());
        tag.putBoolean("Stab", stabilized());
        tag.putBoolean("Mast", mastOn());
        tag.putFloat("LadderYaw", ladderYaw());
        tag.putFloat("LadderElev", ladderElevation());
        tag.putFloat("LadderLen", ladderLength());
        supply().ifPresent(p -> tag.putLong("Supply", p.asLong()));
        if (mastLight != null) {
            tag.putLong("MastLight", mastLight.asLong());
        }
    }
}
