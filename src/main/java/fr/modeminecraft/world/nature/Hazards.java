package fr.modeminecraft.world.nature;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Eaux acides des zones volcaniques et virevoltants des déserts. */
@EventBusSubscriber(modid = ModeMinecraft.MODID)
public final class Hazards {
    private static final ResourceKey<Biome> VOLCANIC = ResourceKey.create(Registries.BIOME, ModeMinecraft.id("volcanic"));
    private static final ResourceKey<Biome> ARAL = ResourceKey.create(Registries.BIOME, ModeMinecraft.id("aral_steppe"));

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.isSpectator() || p.level().dimension() != Level.OVERWORLD) {
            return;
        }
        ServerLevel level = p.serverLevel();
        if (p.tickCount % 20 == 0 && !p.isCreative() && p.isInWater() && p.getVehicle() == null && level.getBiome(p.blockPosition()).is(VOLCANIC)) {
            p.hurt(level.damageSources().hotFloor(), 2f);
        }
        if (p.tickCount % 90 != 0 || level.getRandom().nextInt(3) != 0) {
            return;
        }
        var biome = level.getBiome(p.blockPosition());
        if (!(biome.is(Biomes.DESERT) || biome.is(BiomeTags.IS_BADLANDS) || biome.is(ARAL))) {
            return;
        }
        double wind = fr.modeminecraft.client.nature.NatureClock.windAngle(level.getDayTime());
        int x = (int) (p.getX() - Math.cos(wind) * 22 + level.getRandom().nextInt(21) - 10);
        int z = (int) (p.getZ() - Math.sin(wind) * 22 + level.getRandom().nextInt(21) - 10);
        if (!level.hasChunkAt(new BlockPos(x, 64, z))) {
            return;
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        var ground = level.getBlockState(new BlockPos(x, y - 1, z));
        if ((ground.is(BlockTags.SAND) || ground.is(BlockTags.TERRACOTTA) || ground.is(BlockTags.DIRT))
                && level.getEntitiesOfClass(fr.modeminecraft.entity.TumbleweedEntity.class, p.getBoundingBox().inflate(48)).size() < 4) {
            var weed = ModEntities.TUMBLEWEED.get().create(level);
            if (weed != null) {
                weed.moveTo(x + 0.5, y + 0.2, z + 0.5);
                level.addFreshEntity(weed);
            }
        }
    }

    private Hazards() {}
}
