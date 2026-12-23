package fr.modeminecraft.entity.animal;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.level.Level;

/** Zèbre du domaine du baron : un cheval rayé (le jeu de base n'en a pas). */
public class ZebraEntity extends Horse {
    public ZebraEntity(EntityType<? extends Horse> type, Level level) {
        super(type, level);
    }
}
