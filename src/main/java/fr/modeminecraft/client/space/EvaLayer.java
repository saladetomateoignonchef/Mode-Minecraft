package fr.modeminecraft.client.space;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.client.RenderLod;
import fr.modeminecraft.registry.ModDataComponents;
import fr.modeminecraft.space.EvaSuitItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * La combinaison EVA en 3D : chaque pièce est dessinée sur la partie du corps qu'elle couvre et suit donc la marche,
 * la course et l'accroupissement ; la visière dorée bascule sur ses glissières.
 */
public class EvaLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final String[] PARTS = {"helmet", "visor", "chest", "arm_l", "arm_r", "leg_l", "leg_r", "boot_l", "boot_r"};
    private static final String[] DUSTY = {"arm_l", "arm_r", "leg_l", "leg_r", "boot_l", "boot_r"};
    /** Durée du mouvement de la visière, en ticks. */
    private static final int VISOR_TICKS = 9;

    public EvaLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    public static ModelResourceLocation part(boolean soviet, String part) {
        return ModelResourceLocation.standalone(ModeMinecraft.id("item/eva/" + (soviet ? "soviet_" : "us_") + part));
    }

    public static List<ModelResourceLocation> allParts() {
        List<ModelResourceLocation> out = new ArrayList<>();
        for (boolean soviet : new boolean[]{false, true}) {
            for (String p : PARTS) {
                out.add(part(soviet, p));
            }
            for (String p : DUSTY) {
                out.add(part(soviet, p + "_dusty"));
            }
        }
        return out;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (RenderLod.far(entity) && entity != Minecraft.getInstance().player) {
            return;
        }
        M model = getParentModel();
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (head.getItem() instanceof EvaSuitItem helmet) {
            pose.pushPose();
            model.head.translateAndRotate(pose);
            enter(pose, 0, -4, 0);
            draw(pose, buffers, light, head, part(helmet.soviet, "helmet"));
            float raised = visorRaised(head, entity.level().getGameTime() + partialTick);
            pose.pushPose();
            pose.translate(0, (9 - 8) / 16f, (8.4f - 8) / 16f);
            pose.mulPose(Axis.XP.rotationDegrees(75 * raised));
            pose.translate(0, -(9 - 8) / 16f, -(8.4f - 8) / 16f);
            draw(pose, buffers, light, head, part(helmet.soviet, "visor"));
            pose.popPose();
            pose.popPose();
        }
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.getItem() instanceof EvaSuitItem suit) {
            limb(pose, buffers, light, chest, model.body, part(suit.soviet, "chest"), 0, 6, 0);
            limb(pose, buffers, light, chest, model.leftArm, part(suit.soviet, dirty(chest, "arm_l")), 1, 4, 0);
            limb(pose, buffers, light, chest, model.rightArm, part(suit.soviet, dirty(chest, "arm_r")), -1, 4, 0);
        }
        ItemStack legs = entity.getItemBySlot(EquipmentSlot.LEGS);
        if (legs.getItem() instanceof EvaSuitItem suit) {
            limb(pose, buffers, light, legs, model.leftLeg, part(suit.soviet, dirty(legs, "leg_l")), 0, 6, 0);
            limb(pose, buffers, light, legs, model.rightLeg, part(suit.soviet, dirty(legs, "leg_r")), 0, 6, 0);
        }
        ItemStack feet = entity.getItemBySlot(EquipmentSlot.FEET);
        if (feet.getItem() instanceof EvaSuitItem suit) {
            limb(pose, buffers, light, feet, model.leftLeg, part(suit.soviet, dirty(feet, "boot_l")), 0, 6, 0);
            limb(pose, buffers, light, feet, model.rightLeg, part(suit.soviet, dirty(feet, "boot_r")), 0, 6, 0);
        }
    }

    private static String dirty(ItemStack stack, String part) {
        return stack.getOrDefault(ModDataComponents.EVA_DIRT.get(), 0) >= 40 ? part + "_dusty" : part;
    }

    /** Position de la visière : 0 = abaissée, 1 = relevée. */
    public static float visorRaised(ItemStack helmet, float time) {
        boolean raised = helmet.getOrDefault(ModDataComponents.HELMET_MODULE.get(), false);
        float since = time - helmet.getOrDefault(ModDataComponents.HELMET_MODULE_TIME.get(), -1000L);
        float k = Mth.clamp(since / VISOR_TICKS, 0, 1);
        k = k * k * (3 - 2 * k);
        return raised ? k : 1 - k;
    }

    private static void enter(PoseStack pose, float x, float y, float z) {
        pose.translate(x / 16f, y / 16f, z / 16f);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
    }

    /** Dessine une pièce centrée au point (x, y, z), en pixels, du repère de la partie du corps. */
    static void limb(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack, ModelPart bodyPart,
                     ModelResourceLocation model, float x, float y, float z) {
        pose.pushPose();
        bodyPart.translateAndRotate(pose);
        enter(pose, x, y, z);
        draw(pose, buffers, light, stack, model);
        pose.popPose();
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack, ModelResourceLocation model) {
        Minecraft mc = Minecraft.getInstance();
        mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY,
                mc.getModelManager().getModel(model));
    }
}
