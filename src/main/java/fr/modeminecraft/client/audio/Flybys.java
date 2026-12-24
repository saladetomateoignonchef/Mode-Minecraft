package fr.modeminecraft.client.audio;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.BulletEntity;
import fr.modeminecraft.entity.military.ShellEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.HashSet;
import java.util.Set;

/**
 * Projectiles qui passent près du joueur : claquement supersonique ou sifflement d'une balle à moins de 5 blocs, sifflement
 * descendant d'un obus avant son arrivée.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class Flybys {
    private static final Set<Integer> HEARD = new HashSet<>();

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (mc.level == null || p == null || mc.isPaused()) {
            HEARD.clear();
            return;
        }
        Vec3 ear = p.getEyePosition();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof BulletEntity b && b.getOwner() != p) {
                Vec3 v = b.getDeltaMovement();
                double speed = v.length();
                if (speed < 0.5 || HEARD.contains(b.getId())) {
                    continue;
                }
                // point de la trajectoire (un pas avant, un pas après) le plus proche de l'oreille
                Vec3 from = b.position().subtract(v), seg = v.scale(2);
                double k = Math.clamp(ear.subtract(from).dot(seg) / seg.lengthSqr(), 0, 1);
                Vec3 near = from.add(seg.scale(k));
                double d = near.distanceTo(ear);
                if (d < 5 && k > 0.02) {
                    HEARD.add(b.getId());
                    SoundRouter.positional(speed > 3.2 ? "ballistic.crack" : "ballistic.whizz", SoundSource.PLAYERS, near,
                            (float) (1 - d / 9), 0.9f + mc.level.random.nextFloat() * 0.2f, 0);
                }
            } else if (e instanceof ShellEntity s && !HEARD.contains(s.getId())) {
                Vec3 v = s.getDeltaMovement();
                Vec3 to = ear.subtract(s.position());
                double d = Math.hypot(to.x, to.z);
                if (v.y < -0.25 && d < 45 && s.getY() > p.getY() + 4 && v.x * to.x + v.z * to.z >= 0) {
                    HEARD.add(s.getId());
                    SoundRouter.positional("ballistic.shell_whistle", SoundSource.PLAYERS, s.position(), (float) (1 - d / 60), 1f, 0);
                }
            }
        }
        if (HEARD.size() > 400) {
            HEARD.clear();
        }
    }

    private Flybys() {}
}
