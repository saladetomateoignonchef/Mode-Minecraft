package fr.modeminecraft.supercar;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Supercar neuve : posée au sol face au joueur, avec sa clé. */
public class SupercarItem extends Item {
    private final CarModel model;

    public SupercarItem(CarModel model, Properties p) {
        super(p);
        this.model = model;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (context.getClickedFace() != Direction.UP) {
            return InteractionResult.FAIL;
        }
        BlockPos pos = context.getClickedPos().above();
        var player = context.getPlayer();
        float yaw = player == null ? 0 : Math.round(player.getYRot() / 45f) * 45f + 90;
        AABB room = new AABB(pos).inflate(1.6, 0, 1.6);
        if (!level.noBlockCollision(null, room.deflate(0.05))) {
            if (player != null && !level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.modeminecraft.car.no_room"), true);
            }
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            SupercarEntity car = CarRegistry.SUPERCAR.get().create(level);
            if (car == null) {
                return InteractionResult.FAIL;
            }
            car.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            car.setup(model, yaw);
            level.addFreshEntity(car);
            if (player != null) {
                ItemStack key = KeyfobItem.keyFor(car);
                if (!player.getInventory().add(key)) {
                    player.drop(key, false);
                }
                if (!player.getAbilities().instabuild) {
                    context.getItemInHand().shrink(1);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.modeminecraft." + model.id + ".desc").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
