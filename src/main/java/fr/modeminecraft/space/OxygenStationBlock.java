package fr.modeminecraft.space;

import com.mojang.serialization.MapCodec;
import fr.modeminecraft.registry.ModDataComponents;
import fr.modeminecraft.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Borne d'oxygène : clic droit, elle refait le plein d'O₂ et de batterie de la combinaison et souffle la poussière. */
public class OxygenStationBlock extends HorizontalDirectionalBlock {
    private static final VoxelShape SHAPE = Block.box(1, 0, 3, 15, 15, 13);
    private static final VoxelShape SHAPE_SIDE = Block.box(3, 0, 1, 13, 15, 15);

    public OxygenStationBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(OxygenStationBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? SHAPE : SHAPE_SIDE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Inventory inv = player.getInventory();
        boolean found = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.getItem() instanceof EvaSuitItem suit) {
                found = true;
                stack.remove(ModDataComponents.EVA_DIRT.get());
                if (suit.getEquipmentSlot() == net.minecraft.world.entity.EquipmentSlot.CHEST) {
                    EvaSuitItem.setOxygen(stack, EvaSuitItem.MAX);
                    EvaSuitItem.setPower(stack, EvaSuitItem.MAX);
                }
            }
        }
        if (!found) {
            player.displayClientMessage(Component.translatable("message.modeminecraft.eva.no_suit"), true);
            return InteractionResult.CONSUME;
        }
        level.playSound(null, pos, ModSounds.EVA_HISS.get(), SoundSource.BLOCKS, 0.8f, 1.0f);
        player.displayClientMessage(Component.translatable("message.modeminecraft.eva.refill"), true);
        return InteractionResult.CONSUME;
    }
}
