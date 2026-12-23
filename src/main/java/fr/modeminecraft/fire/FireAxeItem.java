package fr.modeminecraft.fire;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

/** Hache de pompier : force une porte ou une vitre d'un coup (clic droit). Les portes blindées résistent. */
public class FireAxeItem extends AxeItem {
    public FireAxeItem(Properties p) {
        super(Tiers.IRON, p);
    }

    private static boolean breakable(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        float hardness = s.getDestroySpeed(level, pos);
        return hardness >= 0 && hardness <= 6 && (s.getBlock() instanceof DoorBlock || s.is(Tags.Blocks.GLASS_BLOCKS)
                || s.is(Tags.Blocks.GLASS_PANES) || s.getBlock() instanceof StainedGlassBlock || s.getBlock() instanceof StainedGlassPaneBlock);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (!breakable(level, ctx.getClickedPos()) || ctx.getPlayer() != null && !ctx.getPlayer().mayBuild()) {
            return super.useOn(ctx);
        }
        if (!level.isClientSide) {
            level.destroyBlock(ctx.getClickedPos(), true, ctx.getPlayer());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return state.getBlock() instanceof DoorBlock || state.is(Tags.Blocks.GLASS_BLOCKS) ? 24f : super.getDestroySpeed(stack, state);
    }
}
