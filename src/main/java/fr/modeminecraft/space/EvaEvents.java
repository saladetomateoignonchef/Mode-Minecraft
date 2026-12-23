package fr.modeminecraft.space;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.nuclear.RadiationZones;
import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.registry.ModDataComponents;
import fr.modeminecraft.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Survie dans la combinaison EVA (serveur) : étanchéité, oxygène et batterie, lampes du casque, pas lourds, sprint un
 * peu ralenti sur Terre et poussière qui s'accroche aux bottes.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID)
public final class EvaEvents {
    private static final net.minecraft.resources.ResourceLocation SPRINT = ModeMinecraft.id("eva_sprint");

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        boolean sealed = EvaSuitItem.sealed(player);
        heavySprint(player, sealed && !SpaceEnvironment.airless(level) && player.isSprinting());
        if (!EvaSuitItem.partial(player)) {
            return;
        }
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        boolean lamp = helmet.getItem() instanceof EvaSuitItem && helmet.getOrDefault(ModDataComponents.EVA_LAMP.get(), false);
        if (lamp && player.tickCount % 3 == 0 && (!(chest.getItem() instanceof EvaSuitItem) || EvaSuitItem.power(chest) > 0)) {
            lamps(level, player);
        }
        if (sealed) {
            player.setTicksFrozen(0);
            if (player.isEyeInFluid(FluidTags.WATER) && EvaSuitItem.oxygen(chest) > 0) {
                player.setAirSupply(player.getMaxAirSupply());
            }
        }
        if (player.tickCount % 20 == 0 && chest.getItem() instanceof EvaSuitItem && !player.isCreative() && !player.isSpectator()) {
            survival(level, player, chest, sealed, lamp);
        }
        if (player.onGround() && player.getDeltaMovement().horizontalDistanceSqr() > 2.5e-3) {
            walking(level, player);
        }
        if (player.tickCount % 10 == 0 && player.isInWaterOrRain()) {
            clean(player);
        }
    }

    /** Vrai si l'air n'est pas respirable ici : vide, eau, radiations. */
    private static boolean hostile(ServerLevel level, Player player) {
        return SpaceEnvironment.airless(level) || player.isEyeInFluid(FluidTags.WATER)
                || RadiationZones.intensityAt(level, player.getX(), player.getY(), player.getZ()) > 0;
    }

    private static void survival(ServerLevel level, ServerPlayer player, ItemStack chest, boolean sealed, boolean lamp) {
        boolean hostile = hostile(level, player);
        int o2 = EvaSuitItem.oxygen(chest), pwr = EvaSuitItem.power(chest);
        if (sealed && hostile && o2 > 0) {
            EvaSuitItem.setOxygen(chest, o2 - 1);                    // 100 % = environ 16 minutes de sortie
        }
        int drain = (lamp ? 2 : 0) + (sealed && (hostile || SpaceEnvironment.temperature(level, player.blockPosition()) < 0)
                && player.tickCount % 40 == 0 ? 1 : 0);
        if (drain > 0 && pwr > 0) {
            EvaSuitItem.setPower(chest, pwr - drain);
        }
        if (sealed && hostile && EvaSuitItem.oxygen(chest) < 150 && player.tickCount % 40 == 0) {
            player.playNotifySound(ModSounds.EVA_ALARM.get(), SoundSource.PLAYERS, 0.8f, 1.0f);
            player.displayClientMessage(Component.translatable("message.modeminecraft.eva.low_o2", EvaSuitItem.oxygen(chest) / 10)
                    .withStyle(net.minecraft.ChatFormatting.RED), true);
        }
        if (!sealed && SpaceEnvironment.airless(level)) {
            player.playNotifySound(ModSounds.EVA_ALARM.get(), SoundSource.PLAYERS, 1.0f, 1.2f);
            player.displayClientMessage(Component.translatable("message.modeminecraft.eva.depress")
                    .withStyle(net.minecraft.ChatFormatting.RED), true);
        }
    }

    private static void heavySprint(ServerPlayer player, boolean slow) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        boolean has = speed.getModifier(SPRINT) != null;
        if (slow && !has) {
            speed.addTransientModifier(new AttributeModifier(SPRINT, -0.10, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (!slow && has) {
            speed.removeModifier(SPRINT);
        }
    }

    private static void lamps(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1);
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(16)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        double reach = hit.getType() == HitResult.Type.MISS ? 16 : eye.distanceTo(hit.getLocation()) - 0.6;
        var lamp = ModBlocks.EVA_LAMP.get();
        EvaLampBlock.light(level, BlockPos.containing(eye), lamp);
        if (reach > 3) {
            EvaLampBlock.light(level, BlockPos.containing(eye.add(look.scale(Math.min(reach, 7)))), lamp);
        }
        if (reach > 9) {
            EvaLampBlock.light(level, BlockPos.containing(eye.add(look.scale(Math.min(reach, 13)))), lamp);
        }
    }

    private static boolean dusty(BlockState state) {
        return state.is(BlockTags.SAND) || state.is(BlockTags.SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.GRAVEL)
                || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.MUD) || state.is(Blocks.PODZOL) || state.is(Blocks.SNOW)
                || state.getBlock().getDescriptionId().contains("lunar");
    }

    private static void walking(ServerLevel level, ServerPlayer player) {
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        if (!(boots.getItem() instanceof EvaSuitItem)) {
            return;
        }
        if (player.tickCount % 9 == 0 && !SpaceEnvironment.airless(level)) {
            level.playSound(player, player.getX(), player.getY(), player.getZ(), ModSounds.EVA_STEP.get(), SoundSource.PLAYERS,
                    0.35f, 0.9f + player.getRandom().nextFloat() * 0.2f);
        }
        if (player.tickCount % 10 == 0 && (dusty(level.getBlockState(player.blockPosition()))
                || dusty(level.getBlockState(player.blockPosition().below())))) {
            for (EquipmentSlot s : EvaSuitItem.SLOTS) {
                ItemStack piece = player.getItemBySlot(s);
                if (s != EquipmentSlot.HEAD && piece.getItem() instanceof EvaSuitItem) {
                    int dirt = piece.getOrDefault(ModDataComponents.EVA_DIRT.get(), 0);
                    if (dirt < 100) {
                        piece.set(ModDataComponents.EVA_DIRT.get(), Math.min(100, dirt + 4));
                    }
                }
            }
        }
    }

    private static void clean(ServerPlayer player) {
        for (EquipmentSlot s : EvaSuitItem.SLOTS) {
            ItemStack piece = player.getItemBySlot(s);
            if (piece.getItem() instanceof EvaSuitItem && piece.has(ModDataComponents.EVA_DIRT.get())
                    && !player.level().getBiome(player.blockPosition()).value().coldEnoughToSnow(player.blockPosition())) {
                piece.remove(ModDataComponents.EVA_DIRT.get());
            }
        }
    }

    private EvaEvents() {}
}
