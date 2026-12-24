package fr.modeminecraft.winter;

import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** Ce qu'on trouve sur le terrain ou qu'on installe sur le pas de tir : chaque sorte a son modèle et son objet. */
public enum SalvageKind implements StringRepresentable {
    DEBRIS(null),
    COMPUTER("trajectory_computer"),
    SCHEMATICS("propulsion_schematics"),
    STEEL("steel_beam"),
    JACK("hydraulic_jack"),
    CABLE("steel_cable"),
    TRANSFORMER("power_transformer"),
    GENERATOR("marine_generator"),
    ELEVATOR("elevator_module"),
    PIPE("pressure_pipe"),
    ANTENNA("telemetry_antenna"),
    CONSOLE(null),
    ALLOY("refractory_alloy"),
    PUMP(null),
    FUEL("rp1_drum"),
    COMPRESSOR("cryo_compressor"),
    VALVE(null),
    SEEDS("seed_crate"),
    WATER("clean_water"),
    STATION(null),
    ISOTOPE("rare_isotope"),
    CHIP("hardened_chip"),
    DRILL("he3_drill_part"),
    FROZEN_VALVE(null);

    /** Objet de quête obtenu, ou null si l'élément se manipule sur place. */
    public final String item;

    SalvageKind(String item) {
        this.item = item;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Installation fixe : on agit dessus, elle reste en place (passe à « terminé »). */
    public boolean fixed() {
        return item == null && this != DEBRIS || this == ANTENNA;
    }
}
