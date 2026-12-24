package fr.modeminecraft.mixin.client;

import fr.modeminecraft.client.winter.WinterClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hiver nucléaire : le ciel bleu disparaît sous un voile de cendres gris ocre. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void modeminecraft$ashSky(Vec3 pos, float partial, CallbackInfoReturnable<Vec3> cir) {
        int winter = WinterClient.winter((ClientLevel) (Object) this);
        if (winter > 0) {
            cir.setReturnValue(WinterClient.sky(cir.getReturnValue(), winter));
        }
    }
}
