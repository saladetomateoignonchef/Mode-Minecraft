package fr.modeminecraft.block.city;

import fr.modeminecraft.entity.ElectricCarEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Borne de recharge (standard ou rapide) : clic droit pour brancher la voiture électrique garée à côté, clic droit
 * pour débrancher. L'écran clignote pendant la charge et reste vert à 100 %.
 */
public class ChargerBlock extends Block {
    /** 0 libre, 1 et 2 charge en cours (clignotement), 3 batterie pleine. */
    public static final IntegerProperty STATUS = IntegerProperty.create("status", 0, 3);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 16, 13);

    private final boolean fast;

    public ChargerBlock(boolean fast, Properties p) {
        super(p);
        this.fast = fast;
        registerDefaultState(stateDefinition.any().setValue(STATUS, 0).setValue(FACING, Direction.NORTH));
    }

    public boolean fast() {
        return fast;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(STATUS, FACING);
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    public static void status(Level level, BlockPos pos, int status) {
        BlockState s = level.getBlockState(pos);
        if (s.getBlock() instanceof ChargerBlock && s.getValue(STATUS) != status) {
            level.setBlock(pos, s.setValue(STATUS, status), Block.UPDATE_CLIENTS);
        }
    }

    private void say(Player p, String key, Object... args) {
        p.displayClientMessage(Component.translatable(key, args).withStyle(ChatFormatting.AQUA), true);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        ElectricCarEntity best = null;
        for (ElectricCarEntity car : level.getEntitiesOfClass(ElectricCarEntity.class, new AABB(pos).inflate(5))) {
            if (car.charger().map(pos::equals).orElse(false)) {
                car.unplug();
                level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.8f, 1.6f);
                say(player, "message.modeminecraft.ev.unplugged", Math.round(car.battery()));
                return InteractionResult.CONSUME;
            }
            if (best == null || car.distanceToSqr(pos.getCenter()) < best.distanceToSqr(pos.getCenter())) {
                best = car;
            }
        }
        // supercar électrique à côté (et plus proche) : on la branche
        fr.modeminecraft.supercar.SupercarEntity sport = null;
        for (var car : level.getEntitiesOfClass(fr.modeminecraft.supercar.SupercarEntity.class, new AABB(pos).inflate(5),
                c -> c.model().electric)) {
            if (car.plug().map(pos::equals).orElse(false)) {
                car.unplug();
                level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.8f, 1.6f);
                say(player, "message.modeminecraft.ev.unplugged", Math.round(car.energy()));
                return InteractionResult.CONSUME;
            }
            if (sport == null || car.distanceToSqr(pos.getCenter()) < sport.distanceToSqr(pos.getCenter())) {
                sport = car;
            }
        }
        if (sport != null && Math.abs(sport.syncedSpeed()) < 0.03f
                && (best == null || sport.distanceToSqr(pos.getCenter()) < best.distanceToSqr(pos.getCenter()))) {
            sport.plugInto(pos);
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.8f, 1.6f);
            say(player, "message.modeminecraft.ev.plugged", Math.round(sport.energy()));
            return InteractionResult.CONSUME;
        }
        if (best == null || Math.abs(best.speed()) > 0.03f) {
            say(player, "message.modeminecraft.ev.no_car");
            return InteractionResult.CONSUME;
        }
        best.plug(pos);
        level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.8f, 1.6f);
        say(player, "message.modeminecraft.ev.plugged", Math.round(best.battery()));
        return InteractionResult.CONSUME;
    }
}
