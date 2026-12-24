package fr.modeminecraft.client.cargo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fr.modeminecraft.entity.cargo.GantryEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import org.joml.Vector3f;

/** Portique à conteneurs (pieds en treillis, rails, flèche, cabine) et pont roulant de hangar (poutre, palan, pendante). */
public class GantryRenderer extends EntityRenderer<GantryEntity> {
    public GantryRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(GantryEntity e, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return e.distanceToSqr(x, y, z) < 220 * 220 && frustum.isVisible(e.getBoundingBoxForCulling());
    }

    @Override
    public void render(GantryEntity g, float entityYaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        float offX = Mth.lerp(partial, g.offXO, g.offX()), offZ = Mth.lerp(partial, g.offZO, g.offZ());
        float cable = Mth.lerp(partial, g.cableO, g.cable()), h = g.height(), span = g.span();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-g.getYRot()));                   // repère local : +z devant, -x à droite
        BoxDraw d = new BoxDraw(pose, buffer, light);
        boolean port = g.kind() == GantryEntity.Kind.PORT;
        double tx = -offX, tz = offZ;                                          // « droite » = -x dans ce repère
        double carriageY;
        if (port) {
            port(g, d, pose, buffer, light, tx, tz, h, span);
            carriageY = h - 0.7;
        } else {
            bridge(g, d, tx, tz, h, span);
            carriageY = h - 0.8;
        }
        // câbles et palonnier
        double sy = h - 1.2 - cable;
        for (double[] c : port ? new double[][]{{-0.8, -0.4}, {0.8, -0.4}, {-0.8, 0.4}, {0.8, 0.4}} : new double[][]{{0, 0}}) {
            d.beam(Blocks.BLACK_CONCRETE, new Vector3f((float) (tx + c[0] * 0.6), (float) carriageY, (float) (tz + c[1])),
                    new Vector3f((float) (tx + c[0]), (float) sy + 0.15f, (float) (tz + c[1])), 0.06f);
        }
        if (port) {
            // palonnier : cadre jaune à la taille du conteneur (le long du quai), verrous tournants aux coins
            double half = g.heldLoad() instanceof fr.modeminecraft.entity.cargo.CargoEntity c && c.kind().container() ? c.kind().length / 2 : 3.0;
            d.centered(Blocks.YELLOW_CONCRETE, tx, sy, tz, half * 2, 0.18, 0.35);
            d.centered(Blocks.BLACK_CONCRETE, tx, sy + 0.18, tz, 1.8, 0.25, 1.0);
            for (double x : new double[]{-half + 0.1, half - 0.1}) {
                d.centered(Blocks.YELLOW_CONCRETE, tx + x, sy, tz, 0.2, 0.18, 2.3);
                for (double z : new double[]{-1.05, 1.05}) {
                    d.centered(Blocks.IRON_BLOCK, tx + x, sy - 0.14, tz + z, 0.18, 0.16, 0.18);
                }
            }
        } else {
            d.centered(Blocks.YELLOW_CONCRETE, tx, sy - 0.15, tz, 0.4, 0.4, 0.3);
            d.centered(Blocks.IRON_BLOCK, tx, sy - 0.45, tz, 0.1, 0.3, 0.1);
            d.centered(Blocks.IRON_BLOCK, tx + 0.08, sy - 0.45, tz, 0.2, 0.08, 0.1);
        }
        pose.popPose();
        super.render(g, entityYaw, partial, pose, buffer, light);
    }

    private static void port(GantryEntity g, BoxDraw d, PoseStack pose, MultiBufferSource buffer, int light,
                             double tx, double tz, float h, float span) {
        float lateral = (float) -g.offX(), travel = g.travel(), lz = GantryEntity.LEG_Z;
        // rails au sol sur toute la course
        for (double z : new double[]{-lz, lz}) {
            d.box(Blocks.IRON_BLOCK, -travel - span - 1.5, 0.001, z - 0.12, (travel + span + 1.5) * 2, 0.1, 0.24);
        }
        for (double x : new double[]{lateral - span, lateral + span}) {
            for (double z : new double[]{-lz, lz}) {
                d.centered(Blocks.BLACK_CONCRETE, x, 0.1, z, 1.2, 0.5, 2.0);                       // bogie
                d.centered(Blocks.GRAY_CONCRETE, x, 0, z - 0.7, 0.5, 0.5, 0.5);
                d.centered(Blocks.GRAY_CONCRETE, x, 0, z + 0.7, 0.5, 0.5, 0.5);
                d.centered(Blocks.YELLOW_CONCRETE, x, 0.6, z, 0.75, h - 0.6, 0.75);                // pied
                d.centered(Blocks.BLACK_CONCRETE, x, 1.4, z, 0.8, 0.3, 0.8);
            }
            // contreventements d'un même côté
            d.centered(Blocks.YELLOW_CONCRETE, x, h * 0.45, 0, 0.35, 0.35, lz * 2);
            d.beam(Blocks.YELLOW_CONCRETE, v(x, h * 0.45, -lz), v(x, h - 0.2, lz), 0.22f);
            d.beam(Blocks.YELLOW_CONCRETE, v(x, h * 0.45, lz), v(x, h - 0.2, -lz), 0.22f);
            d.centered(Blocks.YELLOW_CONCRETE, x, h - 0.4, 0, 0.8, 0.8, lz * 2 + 0.8);
        }
        for (double z : new double[]{-lz, lz}) {
            d.box(Blocks.YELLOW_CONCRETE, lateral - span, h - 0.35, z - 0.3, span * 2, 0.6, 0.6);
        }
        // flèche : deux poutres, traverses, pylône et tirants
        double back = GantryEntity.BOOM_BACK, front = GantryEntity.BOOM_FRONT;
        for (double x : new double[]{lateral - 1.7, lateral + 1.7}) {
            d.box(Blocks.YELLOW_CONCRETE, x - 0.2, h, back, 0.4, 0.7, front - back);
            d.box(Blocks.YELLOW_CONCRETE, x - 0.2, h + 0.7, -0.3, 0.4, 6, 0.6);
            d.beam(Blocks.IRON_BLOCK, v(x, h + 6.6, 0), v(x, h + 0.7, front - 1), 0.12f);
            d.beam(Blocks.IRON_BLOCK, v(x, h + 6.6, 0), v(x, h + 0.7, back + 1), 0.12f);
            d.beam(Blocks.IRON_BLOCK, v(x, h + 6.6, 0), v(x, h + 0.7, front * 0.5), 0.1f);
        }
        for (double z = back; z <= front; z += 3.4) {
            d.box(Blocks.YELLOW_CONCRETE, lateral - 1.7, h + 0.25, z, 3.4, 0.2, 0.25);
        }
        d.box(Blocks.GRAY_CONCRETE, lateral - 2.2, h - 0.2, back - 0.4, 4.4, 1.6, 2.6);             // machinerie et contrepoids
        d.box(Blocks.BLACK_CONCRETE, lateral - 2.22, h + 0.4, back - 0.42, 4.44, 0.25, 2.64);
        d.box(Blocks.YELLOW_CONCRETE, lateral - 1.9, h + 6.7, -0.4, 3.8, 0.4, 0.8);
        boolean blink = (g.tickCount / 12) % 2 == 0;
        BoxDraw lamp = new BoxDraw(pose, buffer, blink ? LightTexture.FULL_BRIGHT : light);
        lamp.centered(blink ? Blocks.SHROOMLIGHT : Blocks.RED_CONCRETE, lateral, h + 7.1, 0, 0.35, 0.35, 0.35);
        // ascenseur du pied avant droit : gaine et cage
        double ex = lateral - span - 0.75;
        for (double z : new double[]{lz - 0.45, lz + 0.45}) {
            d.centered(Blocks.IRON_BLOCK, ex, 0.6, z, 0.08, h - 1, 0.08);
        }
        d.centered(Blocks.LIGHT_GRAY_CONCRETE, ex, 0.1, lz, 0.9, 0.12, 0.9);
        d.centered(Blocks.LIGHT_GRAY_CONCRETE, ex, 2.4, lz, 0.9, 0.12, 0.9);
        lamp.centered(Blocks.SEA_LANTERN, ex, 2.25, lz, 0.25, 0.12, 0.25);
        // chariot et cabine vitrée du grutier (ouverte vers le bas et vers l'avant)
        d.centered(Blocks.GRAY_CONCRETE, lateral + (tx - lateral), h - 0.7, tz, 4.0, 0.7, 2.0);
        double cz = tz - 2.2, cy = h - 3.8;
        for (double e : new double[]{-0.79, 0.79}) {                        // plancher vitré : un simple cadre
            d.centered(Blocks.YELLOW_CONCRETE, tx, cy, cz + e, 1.7, 0.12, 0.12);
            d.centered(Blocks.YELLOW_CONCRETE, tx + e, cy, cz, 0.12, 0.12, 1.46);
        }
        d.centered(Blocks.GLASS, tx, cy + 0.04, cz, 1.46, 0.03, 1.46);
        d.centered(Blocks.YELLOW_CONCRETE, tx, cy + 2.2, cz, 1.7, 0.15, 1.7);
        for (double x : new double[]{-0.8, 0.8}) {
            for (double z : new double[]{-0.8, 0.8}) {
                d.centered(Blocks.YELLOW_CONCRETE, tx + x, cy, cz + z, 0.1, 2.2, 0.1);
            }
            d.centered(Blocks.GLASS, tx + x, cy + 0.12, cz, 0.04, 2.08, 1.5);
        }
        d.centered(Blocks.GLASS, tx, cy + 0.12, cz - 0.82, 1.5, 2.08, 0.04);
        d.centered(Blocks.BLACK_CONCRETE, tx, cy + 0.12, cz - 0.35, 0.5, 0.45, 0.4);                  // siège
        d.centered(Blocks.BLACK_CONCRETE, tx - 0.5, cy + 0.12, cz + 0.2, 0.2, 0.6, 0.3);             // pupitres
        d.centered(Blocks.BLACK_CONCRETE, tx + 0.5, cy + 0.12, cz + 0.2, 0.2, 0.6, 0.3);
        for (double x : new double[]{-0.5, 0.5}) {
            d.centered(Blocks.RED_CONCRETE, tx + x, cy + 0.72, cz + 0.2, 0.1, 0.18, 0.1);
            d.centered(Blocks.IRON_BLOCK, tx + x, h - 1.6, cz - 0.6, 0.12, 0.95, 0.12);              // suspente
        }
    }

    private static void bridge(GantryEntity g, BoxDraw d, double tx, double tz, float h, float span) {
        float travel = g.travel();
        for (double x : new double[]{-span, span}) {                                                  // chemins de roulement
            d.box(Blocks.GRAY_CONCRETE, x - 0.2, h + 0.35, -travel - 0.8, 0.4, 0.35, (travel + 0.8) * 2);
            d.centered(Blocks.BLACK_CONCRETE, x, h + 0.05, tz, 0.5, 0.45, 1.4);                        // sommiers
        }
        for (double z : new double[]{-0.45, 0.45}) {                                                  // bipoutre
            d.box(Blocks.YELLOW_CONCRETE, -span, h - 0.25, tz + z - 0.15, span * 2, 0.55, 0.3);
        }
        for (double x = -span + 1; x < span - 0.5; x += 1.5) {
            d.box(Blocks.BLACK_CONCRETE, x, h - 0.26, tz - 0.62, 0.5, 0.15, 0.04);
        }
        d.centered(Blocks.GRAY_CONCRETE, tx, h - 0.8, tz, 1.1, 0.6, 1.1);                             // chariot et moteur de levage
        d.centered(Blocks.YELLOW_CONCRETE, tx, h - 0.75, tz, 0.6, 0.5, 1.3);
        // boîtier de commande pendant
        d.beam(Blocks.BLACK_CONCRETE, v(tx + 0.5, h - 0.8, tz), v(tx, 1.65, tz), 0.05f);
        d.centered(Blocks.YELLOW_CONCRETE, tx, 1.05, tz, 0.3, 0.6, 0.18);
        d.centered(Blocks.RED_CONCRETE, tx, 1.45, tz + 0.1, 0.12, 0.12, 0.05);
        d.centered(Blocks.LIME_CONCRETE, tx, 1.25, tz + 0.1, 0.12, 0.12, 0.05);
        d.centered(Blocks.BLACK_CONCRETE, tx, 1.1, tz + 0.1, 0.12, 0.08, 0.05);
    }

    private static Vector3f v(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(GantryEntity g) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
