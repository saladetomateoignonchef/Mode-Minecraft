package fr.modeminecraft.block.city;

import fr.modeminecraft.block.police.FacingDecoBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Set;

/** Lampe, lustre, projecteur ou brasero : s'allume et s'éteint d'un clic. */
public class LampDecoBlock extends FacingDecoBlock {
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    public static final Set<String> IDS = Set.of("standing_lamp", "bedside_lamp", "arc_floor_lamp", "surgical_light", "tunnel_light",
            "floodlight", "base_floodlight", "jungle_floodlight", "desert_floodlight", "chandelier", "ornate_chandelier",
            "crystal_chandelier_big", "throne_chandelier", "moroccan_lantern", "hanging_oil_lamp", "string_lights",
            "festival_lantern_string", "caged_bunker_lamp", "uv_lamp", "brazier", "tall_candle_stand", "runway_light", "airstrip_beacon",
            "roof_beacon", "alarm_beacon", "alarm_light_us", "miner_lantern_hook", "guard_tower_light", "aa_searchlight",
            "burning_barrel", "jack_o_lantern", "christmas_tree", "vanity_led_mirror", "disco_ball", "lighthouse_lamp");

    public LampDecoBlock(Properties props, VoxelShape shape) {
        super(props, shape);
        registerDefaultState(defaultBlockState().setValue(LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(LIT);
    }

    @Override
    public net.minecraft.world.level.block.state.BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        return super.getStateForPlacement(ctx).setValue(LIT, true);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            level.setBlock(pos, state.cycle(LIT), 3);
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5f, state.getValue(LIT) ? 1.4f : 1.8f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
