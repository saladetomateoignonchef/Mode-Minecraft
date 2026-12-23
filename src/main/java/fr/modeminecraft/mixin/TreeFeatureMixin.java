package fr.modeminecraft.mixin;

import fr.modeminecraft.world.city.CityGreenery;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.levelgen.feature.BambooFeature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Arbres et bambous, à la génération seulement (ce que le joueur plante pousse normalement). */
@Mixin({TreeFeature.class, BambooFeature.class})
public class TreeFeatureMixin {
    @Inject(method = "place(Lnet/minecraft/world/level/levelgen/feature/FeaturePlaceContext;)Z", at = @At("HEAD"), cancellable = true)
    private void modeminecraft$keepCitiesClear(FeaturePlaceContext<?> context, CallbackInfoReturnable<Boolean> cir) {
        if (context.level() instanceof WorldGenRegion && CityGreenery.keepClear(context.level(), context.chunkGenerator(), context.origin())) {
            cir.setReturnValue(false);
        }
    }
}
