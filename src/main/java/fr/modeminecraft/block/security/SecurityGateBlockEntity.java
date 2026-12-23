package fr.modeminecraft.block.security;

import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.entity.bot.HumanBotEntity;
import fr.modeminecraft.entity.military.MilVehicleEntity;
import fr.modeminecraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Détection d'approche : seul le pan maître du portail travaille, deux fois par seconde. */
public class SecurityGateBlockEntity extends BlockEntity {
    private long holdUntil;
    private boolean automatic;
    private Boolean isMaster;
    private AABB area;

    public SecurityGateBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SECURITY_GATE.get(), pos, state);
    }

    /** Ouvert ou fermé à la main : la détection attend avant de reprendre la main. */
    public void manual(long now) {
        holdUntil = now + 200;
        automatic = false;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, SecurityGateBlockEntity be) {
        long now = level.getGameTime();
        if ((now + pos.asLong()) % 10 != 0 || !(level instanceof ServerLevel sl)) {
            return;
        }
        if (be.isMaster == null || now % 200 == 0) {
            List<BlockPos> gate = SecurityGateBlock.group(sl, pos);
            be.isMaster = SecurityGateBlock.master(sl, pos).equals(pos);
            AABB box = new AABB(pos);
            for (BlockPos p : gate) {
                box = box.minmax(new AABB(p));
            }
            be.area = box.inflate(5, 1, 5);
        }
        if (!be.isMaster || now < be.holdUntil) {
            return;
        }
        boolean someone = !sl.getEntitiesOfClass(MilVehicleEntity.class, be.area, v -> !v.getPassengers().isEmpty()).isEmpty()
                || !sl.getEntitiesOfClass(VehicleEntity.class, be.area, v -> !v.getPassengers().isEmpty()).isEmpty()
                || !sl.getEntitiesOfClass(HumanBotEntity.class, be.area.deflate(2.5, 0, 2.5), b -> !b.getNavigation().isDone()).isEmpty();
        boolean open = state.getValue(SecurityGateBlock.OPEN);
        if (someone && !open) {
            SecurityGateBlock.set(sl, pos, true);
            be.automatic = true;
        } else if (!someone && open && be.automatic) {
            SecurityGateBlock.set(sl, pos, false);
            be.automatic = false;
        }
    }
}
