package fr.modeminecraft.lab;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.UUID;

public final class LabBlockEntities {
    private LabBlockEntities() {}

    /** 36 cases : tiroirs (4 × 9), armoire, étagère de réactifs, coffre biométrique. */
    public static class Store extends RandomizableContainerBlockEntity {
        private NonNullList<ItemStack> items = NonNullList.withSize(36, ItemStack.EMPTY);
        /** Coffre biométrique : la première main posée devient la seule autorisée. */
        @Nullable public UUID owner;

        public Store(BlockPos pos, BlockState state) {
            super(LabRegistry.STORE.get(), pos, state);
        }

        @Override
        public int getContainerSize() {
            return 36;
        }

        @Override
        protected NonNullList<ItemStack> getItems() {
            return items;
        }

        @Override
        protected void setItems(NonNullList<ItemStack> list) {
            items = list;
        }

        @Override
        protected Component getDefaultName() {
            return getBlockState().getBlock().getName();
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
            return ChestMenu.threeRows(id, inventory, this);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            items = NonNullList.withSize(36, ItemStack.EMPTY);
            if (!tryLoadLootTable(tag)) {
                ContainerHelper.loadAllItems(tag, items, registries);
            }
            owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            if (!trySaveLootTable(tag)) {
                ContainerHelper.saveAllItems(tag, items, registries);
            }
            if (owner != null) {
                tag.putUUID("Owner", owner);
            }
        }
    }

    /** Tube dans la centrifugeuse. */
    public static class Spinner extends BlockEntity {
        public ItemStack tube = ItemStack.EMPTY;
        public boolean done;

        public Spinner(BlockPos pos, BlockState state) {
            super(LabRegistry.SPINNER.get(), pos, state);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            tube = ItemStack.parseOptional(registries, tag.getCompound("Tube"));
            done = tag.getBoolean("Done");
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            if (!tube.isEmpty()) {
                tag.put("Tube", tube.save(registries));
            }
            tag.putBoolean("Done", done);
        }
    }

    /** Buse de décontamination : brume et chuintement quand quelqu'un passe dessous. */
    public static class Mist extends BlockEntity {
        private int cooldown, spraying;

        public Mist(BlockPos pos, BlockState state) {
            super(LabRegistry.MIST.get(), pos, state);
        }

        public static void tick(Level level, BlockPos pos, BlockState state, Mist be) {
            if (!(level instanceof ServerLevel server)) {
                return;
            }
            if (be.cooldown > 0) {
                be.cooldown--;
            }
            if (be.spraying > 0) {
                be.spraying--;
                server.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 5, 0.25, 0.05, 0.25, 0.01);
                server.sendParticles(ParticleTypes.FALLING_WATER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 4, 0.35, 0.0, 0.35, 0);
            }
            if (be.cooldown == 0 && level.getGameTime() % 4 == 0 && !level.getEntitiesOfClass(Player.class,
                    new AABB(pos.getX(), pos.getY() - 3, pos.getZ(), pos.getX() + 1, pos.getY(), pos.getZ() + 1)).isEmpty()) {
                be.cooldown = 100;
                be.spraying = 40;
                level.playSound(null, pos, fr.modeminecraft.audio.Audio.event("lab.mist"), SoundSource.BLOCKS, 1f, 1f);
            }
        }
    }
}
