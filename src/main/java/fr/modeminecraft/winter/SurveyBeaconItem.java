package fr.modeminecraft.winter;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Balise topographique (réquisition du pas de tir) ou ballon-sonde (stations météo), posé au sol. */
public class SurveyBeaconItem extends Item {
    private final boolean balloon;

    public SurveyBeaconItem(boolean balloon, Properties properties) {
        super(properties);
        this.balloon = balloon;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() instanceof ServerPlayer p) {
            var pos = context.getClickedPos().relative(context.getClickedFace());
            boolean placed = balloon ? Campaign.deployStation(p, pos) : Campaign.placeBeacon(p, pos);
            if (placed) {
                context.getItemInHand().consume(1, p);
            }
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }
}
