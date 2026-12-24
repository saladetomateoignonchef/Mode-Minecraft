package fr.modeminecraft.supercar;

import fr.modeminecraft.registry.ModItems;
import fr.modeminecraft.registry.ModSounds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.UUID;

/** Clé électronique : appui à distance pour verrouiller ou déverrouiller sa supercar (48 blocs). */
public class KeyfobItem extends Item {
    public KeyfobItem(Properties p) {
        super(p);
    }

    static ItemStack keyFor(SupercarEntity car) {
        ItemStack stack = new ItemStack(ModItems.CAR_KEYFOB.get());
        bind(stack, car);
        return stack;
    }

    private static void bind(ItemStack stack, SupercarEntity car) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Car", car.getUUID());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.CUSTOM_NAME, Component.translatable("item.modeminecraft.supercar_keyfob.bound",
                Component.translatable("item.modeminecraft." + car.model().id)));
    }

    private static UUID car(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.hasUUID("Car") ? tag.getUUID("Car") : null;
    }

    static void bindOrToggle(Player player, ItemStack stack, SupercarEntity car) {
        UUID id = car(stack);
        if (id == null) {
            bind(stack, car);
            player.displayClientMessage(Component.translatable("message.modeminecraft.car.key_bound"), true);
        } else if (id.equals(car.getUUID())) {
            toggle(player, car);
        } else {
            player.displayClientMessage(Component.translatable("message.modeminecraft.car.wrong_key"), true);
        }
    }

    private static void toggle(Player player, SupercarEntity car) {
        boolean lock = !car.flag(SupercarEntity.LOCKED);
        car.setFlag(SupercarEntity.LOCKED, lock);
        if (lock) {
            car.setFlag(SupercarEntity.DOOR_L, false);
            car.setFlag(SupercarEntity.DOOR_R, false);
        }
        car.hazardFlash = 16;
        car.level().broadcastEntityEvent(car, (byte) 60);
        car.level().playSound(null, car.getX(), car.getY(), car.getZ(), ModSounds.CAR_LOCK.get(), SoundSource.NEUTRAL, 1.2f, lock ? 1f : 1.25f);
        player.displayClientMessage(Component.translatable(lock ? "message.modeminecraft.car.lock" : "message.modeminecraft.car.unlock"), true);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            UUID id = car(stack);
            if (id != null && server.getEntity(id) instanceof SupercarEntity car && car.distanceTo(player) < 48) {
                toggle(player, car);
            } else {
                player.displayClientMessage(Component.translatable("message.modeminecraft.car.too_far"), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
