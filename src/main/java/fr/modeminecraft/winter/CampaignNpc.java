package fr.modeminecraft.winter;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Officier ou scientifique du programme : reste à son poste, ne craint rien, se parle au clic droit. */
public class CampaignNpc extends PathfinderMob {
    private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(CampaignNpc.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SOVIET = SynchedEntityData.defineId(CampaignNpc.class, EntityDataSerializers.BOOLEAN);

    /** Poste occupé (« director », « technician1 »…). */
    private String slot = "";

    public CampaignNpc(EntityType<? extends CampaignNpc> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    public Role role() {
        return Role.of(entityData.get(ROLE));
    }

    public boolean soviet() {
        return entityData.get(SOVIET);
    }

    public void setup(Role role, boolean soviet, String slot) {
        entityData.set(ROLE, role.ordinal());
        entityData.set(SOVIET, soviet);
        this.slot = slot;
        setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(ROLE, 0).define(SOVIET, false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Role", entityData.get(ROLE));
        tag.putBoolean("Soviet", soviet());
        tag.putString("Slot", slot);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(ROLE, tag.getInt("Role"));
        entityData.set(SOVIET, tag.getBoolean("Soviet"));
        slot = tag.getString("Slot");
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        // un ancien exemplaire resté dans un coin du monde s'efface quand son poste a été repourvu
        if (!level().isClientSide && tickCount % 40 == 5 && level() instanceof ServerLevel server) {
            CampaignData data = CampaignData.get(server);
            if (!data.active || !data.npcs.hasUUID(slot) || !data.npcs.getUUID(slot).equals(getUUID())) {
                discard();
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer p) {
            getLookControl().setLookAt(p);
            Campaign.talk(p, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return !source.is(DamageTypes.GENERIC_KILL) && !source.is(DamageTypes.FELL_OUT_OF_WORLD);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
