package fr.modeminecraft.item;

import fr.modeminecraft.entity.crane.CraneEntity;
import fr.modeminecraft.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/** « Grue Offshore Hydraulique » : se déploie sur un socle libre de 3 x 3. */
public class CraneItem extends Item {
    public CraneItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 2, 1))) {
            if (!level.getBlockState(p).canBeReplaced()) {
                if (!level.isClientSide && ctx.getPlayer() != null) {
                    ctx.getPlayer().displayClientMessage(Component.translatable("message.modeminecraft.crane.noroom")
                            .withStyle(ChatFormatting.RED), true);
                }
                return InteractionResult.FAIL;
            }
        }
        if (!level.isClientSide) {
            CraneEntity crane = ModEntities.OFFSHORE_CRANE.get().create(level);
            if (crane == null) {
                return InteractionResult.FAIL;
            }
            float yaw = ctx.getPlayer() == null ? 0 : Math.round(ctx.getPlayer().getYRot() / 90f) * 90f;
            crane.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
            crane.setTurret(yaw);
            level.addFreshEntity(crane);
            ctx.getItemInHand().consume(1, ctx.getPlayer());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext c, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.modeminecraft.crane").withStyle(ChatFormatting.DARK_GRAY));
    }
}
