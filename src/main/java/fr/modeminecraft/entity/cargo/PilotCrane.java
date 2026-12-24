package fr.modeminecraft.entity.cargo;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Commandes communes des engins de levage : molette (haut / bas), Q / D (latéral), Z / S (avant / arrière),
 * Espace (accrocher / décrocher), et calcul du marqueur projeté au sol sous le crochet.
 */
public interface PilotCrane {
    /** Entrées du pilote : x -1 gauche / +1 droite, z +1 avant / -1 arrière, y +1 monter / -1 descendre. */
    void input(int x, int z, int y, boolean grab);

    Player operator();

    /** Bas du crochet, du palonnier ou de la charge tenue. */
    Vec3 loadBottom(float partial);

    /** Volume de la charge (ou du crochet) si son bas était en `at`. */
    AABB loadBox(Vec3 at);

    Entity heldLoad();

    default Entity self() {
        return (Entity) this;
    }

    /** Un conteneur ou une palette posé occupe-t-il déjà ce volume ? (le crochet s'y pose au lieu de le traverser) */
    static boolean hitsCargo(PilotCrane crane, AABB box) {
        Entity held = crane.heldLoad();
        return !crane.self().level().getEntitiesOfClass(CargoEntity.class, box.inflate(8), e -> e != held && !e.isPassenger()
                && e.footprint(e.getX(), e.getY(), e.getZ(), e.getYRot()).deflate(0.1, 0.06, 0.1).intersects(box)).isEmpty();
    }

    /** Point d'atterrissage à la verticale et validité de la pose. */
    record Landing(Vec3 point, AABB box, boolean clear) {}

    /** Rayon vertical vers le bas (80 blocs au plus) : premier sol, conteneur ou plateforme sous la charge. */
    static Landing landing(PilotCrane crane, float partial) {
        Level level = crane.self().level();
        Vec3 from = crane.loadBottom(partial);
        double top = from.y, ground = from.y - 80;
        AABB probe = crane.loadBox(from);
        // surface la plus haute sous toute l'emprise, et la plus basse (pour repérer un terrain irrégulier)
        double lowest = Double.MAX_VALUE, highest = -Double.MAX_VALUE;
        int x0 = (int) Math.floor(probe.minX + 0.05), x1 = (int) Math.floor(probe.maxX - 0.05);
        int z0 = (int) Math.floor(probe.minZ + 0.05), z1 = (int) Math.floor(probe.maxZ - 0.05);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                double h = surface(level, x, z, top + 0.3, ground);
                lowest = Math.min(lowest, h);
                highest = Math.max(highest, h);
            }
        }
        Entity held = crane.heldLoad();
        AABB column = new AABB(probe.minX, ground, probe.minZ, probe.maxX, top + 0.3, probe.maxZ);
        for (Entity e : level.getEntitiesOfClass(CargoEntity.class, column.inflate(8, 0, 8), c -> c != held && !c.isPassenger())) {
            AABB b = ((CargoEntity) e).footprint(e.getX(), e.getY(), e.getZ(), e.getYRot());
            if (b.intersects(column) && b.maxY <= top + 0.3) {
                highest = Math.max(highest, b.maxY);
                if (b.minX <= probe.getCenter().x && b.maxX >= probe.getCenter().x && b.minZ <= probe.getCenter().z && b.maxZ >= probe.getCenter().z) {
                    lowest = Math.max(lowest, b.maxY);
                }
            }
        }
        Vec3 point = new Vec3(from.x, highest, from.z);
        AABB box = crane.loadBox(point);
        boolean clear = highest > ground + 0.01 && highest - lowest < 0.6
                && level.noBlockCollision(crane.self(), box.deflate(0.08, 0.08, 0.08))
                && level.getFluidState(BlockPos.containing(point.x, point.y - 0.2, point.z)).isEmpty();
        return new Landing(point, box, clear);
    }

    /** Hauteur de la première surface solide (ou liquide) de la colonne, sous `from`. */
    static double surface(Level level, int x, int z, double from, double min) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = (int) Math.floor(from); y >= Math.max(level.getMinBuildHeight(), (int) min); y--) {
            p.set(x, y, z);
            var state = level.getBlockState(p);
            if (!state.getFluidState().isEmpty()) {
                return y + 1;
            }
            VoxelShape shape = state.getCollisionShape(level, p);
            if (!shape.isEmpty()) {
                double h = y + shape.max(net.minecraft.core.Direction.Axis.Y);
                if (h <= from + 0.01) {
                    return h;
                }
            }
        }
        return min;
    }
}
