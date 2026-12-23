package fr.modeminecraft.entity.monorail;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.world.map.MapChunkGenerator;
import fr.modeminecraft.world.map.MapPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Met la rame du monorail sur la poutre de la métropole dès que ses chunks sont actifs (carte « Guerre froide »). */
@EventBusSubscriber(modid = ModeMinecraft.MODID)
public final class MonorailManager {
    private MonorailManager() {}

    private static final MonorailCarEntity[] CARS = new MonorailCarEntity[MonorailCarEntity.CARS];
    /** Hauteur du dessus de la poutre au-dessus du sol de la ville (poutre à y = 13). */
    private static final int BEAM_TOP = 14;

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (server.getTickCount() % 20 != 7) {
            return;
        }
        ServerLevel level = server.overworld();
        if (!(level.getChunkSource().getGenerator() instanceof MapChunkGenerator)) {
            return;
        }
        for (MapPlan.CitySite city : MapPlan.get().cities) {
            if (!city.variant().equals("metropolis")) {
                continue;
            }
            BlockPos origin = new BlockPos(city.center().x * 16 + 8, city.y() + BEAM_TOP, city.center().z * 16 + 8);
            for (int i = 0; i < CARS.length; i++) {
                MonorailCarEntity car = CARS[i];
                if (car != null && !car.isRemoved() && car.level() == level) {
                    if (!level.isPositionEntityTicking(car.blockPosition())) {
                        car.discard();                                  // figée hors des chunks actifs : on la reposera
                    }
                    continue;
                }
                MonorailCarEntity fresh = MonorailCarEntity.create(level, origin, i);
                if (level.isPositionEntityTicking(fresh.blockPosition())) {
                    level.addFreshEntity(fresh);
                    CARS[i] = fresh;
                }
            }
        }
    }
}
