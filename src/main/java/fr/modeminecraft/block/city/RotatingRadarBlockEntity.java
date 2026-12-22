package fr.modeminecraft.block.city;

import fr.modeminecraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Sans données : sert seulement au dessin animé de l'antenne. */
public class RotatingRadarBlockEntity extends BlockEntity {
    public RotatingRadarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ROTATING_RADAR.get(), pos, state);
    }
}
