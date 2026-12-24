package fr.modeminecraft.space.rocket;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Pose une fusée complète à l'endroit visé (dégagement vertical requis). */
public class LunarRocketItem extends Item {
    private final boolean soviet;

    public LunarRocketItem(boolean soviet, Properties properties) {
        super(properties);
        this.soviet = soviet;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        var rocket = (soviet ? RocketRegistry.ROCKET_URSS : RocketRegistry.ROCKET_US).get().create(level);
        if (rocket == null) {
            return InteractionResult.FAIL;
        }
        rocket.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        level.addFreshEntity(rocket);
        context.getItemInHand().consume(1, context.getPlayer());
        return InteractionResult.CONSUME;
    }
}
