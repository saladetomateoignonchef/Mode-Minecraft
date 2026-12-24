package fr.modeminecraft.world.moon;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.space.EvaSuitItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Règles de la surface lunaire : pesanteur à 16,5 %, sauts hauts et lents sans dégâts de chute avant 12 blocs, vide
 * mortel sans scaphandre, empreintes de bottes, et la commande /mmmoon (aller et retour).
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID)
public final class MoonPhysics {
    public static final ResourceKey<Level> MOON = ResourceKey.create(Registries.DIMENSION, ModeMinecraft.id("moon"));
    public static final ResourceKey<DamageType> VACUUM = ResourceKey.create(Registries.DAMAGE_TYPE, ModeMinecraft.id("vacuum"));
    /** Part de la pesanteur terrestre. */
    public static final double GRAVITY = 0.165;

    private static final ResourceLocation ID = ModeMinecraft.id("moon_gravity");
    private static final Map<UUID, Vec3> LAST_PRINT = new HashMap<>();
    private static final Map<UUID, Boolean> LEFT = new HashMap<>();

    private static void modifiers(LivingEntity entity, boolean moon) {
        modifier(entity.getAttribute(Attributes.GRAVITY), moon, GRAVITY - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modifier(entity.getAttribute(Attributes.JUMP_STRENGTH), moon, -0.286, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modifier(entity.getAttribute(Attributes.SAFE_FALL_DISTANCE), moon, 9, AttributeModifier.Operation.ADD_VALUE);
        modifier(entity.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER), moon, -0.6, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static void modifier(AttributeInstance attribute, boolean on, double amount, AttributeModifier.Operation op) {
        if (attribute == null) {
            return;
        }
        boolean has = attribute.getModifier(ID) != null;
        if (on && !has) {
            attribute.addTransientModifier(new AttributeModifier(ID, amount, op));
        } else if (!on && has) {
            attribute.removeModifier(ID);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof LivingEntity living && !(living instanceof Player) && !event.getLevel().isClientSide) {
            modifiers(living, event.getLevel().dimension() == MOON);
        }
    }

    /** Objets et projectiles : paraboles longues et lentes. */
    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity e = event.getEntity();
        if (e.level().dimension() != MOON || e.onGround()
                || !(e instanceof ItemEntity || e instanceof Projectile || e instanceof FallingBlockEntity || e instanceof PrimedTnt)) {
            return;
        }
        double g = e.getGravity();
        if (g > 0) {
            Vec3 v = e.getDeltaMovement();
            e.setDeltaMovement(v.x, v.y + g * (1 - GRAVITY), v.z);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        boolean moon = level.dimension() == MOON;
        modifiers(player, moon);
        if (!moon) {
            return;
        }
        if (!player.isCreative() && !player.isSpectator() && player.tickCount % 10 == 0 && !EvaSuitItem.breathing(player)
                && !(player.getVehicle() instanceof fr.modeminecraft.space.rocket.LunarRocketEntity)) {
            player.hurt(new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(VACUUM)), 4);
            player.setAirSupply(0);
        }
        footprints(level, player);
    }

    private static void footprints(ServerLevel level, ServerPlayer player) {
        if (!player.onGround() || player.isPassenger() || player.getAbilities().flying
                || !(player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof EvaSuitItem)) {
            return;
        }
        Vec3 now = player.position();
        Vec3 last = LAST_PRINT.get(player.getUUID());
        if (last == null || last.distanceToSqr(now) > 25) {
            LAST_PRINT.put(player.getUUID(), now);
            return;
        }
        double dx = now.x - last.x, dz = now.z - last.z;
        if (dx * dx + dz * dz < 0.75 * 0.75) {
            return;
        }
        LAST_PRINT.put(player.getUUID(), now);
        BlockPos feet = BlockPos.containing(now.x, now.y - 0.05, now.z);
        var ground = level.getBlockState(feet).getBlock().getDescriptionId();
        if (!ground.contains("regolith") && !ground.contains("dust_layer")) {
            return;                                                             // la roche nue ne marque pas
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        boolean left = !LEFT.getOrDefault(player.getUUID(), false);
        LEFT.put(player.getUUID(), left);
        double side = left ? 0.17 : -0.17;
        double rad = Math.toRadians(yaw);
        MoonData.get(level).addPrint(level, new MoonData.Print((float) (now.x + Math.cos(rad) * side), (float) now.y + 0.008f,
                (float) (now.z + Math.sin(rad) * side), (byte) Math.round(yaw / 360 * 256), left));
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        sync(event.getEntity());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        sync(event.getEntity());
    }

    private static void sync(Player player) {
        if (player instanceof ServerPlayer sp && sp.level() instanceof ServerLevel level) {
            LAST_PRINT.remove(sp.getUUID());
            PacketDistributor.sendToPlayer(sp, MoonData.get(level).snapshot());
        }
    }

    /** Envoie un joueur sur la Lune (ou le ramène), au-dessus du sol aux coordonnées données. */
    public static boolean travel(ServerPlayer player, boolean toMoon, double x, double z) {
        ServerLevel target = player.server.getLevel(toMoon ? MOON : Level.OVERWORLD);
        if (target == null) {
            return false;
        }
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        target.getChunk(bx >> 4, bz >> 4);
        int y = target.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
        player.teleportTo(target, x, y + 0.2, z, player.getYRot(), player.getXRot());
        return true;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(net.minecraft.commands.Commands.literal("mmmoon").requires(s -> s.hasPermission(2))
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    boolean toMoon = player.level().dimension() != MOON;
                    BlockPos spawn = player.server.overworld().getSharedSpawnPos();
                    if (!travel(player, toMoon, toMoon ? 0.5 : spawn.getX() + 0.5, toMoon ? 0.5 : spawn.getZ() + 0.5)) {
                        ctx.getSource().sendFailure(Component.translatable("message.modeminecraft.moon.no_dimension"));
                        return 0;
                    }
                    return 1;
                }));
    }

    private MoonPhysics() {}
}
