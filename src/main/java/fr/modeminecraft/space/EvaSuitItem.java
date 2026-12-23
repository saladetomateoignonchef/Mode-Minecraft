package fr.modeminecraft.space;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Pièce de la combinaison spatiale EVA (US ou URSS). Dessinée en 3D par EvaLayer ; les 4 pièces ensemble rendent le
 * porteur étanche. L'oxygène et la batterie sont stockés dans le torse (sac dorsal PLSS).
 */
public class EvaSuitItem extends Item implements Equipable {
    /** Réserves en dixièmes de pour cent. */
    public static final int MAX = 1000;
    public static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public final EquipmentSlot slot;
    public final boolean soviet;

    public EvaSuitItem(EquipmentSlot slot, boolean soviet, Properties properties) {
        super(properties.stacksTo(1).attributes(attributes(slot)));
        this.slot = slot;
        this.soviet = soviet;
    }

    private static ItemAttributeModifiers attributes(EquipmentSlot slot) {
        double armor = switch (slot) {
            case HEAD -> 3;
            case CHEST -> 6;
            case LEGS -> 4;
            default -> 2;
        };
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(slot);
        return ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(ModeMinecraft.id("eva_armor_" + slot.getName()), armor,
                        AttributeModifier.Operation.ADD_VALUE), group)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(ModeMinecraft.id("eva_tough_" + slot.getName()), 1,
                        AttributeModifier.Operation.ADD_VALUE), group)
                .build();
    }

    public static boolean isEva(LivingEntity e, EquipmentSlot slot) {
        return e.getItemBySlot(slot).getItem() instanceof EvaSuitItem;
    }

    /** Les 4 pièces portées (US et URSS mélangées possibles) : scaphandre étanche. */
    public static boolean sealed(LivingEntity e) {
        for (EquipmentSlot s : SLOTS) {
            if (!isEva(e, s)) {
                return false;
            }
        }
        return true;
    }

    /** Une pièce au moins. */
    public static boolean partial(LivingEntity e) {
        for (EquipmentSlot s : SLOTS) {
            if (isEva(e, s)) {
                return true;
            }
        }
        return false;
    }

    public static int oxygen(ItemStack chest) {
        return chest.getOrDefault(ModDataComponents.EVA_O2.get(), MAX);
    }

    public static int power(ItemStack chest) {
        return chest.getOrDefault(ModDataComponents.EVA_PWR.get(), MAX);
    }

    public static void setOxygen(ItemStack chest, int v) {
        chest.set(ModDataComponents.EVA_O2.get(), Math.max(0, Math.min(MAX, v)));
    }

    public static void setPower(ItemStack chest, int v) {
        chest.set(ModDataComponents.EVA_PWR.get(), Math.max(0, Math.min(MAX, v)));
    }

    /** Étanche, avec de l'oxygène : on peut respirer n'importe où. */
    public static boolean breathing(LivingEntity e) {
        return sealed(e) && oxygen(e.getItemBySlot(EquipmentSlot.CHEST)) > 0;
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return slot;
    }

    @Override
    public Holder<SoundEvent> getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_LEATHER;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.modeminecraft.eva.seal").withStyle(ChatFormatting.GRAY));
        if (slot == EquipmentSlot.CHEST) {
            tooltip.add(Component.translatable("tooltip.modeminecraft.eva.o2", oxygen(stack) / 10, power(stack) / 10)
                    .withStyle(ChatFormatting.AQUA));
        }
        if (slot == EquipmentSlot.HEAD) {
            tooltip.add(Component.translatable("tooltip.modeminecraft.eva.visor", Component.keybind("key.modeminecraft.eva_visor"),
                    Component.keybind("key.modeminecraft.flashlight")).withStyle(ChatFormatting.YELLOW));
        }
    }
}
