package fr.modeminecraft.item;

import fr.modeminecraft.entity.wild.WildlifeEntity;
import fr.modeminecraft.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Œuf d'apparition d'un animal sauvage du mod. */
public class WildEggItem extends Item {
    public final WildlifeEntity.Kind kind;

    public WildEggItem(WildlifeEntity.Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getLevel() instanceof ServerLevel level) {
            BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
            ModEntities.WILD.get(kind).get().spawn(level, pos, MobSpawnType.SPAWN_EGG);
            ctx.getItemInHand().consume(1, ctx.getPlayer());
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }
}
