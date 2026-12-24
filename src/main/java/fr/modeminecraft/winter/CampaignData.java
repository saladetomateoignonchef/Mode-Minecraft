package fr.modeminecraft.winter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** État global de la campagne : hiver nucléaire, palier de la fusée, quête en cours, pas de tir. */
public class CampaignData extends SavedData {
    public boolean active, soviet, accepted, launched;
    /** Indice de la quête en cours (15 : terminé). */
    public int quest, step;
    public int winterStage, rocketStage;
    /** Compteurs de l'étape en cours, nombre d'éléments obtenus par sorte. */
    public CompoundTag progress = new CompoundTag();
    /** Identifiants des PNJ par poste. */
    public CompoundTag npcs = new CompoundTag();
    public BlockPos start, pad, target;
    public boolean cachesPlaced;
    /** Minuteries (sas, dégivrage) en ticks. */
    public int timer;

    public static CampaignData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                new Factory<>(CampaignData::new, CampaignData::load, null), "modeminecraft_winter");
    }

    public Quest current() {
        return active && quest < Quest.values().length ? Quest.values()[quest] : null;
    }

    public Quest.Step currentStep() {
        Quest q = current();
        return q == null || step >= q.steps.size() ? null : q.steps.get(step);
    }

    private static CampaignData load(CompoundTag t, HolderLookup.Provider registries) {
        CampaignData d = new CampaignData();
        d.active = t.getBoolean("Active");
        d.soviet = t.getBoolean("Soviet");
        d.accepted = t.getBoolean("Accepted");
        d.launched = t.getBoolean("Launched");
        d.quest = t.getInt("Quest");
        d.step = t.getInt("Step");
        d.winterStage = t.getInt("Winter");
        d.rocketStage = t.getInt("Rocket");
        d.progress = t.getCompound("Progress");
        d.npcs = t.getCompound("Npcs");
        d.start = t.contains("Start") ? BlockPos.of(t.getLong("Start")) : null;
        d.pad = t.contains("Pad") ? BlockPos.of(t.getLong("Pad")) : null;
        d.target = t.contains("Target") ? BlockPos.of(t.getLong("Target")) : null;
        d.cachesPlaced = t.getBoolean("Caches");
        d.timer = t.getInt("Timer");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider registries) {
        t.putBoolean("Active", active);
        t.putBoolean("Soviet", soviet);
        t.putBoolean("Accepted", accepted);
        t.putBoolean("Launched", launched);
        t.putInt("Quest", quest);
        t.putInt("Step", step);
        t.putInt("Winter", winterStage);
        t.putInt("Rocket", rocketStage);
        t.put("Progress", progress);
        t.put("Npcs", npcs);
        if (start != null) {
            t.putLong("Start", start.asLong());
        }
        if (pad != null) {
            t.putLong("Pad", pad.asLong());
        }
        if (target != null) {
            t.putLong("Target", target.asLong());
        }
        t.putBoolean("Caches", cachesPlaced);
        t.putInt("Timer", timer);
        return t;
    }
}
