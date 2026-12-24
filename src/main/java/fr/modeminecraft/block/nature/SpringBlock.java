package fr.modeminecraft.block.nature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Source d'eau potable : s'y désaltérer (clic droit) rend des forces et coupe la faim et le poison, une fois par minute. */
public class SpringBlock extends Block {
    public SpringBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            long last = player.getPersistentData().getLong("modeminecraft:drink");
            if (last != 0 && level.getGameTime() - last < 1200) {
                player.displayClientMessage(Component.translatable("message.modeminecraft.spring_wait"), true);
            } else {
                player.getPersistentData().putLong("modeminecraft:drink", level.getGameTime());
                player.heal(4);
                player.getFoodData().eat(1, 0.4f);
                player.removeEffect(MobEffects.HUNGER);
                player.removeEffect(MobEffects.POISON);
                level.playSound(null, pos, SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1f, 1f);
                player.displayClientMessage(Component.translatable("message.modeminecraft.spring_drink"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        level.addParticle(ParticleTypes.SPLASH, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 1.02,
                pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.1, 0);
    }
}
