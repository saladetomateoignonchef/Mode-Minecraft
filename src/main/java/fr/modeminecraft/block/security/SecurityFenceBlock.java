package fr.modeminecraft.block.security;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Grillage haute sécurité : pans à maille fine qui se raccordent, poteau sur plot en béton tous les quatre blocs, panneau
 * d'interdiction en option (clic droit pour le lire). Trop haut et sans prise pour être escaladé.
 */
public class SecurityFenceBlock extends IronBarsBlock {
    public enum Sign implements StringRepresentable {
        NONE, US, USSR, CIVIL;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final BooleanProperty POST = BooleanProperty.create("post");
    public static final EnumProperty<Sign> SIGN = EnumProperty.create("sign", Sign.class);

    public SecurityFenceBlock(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(POST, false).setValue(SIGN, Sign.NONE));
    }

    /** Un poteau tous les quatre blocs, quel que soit le sens de la clôture. */
    public static boolean postAt(BlockPos pos) {
        return Math.floorMod(pos.getX() + pos.getZ(), 4) == 0;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return super.getStateForPlacement(ctx).setValue(POST, postAt(ctx.getClickedPos()));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(POST, SIGN);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction side) {
        return false;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        Sign sign = state.getValue(SIGN);
        if (sign == Sign.NONE) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("message.modeminecraft.security.sign_" + sign.getSerializedName())
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
