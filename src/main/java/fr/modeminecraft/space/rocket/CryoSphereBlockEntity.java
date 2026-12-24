package fr.modeminecraft.space.rocket;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Cœur d'une cuve sphérique : la sphère et ses pieds sont dessinés autour de ce bloc. */
public class CryoSphereBlockEntity extends BlockEntity {
    public CryoSphereBlockEntity(BlockPos pos, BlockState state) {
        super(RocketRegistry.CRYO_SPHERE.get(), pos, state);
    }
}
