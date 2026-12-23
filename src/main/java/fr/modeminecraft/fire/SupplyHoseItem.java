package fr.modeminecraft.fire;

import fr.modeminecraft.entity.FireVehicleEntity;
import fr.modeminecraft.entity.VehicleEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

/** Tuyau d'alimentation : clic sur le camion (orifice), puis sur un poteau d'incendie, un plan d'eau ou un second camion. */
public class SupplyHoseItem extends Item {
    public SupplyHoseItem(Properties p) {
        super(p);
    }

    private static int stored(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt("truck");
    }

    private static void store(ItemStack stack, int id) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.putInt("truck", id));
    }

    private static void say(Player p, String key) {
        p.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.AQUA), true);
    }

    public static void clickTruck(Player player, ItemStack stack, FireVehicleEntity truck) {
        int id = stored(stack);
        if (id != 0 && id != truck.getId() && player.level().getEntity(id) instanceof FireVehicleEntity first && first.isAlive()) {
            // le FPT ravitaille l'échelle (ou un autre fourgon)
            FireVehicleEntity source = truck.type() == VehicleEntity.Type.FPT ? truck : first;
            FireVehicleEntity target = source == truck ? first : truck;
            if (source.distanceTo(target) > FireVehicleEntity.SUPPLY_RANGE) {
                say(player, "message.modeminecraft.fire.too_far");
                return;
            }
            target.connect(source);
            store(stack, 0);
            say(player, "message.modeminecraft.fire.linked");
        } else {
            store(stack, truck.getId());
            say(player, "message.modeminecraft.fire.inlet");
        }
        player.level().playSound(null, truck.getX(), truck.getY(), truck.getZ(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.PLAYERS, 1f, 0.8f);
    }

    private static boolean plug(Level level, Player player, ItemStack stack, BlockPos pos) {
        if (!FireVehicleEntity.waterSource(level, pos)) {
            return false;
        }
        if (!(level.getEntity(stored(stack)) instanceof FireVehicleEntity truck)) {
            say(player, "message.modeminecraft.fire.truck_first");
            return true;
        }
        if (pos.getCenter().distanceTo(truck.position()) > FireVehicleEntity.SUPPLY_RANGE) {
            say(player, "message.modeminecraft.fire.too_far");
            return true;
        }
        truck.connect(pos);
        store(stack, 0);
        say(player, "message.modeminecraft.fire.plugged");
        level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1f, 0.8f);
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null || !FireVehicleEntity.waterSource(ctx.getLevel(), ctx.getClickedPos())) {
            return InteractionResult.PASS;
        }
        if (!ctx.getLevel().isClientSide) {
            plug(ctx.getLevel(), player, ctx.getItemInHand(), ctx.getClickedPos());
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }

    /** Plan d'eau : le clic traverse les blocs liquides. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() == HitResult.Type.BLOCK && FireVehicleEntity.waterSource(level, hit.getBlockPos())) {
            if (!level.isClientSide) {
                plug(level, player, stack, hit.getBlockPos());
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext c, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.modeminecraft.supply_hose").withStyle(ChatFormatting.GRAY));
    }
}
