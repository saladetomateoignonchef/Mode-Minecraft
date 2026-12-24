package fr.modeminecraft.winter;

import java.util.List;
import java.util.Map;

import static fr.modeminecraft.winter.SalvageKind.*;

/** Les quinze quêtes de la préparation sur Terre, dans l'ordre. */
public enum Quest {
    REQUISITION(Role.OFFICER, 1, Step.beacon(), Step.clear(6)),
    RECONVERSION(Role.DIRECTOR, 1, Step.salvage(Site.SILO, Map.of(COMPUTER, 3, SCHEMATICS, 1))),
    STEEL(Role.DIRECTOR, 1, Step.salvage(Site.FACTORY, Map.of(SalvageKind.STEEL, 3, JACK, 2, CABLE, 2))),
    POWER(Role.OFFICER, 2, Step.salvage(Site.NAVAL, Map.of(TRANSFORMER, 2, GENERATOR, 2))),
    TOWER(Role.DIRECTOR, 2, Step.salvage(Site.DEPOT, Map.of(ELEVATOR, 2, PIPE, 3))),
    RADARS(Role.DIRECTOR, 2, Step.install(ANTENNA, 3), Step.install(CONSOLE, 1)),
    ALLOYS(Role.ENGINEER, 3, Step.salvage(Site.MOUNTAIN, Map.of(ALLOY, 4))),
    OFFSHORE(Role.ENGINEER, 3, Step.salvage(Site.OFFSHORE, Map.of(PUMP, 2, FUEL, 3))),
    CRYOGENICS(Role.ENGINEER, 3, Step.salvage(Site.LAB, Map.of(COMPRESSOR, 2)), Step.install(VALVE, 3)),
    ARK(Role.BIOLOGIST, 4, Step.salvage(Site.FARM, Map.of(SEEDS, 3, WATER, 2))),
    WEATHER(Role.BIOLOGIST, 4, Step.stations(3)),
    ZONE_ZERO(Role.PHYSICIST, 4, Step.salvage(Site.RUINS, Map.of(ISOTOPE, 3, CHIP, 2, DRILL, 3))),
    AIRLOCK(Role.PHYSICIST, 5, Step.suitTest()),
    DEICE(Role.ENGINEER, 5, Step.deice()),
    LAUNCH(Role.DIRECTOR, 5, Step.launch());

    /** Genre de lieu où chercher. */
    public enum Site { SILO, FACTORY, NAVAL, DEPOT, MOUNTAIN, OFFSHORE, LAB, FARM, RUINS }

    public enum Type { BEACON, CLEAR, SALVAGE, INSTALL, STATIONS, SUIT_TEST, DEICE, LAUNCH }

    public record Step(Type type, Site site, Map<SalvageKind, Integer> needs) {
        static Step beacon() {
            return new Step(Type.BEACON, null, Map.of());
        }

        static Step clear(int n) {
            return new Step(Type.CLEAR, null, Map.of(DEBRIS, n));
        }

        static Step salvage(Site site, Map<SalvageKind, Integer> needs) {
            return new Step(Type.SALVAGE, site, needs);
        }

        static Step install(SalvageKind kind, int n) {
            return new Step(Type.INSTALL, null, Map.of(kind, n));
        }

        static Step stations(int n) {
            return new Step(Type.STATIONS, null, Map.of(STATION, n));
        }

        static Step suitTest() {
            return new Step(Type.SUIT_TEST, null, Map.of());
        }

        static Step deice() {
            return new Step(Type.DEICE, null, Map.of(FROZEN_VALVE, 1));
        }

        static Step launch() {
            return new Step(Type.LAUNCH, null, Map.of());
        }
    }

    public final Role giver;
    /** Phase narrative (1 à 5) : c'est aussi l'intensité de l'hiver nucléaire. */
    public final int phase;
    public final List<Step> steps;

    Quest(Role giver, int phase, Step... steps) {
        this.giver = giver;
        this.phase = phase;
        this.steps = List.of(steps);
    }

    public int number() {
        return ordinal() + 1;
    }

    public String key() {
        return "quest.modeminecraft.winter.q" + number();
    }
}
