package fr.modeminecraft.world.nature;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.military.MilType;
import fr.modeminecraft.entity.military.MilVehicleEntity;
import fr.modeminecraft.item.explosive.GasMaskItem;
import fr.modeminecraft.nuclear.RadiationSuitItem;
import fr.modeminecraft.registry.ModDamageTypes;
import fr.modeminecraft.space.EvaSuitItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * Points chauds permanents de la zone d'exclusion : leur position se déduit des coordonnées (identique sur le serveur
 * et les clients). Sans tenue anti-radiation ni véhicule étanche, ils brûlent lentement ; un masque à gaz seul limite
 * les dégâts.
 */
public final class Hotspots {
    private static final ResourceKey<Biome> EXCLUSION =
            ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(ModeMinecraft.MODID, "exclusion_zone"));
    private static final int CELL = 96;

    /** Intensité (0 à 0,55) : 0,02 de bruit de fond partout dans la zone, davantage près d'un point chaud. */
    public static double intensity(Level level, double x, double y, double z) {
        if (level.dimension() != Level.OVERWORLD || !level.getBiome(BlockPos.containing(x, y, z)).is(EXCLUSION)) {
            return 0;
        }
        double best = 0.02;
        int cx = Math.floorDiv((int) Math.floor(x), CELL), cz = Math.floorDiv((int) Math.floor(z), CELL);
        for (int i = cx - 1; i <= cx + 1; i++) {
            for (int j = cz - 1; j <= cz + 1; j++) {
                long h = mix(i * 341873128712L + j * 132897987541L);
                double px = i * CELL + 16 + (h & 63), pz = j * CELL + 16 + (h >>> 8 & 63);
                double radius = 16 + (h >>> 16 & 15), strength = 0.25 + (h >>> 24 & 31) / 100.0;
                double d = Math.hypot(x - px, z - pz);
                if (d < radius) {
                    best = Math.max(best, strength * (1 - d / radius));
                }
            }
        }
        return best;
    }

    private static long mix(long v) {
        v = (v ^ v >>> 30) * 0xBF58476D1CE4E5B9L;
        v = (v ^ v >>> 27) * 0x94D049BB133111EBL;
        return v ^ v >>> 31;
    }

    /** Appelé une fois par seconde par le serveur pour chaque joueur. */
    public static void expose(ServerLevel level, ServerPlayer p) {
        if (p.isCreative() || p.isSpectator() || level.getGameTime() % 40 >= 20) {
            return;                                                             // une dose toutes les deux secondes
        }
        double k = intensity(level, p.getX(), p.getY(), p.getZ());
        if (k < 0.1 || EvaSuitItem.sealed(p)) {
            return;
        }
        if (p.getVehicle() instanceof MilVehicleEntity v && v.type().has(MilType.Flag.BULLETPROOF)) {
            return;                                                             // habitacle blindé surpressé
        }
        if (RadiationSuitItem.fullyProtected(p)) {
            RadiationSuitItem.wear(p, 1);
            return;
        }
        float damage = (float) (k * 6);
        if (p.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof GasMaskItem) {
            damage *= 0.4F;
        }
        p.hurt(level.damageSources().source(ModDamageTypes.RADIATION), damage);
        p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 100, 0, false, false));
    }

    private Hotspots() {}
}
