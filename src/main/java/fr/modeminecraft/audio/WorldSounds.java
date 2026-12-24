package fr.modeminecraft.audio;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.item.gun.GunItem;
import fr.modeminecraft.item.melee.MeleeEvents;
import fr.modeminecraft.item.melee.MeleeWeaponItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sons déclenchés par le jeu : dégainage et rengainage, coups dans le vide, impacts sur les chairs, l'armure, le bois et la
 * pierre, sortie de l'équipement d'une arme à feu, et détonations à couches pour toutes les explosions.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID)
public final class WorldSounds {
    private static final Map<UUID, Item> HELD = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> SWING = new ConcurrentHashMap<>();

    private static String id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).getPath();
    }

    private static void at(LivingEntity e, String name, float volume, float pitch) {
        Audio.play(e.level(), e.getX(), e.getY(0.75), e.getZ(), name, SoundSource.PLAYERS, volume, pitch);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.isSpectator()) {
            return;
        }
        Item now = p.getMainHandItem().getItem();
        Item before = HELD.put(p.getUUID(), now);
        if (before != null && before != now) {
            if (before instanceof MeleeWeaponItem) {
                at(p, "melee." + id(before) + ".sheath", 0.8f, 1f);
            } else if (before instanceof GunItem && !(now instanceof GunItem)) {
                at(p, "weapon." + id(before) + ".equip", 0.5f, 0.9f);
            }
            if (now instanceof MeleeWeaponItem) {
                at(p, "melee." + id(now) + ".draw", 0.9f, 1f);
            } else if (now instanceof GunItem) {
                at(p, "weapon." + id(now) + ".equip", 0.7f, 1f);
            }
        }
        // coup porté (même dans le vide) : souffle de la lame, plus grave sur le troisième coup du combo
        if (now instanceof MeleeWeaponItem) {
            boolean fresh = p.swinging && p.swingTime == 0;
            Integer last = SWING.get(p.getUUID());
            if (fresh && (last == null || p.tickCount - last > 3)) {
                SWING.put(p.getUUID(), p.tickCount);
                at(p, "melee." + id(now) + (MeleeEvents.comboIndex(p) == 2 ? ".swing_heavy" : ".swing_light"), 0.8f,
                        0.94f + p.getRandom().nextFloat() * 0.12f);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HELD.remove(event.getEntity().getUUID());
        SWING.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onHit(LivingDamageEvent.Post event) {
        if (event.getSource().getDirectEntity() instanceof Player player && event.getEntity() != player
                && player.getMainHandItem().getItem() instanceof MeleeWeaponItem weapon && !player.level().isClientSide) {
            LivingEntity target = event.getEntity();
            at(target, "melee." + id(weapon) + (target.getArmorValue() > 6 ? ".hit_armor" : ".hit_flesh"), 1f,
                    0.93f + player.getRandom().nextFloat() * 0.14f);
        }
    }

    @SubscribeEvent
    public static void onHitBlock(PlayerInteractEvent.LeftClickBlock event) {
        Player p = event.getEntity();
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START || !(p.level() instanceof ServerLevel level)
                || !(p.getMainHandItem().getItem() instanceof MeleeWeaponItem weapon)) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        SoundType type = state.getSoundType();
        boolean wood = type == SoundType.WOOD || type == SoundType.NETHER_WOOD || type == SoundType.BAMBOO_WOOD
                || type == SoundType.CHERRY_WOOD || type == SoundType.LADDER;
        boolean hard = !wood && state.getDestroySpeed(level, pos) >= 1f;
        if (!wood && !hard) {
            return;
        }
        Vec3 hit = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(event.getFace() == null ? net.minecraft.core.Direction.UP.getNormal()
                : event.getFace().getNormal()).scale(0.52));
        Audio.play(level, hit.x, hit.y, hit.z, "melee." + id(weapon) + (wood ? ".hit_wood" : ".hit_stone"), SoundSource.PLAYERS, 0.9f,
                0.94f + p.getRandom().nextFloat() * 0.12f);
        if (hard) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, hit.x, hit.y, hit.z, 8, 0.05, 0.05, 0.05, 0.2);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        var explosion = event.getExplosion();
        float radius = explosion.radius();
        if (event.getLevel().isClientSide() || radius < 1.5f
                || explosion.getDirectSourceEntity() instanceof net.minecraft.world.entity.projectile.windcharge.AbstractWindCharge) {
            return;
        }
        boolean big = radius >= 4;
        Audio.layered(event.getLevel(), explosion.center(), big ? "explosion.big" : "explosion.small", big ? Audio.MAX_RANGE : 220,
                1f, 0.93f + event.getLevel().random.nextFloat() * 0.14f, -1);
    }

    private WorldSounds() {}
}
