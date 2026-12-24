package fr.modeminecraft.lab;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

import java.util.List;

/** Seringue de prélèvement, compte rendu d'analyse et morphine. */
public final class LabItems {
    private LabItems() {}

    /** Prélève un échantillon de sang : sur soi (clic droit) ou sur un être vivant. */
    public static class Syringe extends Item {
        public Syringe(Properties p) {
            super(p);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide) {
                player.hurt(level.damageSources().generic(), 1f);
                draw(level, player, stack);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
            if (!player.level().isClientSide) {
                target.hurt(player.level().damageSources().generic(), 1f);
                draw(player.level(), player, player.getItemInHand(hand));
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }

        private static void draw(Level level, Player player, ItemStack syringe) {
            syringe.consume(1, player);
            ItemStack sample = new ItemStack(LabRegistry.BLOOD_SAMPLE.get());
            if (!player.getInventory().add(sample)) {
                player.drop(sample, false);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.7f, 1.6f);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext c, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("tooltip.modeminecraft.sample_syringe").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** Compte rendu imprimé par le microscope : les conclusions sont inscrites dans sa description. */
    public static class Report extends Item {
        public Report(Properties p) {
            super(p);
        }

        public static ItemStack of(Component sample, List<Component> lines) {
            ItemStack s = new ItemStack(LabRegistry.REPORT.get());
            s.set(DataComponents.CUSTOM_NAME, Component.translatable("item.modeminecraft.lab_report.of", sample));
            s.set(DataComponents.LORE, new ItemLore(lines));
            return s;
        }
    }

    /** Antalgique : coupe la douleur (lenteur, fractures) et régénère, au prix d'un léger vertige. */
    public static class Morphine extends Item {
        public Morphine(Properties p) {
            super(p);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide) {
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                player.removeEffect(fr.modeminecraft.registry.ModEffects.FRACTURE);
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 0));
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
                player.getCooldowns().addCooldown(this, 600);
                stack.consume(1, player);
                level.playSound(null, player.blockPosition(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.8f, 1.4f);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext c, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("tooltip.modeminecraft.morphine").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
