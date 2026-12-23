package fr.modeminecraft.fire;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;

/** Tenue de feu (ininflammable tant qu'elle est portée) et appareil respiratoire isolant. */
public class FireGearItem extends ArmorItem {
    public FireGearItem(Type type, int color) {
        super(ArmorMaterials.LEATHER, type, new Properties().durability(type.getDurability(30))
                .component(DataComponents.DYED_COLOR, new DyedItemColor(color, false)).fireResistant());
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || level.getGameTime() % 20 != 0 || !(entity instanceof LivingEntity le)) {
            return;
        }
        boolean suit = getType() == Type.CHESTPLATE;
        if (le.getItemBySlot(suit ? EquipmentSlot.CHEST : EquipmentSlot.HEAD) == stack) {
            le.addEffect(new MobEffectInstance(suit ? MobEffects.FIRE_RESISTANCE : MobEffects.WATER_BREATHING, 60, 0, true, false));
        }
    }
}
