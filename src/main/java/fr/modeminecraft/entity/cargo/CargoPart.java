package fr.modeminecraft.entity.cargo;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * Morceau de volume d'un grand engin (conteneur, portique) : clic, coups et collision sont renvoyés au parent.
 * Une largeur nulle désactive le morceau.
 */
public class CargoPart<T extends Entity & CargoPart.Owner> extends PartEntity<T> {
    /** Le parent reçoit les clics faits sur ses morceaux. */
    public interface Owner {
        InteractionResult clickPart(Player player, Vec3 world, InteractionHand hand);
    }

    private EntityDimensions size = EntityDimensions.scalable(0, 0);
    private boolean solid = true;

    public CargoPart(T parent) {
        super(parent);
        refreshDimensions();
    }

    public void shape(float width, float height, boolean collides) {
        if (size.width() != width || size.height() != height) {
            size = EntityDimensions.scalable(width, height);
            refreshDimensions();
        }
        solid = collides;
    }

    public void move(double x, double y, double z) {
        xo = getX();
        yo = getY();
        zo = getZ();
        xOld = xo;
        yOld = yo;
        zOld = zo;
        setPos(x, y, z);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return size;
    }

    @Override
    public boolean isPickable() {
        return !getParent().isRemoved() && size.width() > 0;
    }

    @Override
    public boolean canBeCollidedWith() {
        return solid && size.width() > 0 && !getParent().isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return getParent().hurt(source, amount);
    }

    @Override
    public InteractionResult interactAt(Player player, Vec3 hit, InteractionHand hand) {
        return getParent().clickPart(player, position().add(hit), hand);
    }

    @Override
    public ItemStack getPickResult() {
        return getParent().getPickResult();
    }

    @Override
    public boolean is(Entity entity) {
        return this == entity || getParent() == entity;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {}
}
