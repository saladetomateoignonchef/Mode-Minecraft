package fr.modeminecraft.client.cargo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fr.modeminecraft.entity.cargo.CargoEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Palettes de fret, conteneurs ISO (tôle nervurée, pièces de coin, portes à barres de verrouillage) et caisses levées. */
public class CargoRenderer extends EntityRenderer<CargoEntity> {
    private static final Block[] BODY = {Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE,
            Blocks.LIGHT_GRAY_CONCRETE, Blocks.CYAN_TERRACOTTA};
    private static final Block[] RIB = {Blocks.RED_TERRACOTTA, Blocks.BLUE_WOOL, Blocks.GREEN_TERRACOTTA, Blocks.ORANGE_TERRACOTTA,
            Blocks.GRAY_CONCRETE, Blocks.CYAN_CONCRETE};

    public CargoRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.8f;
    }

    @Override
    public void render(CargoEntity c, float entityYaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-entityYaw));
        BoxDraw d = new BoxDraw(pose, buffer, light);
        switch (c.kind()) {
            case PALLET -> pallet(d);
            case BLOCK -> d.box(c.blockState(), -0.5, 0, -0.5, 1, 1, 1);
            default -> container(c, partial, pose, d);
        }
        pose.popPose();
        super.render(c, entityYaw, partial, pose, buffer, light);
    }

    /** Palette Europe et sa charge filmée. */
    private static void pallet(BoxDraw d) {
        for (int i = 0; i < 5; i++) {                                                    // planches du dessus
            d.box(Blocks.STRIPPED_OAK_WOOD, -0.6, 0.14, -0.6 + i * 0.255, 1.2, 0.04, 0.18);
        }
        for (double x : new double[]{-0.6, -0.07, 0.46}) {                               // dés et passages de fourches
            for (double z : new double[]{-0.6, -0.07, 0.46}) {
                d.box(Blocks.OAK_PLANKS, x, 0.03, z, 0.14, 0.11, 0.14);
            }
        }
        for (double x : new double[]{-0.6, -0.07, 0.46}) {
            d.box(Blocks.STRIPPED_OAK_WOOD, x, 0, -0.6, 0.14, 0.03, 1.2);
        }
        d.box(Blocks.SPRUCE_PLANKS, -0.52, 0.18, -0.52, 1.04, 0.5, 1.04);
        d.box(Blocks.STRIPPED_SPRUCE_WOOD, -0.45, 0.68, -0.45, 0.9, 0.45, 0.9);
        d.box(Blocks.YELLOW_CONCRETE, -0.53, 0.42, -0.53, 1.06, 0.05, 1.06);            // sangle
    }

    private static void container(CargoEntity c, float partial, PoseStack pose, BoxDraw d) {
        Block body = BODY[Math.floorMod(c.color(), BODY.length)], rib = RIB[Math.floorMod(c.color(), RIB.length)];
        double w = c.kind().width, l = c.kind().length, h = c.kind().height;
        double hw = w / 2, hl = l / 2;
        d.box(Blocks.GRAY_CONCRETE, -hw + 0.04, 0.06, -hl + 0.04, w - 0.08, 0.14, l - 0.08);         // plancher
        d.box(body, -hw + 0.03, h - 0.1, -hl + 0.03, w - 0.06, 0.08, l - 0.06);                       // toit
        d.box(body, -hw, 0.2, -hl, 0.07, h - 0.3, l);                                                 // flancs
        d.box(body, hw - 0.07, 0.2, -hl, 0.07, h - 0.3, l);
        d.box(body, -hw, 0.2, -hl, w, h - 0.3, 0.07);                                                 // fond
        for (double z = -hl + 0.45; z < hl - 0.3; z += 0.55) {                                        // nervures de la tôle
            d.box(rib, -hw - 0.035, 0.25, z, 0.05, h - 0.4, 0.22);
            d.box(rib, hw - 0.015, 0.25, z, 0.05, h - 0.4, 0.22);
        }
        for (double x : new double[]{-hw - 0.04, hw - 0.14}) {                                        // montants et pièces de coin
            for (double z : new double[]{-hl - 0.04, hl - 0.14}) {
                d.box(rib, x + 0.02, 0.1, z + 0.02, 0.14, h - 0.2, 0.14);
                d.box(Blocks.IRON_BLOCK, x, 0, z, 0.18, 0.14, 0.18);
                d.box(Blocks.IRON_BLOCK, x, h - 0.14, z, 0.18, 0.14, 0.18);
            }
        }
        // portes : deux vantaux qui pivotent sur les montants, chacun avec ses deux barres
        float open = Mth.lerp(partial, c.doorsO, c.doors);
        for (int side : new int[]{-1, 1}) {
            pose.pushPose();
            pose.translate(side * (hw - 0.05), 0, hl - 0.04);
            pose.mulPose(Axis.YP.rotationDegrees(side * open * 110));
            BoxDraw door = new BoxDraw(pose, d.buffer(), d.light());
            double x = side > 0 ? -(hw - 0.06) : 0.01;
            door.box(body, x, 0.2, -0.03, hw - 0.07, h - 0.32, 0.07);
            for (double at : new double[]{0.3, 0.7}) {
                door.box(Blocks.IRON_BLOCK, x + (hw - 0.07) * at, 0.22, 0.04, 0.04, h - 0.36, 0.04);
                door.box(Blocks.IRON_BLOCK, x + (hw - 0.07) * at - 0.08, 1.05, 0.05, 0.2, 0.05, 0.05);
            }
            pose.popPose();
        }
        if (open > 0.05f) {                                                                           // chargement visible
            for (double z = -hl + 0.3; z < hl - 1.3; z += 1.5) {
                d.box(Blocks.SPRUCE_PLANKS, -hw + 0.15, 0.2, z, 0.9, 0.9, 1.1);
                d.box(Blocks.OAK_PLANKS, 0.1, 0.2, z + 0.2, 0.9, 0.7, 0.9);
            }
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(CargoEntity c) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
