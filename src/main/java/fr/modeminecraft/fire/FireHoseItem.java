package fr.modeminecraft.fire;

import fr.modeminecraft.entity.FireVehicleEntity;
import fr.modeminecraft.entity.VehicleEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Lance à débit variable, reliée par un tuyau souple au FPT le plus proche (25 blocs). Maintenir le clic droit ; V change le jet. */
public class FireHoseItem extends Item {
    public static final double HOSE = 25;

    public FireHoseItem(Properties p) {
        super(p);
    }

    public static FireSpray.Mode mode(ItemStack stack) {
        int m = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt("jet");
        return m == 1 ? FireSpray.Mode.FOG : m == 2 ? FireSpray.Mode.FOAM : FireSpray.Mode.JET;
    }

    public static void cycle(Player player, ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.putInt("jet", (t.getInt("jet") + 1) % 3));
        player.displayClientMessage(Component.translatable("message.modeminecraft.fire.jet." + mode(stack).name().toLowerCase(java.util.Locale.ROOT))
                .withStyle(ChatFormatting.AQUA), true);
    }

    /** Le FPT qui alimente la lance de ce joueur, ou null. */
    public static FireVehicleEntity truck(Level level, Player player) {
        FireVehicleEntity best = null;
        for (FireVehicleEntity f : level.getEntitiesOfClass(FireVehicleEntity.class, player.getBoundingBox().inflate(HOSE),
                f -> f.type() == VehicleEntity.Type.FPT && f.distanceTo(player) <= HOSE)) {
            if (best == null || f.distanceToSqr(player) < best.distanceToSqr(player)) {
                best = f;
            }
        }
        return best;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (level.isClientSide || !(user instanceof Player player)) {
            return;
        }
        FireVehicleEntity truck = truck(level, player);
        FireSpray.Mode mode = mode(stack);
        int cost = mode == FireSpray.Mode.FOG ? 4 : mode == FireSpray.Mode.FOAM ? 1 : 3;
        if (truck == null || !truck.draw(cost, mode == FireSpray.Mode.FOAM)) {
            player.displayClientMessage(Component.translatable(truck == null ? "message.modeminecraft.fire.no_truck" : "message.modeminecraft.fire.dry")
                    .withStyle(ChatFormatting.RED), true);
            player.stopUsingItem();
            return;
        }
        Vec3 look = player.getLookAngle();
        Vec3 nozzle = player.getEyePosition().add(look.scale(0.8)).add(0, -0.35, 0);
        FireSpray.spray((ServerLevel) level, nozzle, look, mode.range, mode, player);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext c, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.modeminecraft.fire_hose").withStyle(ChatFormatting.GRAY));
    }
}
