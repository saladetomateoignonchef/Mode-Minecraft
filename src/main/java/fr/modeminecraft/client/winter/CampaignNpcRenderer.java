package fr.modeminecraft.client.winter;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.winter.CampaignNpc;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Officiers et blouses blanches : silhouette de joueur, une peau par métier et par camp. */
public class CampaignNpcRenderer extends HumanoidMobRenderer<CampaignNpc, PlayerModel<CampaignNpc>> {
    public CampaignNpcRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(CampaignNpc npc) {
        return ModeMinecraft.id("textures/entity/campaign/" + (npc.soviet() ? "urss" : "us") + "_" + npc.role().id() + ".png");
    }
}
