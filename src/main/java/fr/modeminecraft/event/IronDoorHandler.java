package fr.modeminecraft.event;

import fr.modeminecraft.ModeMinecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Les portes en fer des bâtiments ont une poignée : un clic droit les ouvre et les ferme (les deux battants d'une porte
 * double). Les accès protégés utilisent d'autres portes (grade, badge, serrure), qui ne sont pas concernées.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID)
public final class IronDoorHandler {
    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.IRON_DOOR) || event.getHand() != InteractionHand.MAIN_HAND || event.getEntity().isSecondaryUseActive()
                || event.getEntity().isSpectator()) {
            return;
        }
        boolean open = !state.getValue(DoorBlock.OPEN);
        if (!level.isClientSide) {
            DoorBlock door = (DoorBlock) Blocks.IRON_DOOR;
            door.setOpen(event.getEntity(), level, state, pos, open);
            for (Direction d : Direction.Plane.HORIZONTAL) {                      // second battant
                BlockState other = level.getBlockState(pos.relative(d));
                if (other.is(Blocks.IRON_DOOR) && other.getValue(DoorBlock.FACING) == state.getValue(DoorBlock.FACING)
                        && other.getValue(DoorBlock.HINGE) != state.getValue(DoorBlock.HINGE) && other.getValue(DoorBlock.HALF) == state.getValue(DoorBlock.HALF)) {
                    door.setOpen(event.getEntity(), level, other, pos.relative(d), open);
                }
            }
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }

    private IronDoorHandler() {}
}
