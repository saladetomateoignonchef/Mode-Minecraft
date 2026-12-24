"""Textes FR / EN de l'Acte II (hiver nucléaire). Utilisé par generate_winter.py."""

M = "modeminecraft"
TEXTS = {}


def t(key, fr, en):
    TEXTS[key] = (fr, en)


# ------------------------------------------------------------------ noms
for key, fr, en in (
        ("officer", "Officier de commandement", "Command Officer"), ("director", "Directeur scientifique", "Science Director"),
        ("engineer", "Ingénieur propulsion", "Propulsion Engineer"), ("chemist", "Chimiste cryogénie", "Cryogenics Chemist"),
        ("biologist", "Biologiste climatologue", "Biologist-Climatologist"), ("physicist", "Physicien nucléaire", "Nuclear Physicist"),
        ("technician", "Technicien", "Technician"), ("operator", "Opérateur", "Operator")):
    t(f"entity.{M}.campaign.{key}", fr, en)
t(f"entity.{M}.campaign_npc", "Membre du programme spatial", "Space programme member")
t(f"block.{M}.salvage_cache", "Matériel du programme", "Programme equipment")
t(f"item.{M}.survey_beacon", "Balise topographique 3D", "3D survey beacon")
t(f"item.{M}.weather_balloon", "Ballon-sonde météo", "Weather balloon")

for kind, item, fr, en in (
        ("debris", None, "Débris déblayés", "Debris cleared"),
        ("computer", "trajectory_computer", "Calculateurs de trajectoire", "Trajectory computers"),
        ("schematics", "propulsion_schematics", "Schémas de propulsion", "Propulsion schematics"),
        ("steel", "steel_beam", "Poutres d'acier lourd", "Heavy steel beams"),
        ("jack", "hydraulic_jack", "Vérins hydrauliques", "Hydraulic jacks"),
        ("cable", "steel_cable", "Câbles haute résistance", "High-strength cables"),
        ("transformer", "power_transformer", "Transformateurs", "Transformers"),
        ("generator", "marine_generator", "Générateurs marins", "Marine generators"),
        ("elevator", "elevator_module", "Modules d'ascenseur", "Elevator modules"),
        ("pipe", "pressure_pipe", "Tuyaux haute pression", "High-pressure pipes"),
        ("antenna", "telemetry_antenna", "Antennes de télémétrie", "Telemetry antennas"),
        ("console", None, "Console maîtresse activée", "Master console"),
        ("alloy", "refractory_alloy", "Alliages réfractaires", "Refractory alloys"),
        ("pump", None, "Pompes dégivrées", "Pumps de-iced"),
        ("fuel", "rp1_drum", "Fûts de RP-1 raffiné", "Refined RP-1 drums"),
        ("compressor", "cryo_compressor", "Compresseurs cryogéniques", "Cryogenic compressors"),
        ("valve", None, "Vannes raccordées aux bras", "Valves connected to the arms"),
        ("seeds", "seed_crate", "Semences et boutures", "Seeds and cuttings"),
        ("water", "clean_water", "Eau potable", "Clean water"),
        ("station", None, "Stations météo déployées", "Weather stations deployed"),
        ("isotope", "rare_isotope", "Isotopes rares", "Rare isotopes"),
        ("chip", "hardened_chip", "Microprocesseurs durcis", "Hardened microprocessors"),
        ("drill", "he3_drill_part", "Pièces de foreuse He-3", "He-3 drill parts"),
        ("frozen_valve", None, "Vanne supérieure dégivrée", "Upper valve de-iced")):
    t(f"salvage.{M}.{kind}", fr, en)
    if item:
        t(f"item.{M}.{item}", fr, en)

# ------------------------------------------------------------------ généralités
C = f"campaign.{M}"
t(f"{C}.title", "L'HIVER NUCLÉAIRE", "NUCLEAR WINTER")
t(f"{C}.subtitle.us", "Projet Hélios : l'Arche", "Project Helios: the Ark")
t(f"{C}.subtitle.urss", "Programme Selen : le Kovcheg", "Selen Programme: the Kovcheg")
t(f"{C}.intro.us", "La frappe a tout emporté, l'ennemi n'existe plus. Il ne reste que le froid. Le projet Hélios est ouvert : venez me voir au camp, soldat.",
  "The strike took everything, the enemy is gone. Only the cold is left. Project Helios is open: come and see me, soldier.")
t(f"{C}.intro.urss", "La frappe a tout emporté, l'ennemi n'existe plus. Il ne reste que le froid. Le programme Selen est ouvert : venez me voir au camp, camarade.",
  "The strike took everything, the enemy is gone. Only the cold is left. The Selen programme is open: come and see me, comrade.")
t(f"{C}.quest", "Quête %s / 15 — %s", "Quest %s / 15 — %s")
t(f"{C}.report", "Tout est réuni. Revenez au rapport.", "Everything is in. Report back.")
t(f"{C}.see", "Allez plutôt voir : %s", "Go and see: %s")
t(f"{C}.progress", "%s : %s / %s", "%s: %s / %s")
t(f"{C}.not_needed", "Rien à faire avec cela pour le moment.", "Nothing to do with this right now.")
t(f"{C}.beacon", "Balise reçue : terrain réquisitionné. Dégagez les débris autour d'elle.", "Beacon received: site requisitioned. Clear the debris around it.")
t(f"{C}.refuse.city", "Trop près d'une ville : il faut un terrain à l'écart (120 blocs au moins).", "Too close to a town: find an isolated site (at least 120 blocks).")
t(f"{C}.refuse.water", "Terrain noyé : le pas de tir veut un sol ferme.", "Flooded ground: the pad needs solid soil.")
t(f"{C}.refuse.slope", "Terrain trop accidenté : cherchez une zone plate et dégagée.", "Ground too rough: find a flat, open area.")
t(f"{C}.refuse.earth", "Le pas de tir se construit sur Terre.", "The launch pad is built on Earth.")
t(f"{C}.need_nbc", "Radiations : il faut la tenue NBC complète.", "Radiation: wear the full NBC suit.")
t(f"{C}.antennas_first", "Installez d'abord les antennes.", "Install the antennas first.")
t(f"{C}.station_far", "Trop près : les stations doivent être à 200 blocs l'une de l'autre et du pas de tir.", "Too close: stations must be 200 blocks apart and away from the pad.")
t(f"{C}.airlock_suit", "Sas : revêtez la combinaison EVA complète et étanche.", "Airlock: wear the complete sealed EVA suit.")
t(f"{C}.airlock_test", "Test d'étanchéité, O₂, chauffage, radio : %s %%", "Seal, O₂, heating, radio test: %s%%")
t(f"{C}.deice_start", "La vanne supérieure est prise dans la glace ! Montez la dégivrer : %s secondes avant l'annulation automatique.",
  "The upper valve is frozen! Get up there and purge it: %s seconds before auto-abort.")
t(f"{C}.deice_timer", "Annulation automatique dans %s s", "Auto-abort in %s s")
t(f"{C}.deice_abort", "Séquence annulée. Redescendez au pied de la tour, puis remontez.", "Sequence aborted. Go back down to the foot of the tower, then climb again.")
t(f"{C}.deice_aborted", "Tir suspendu : redescendez au pied de la tour et recommencez.", "Launch on hold: go back to the foot of the tower and try again.")
t(f"{C}.go.engineer", "Propulsion : GO.", "Propulsion: GO.")
t(f"{C}.go.chemist", "Cryogénie : GO.", "Cryogenics: GO.")
t(f"{C}.go.biologist", "Arche et météo : GO.", "Ark and weather: GO.")
t(f"{C}.go.physicist", "Module hélium-3 : GO.", "Helium-3 module: GO.")
t(f"{C}.go.director", "Directeur de tir : GO pour le lancement.", "Flight director: GO for launch.")
t(f"{C}.go.officer", "Commandement : GO. Bonne chance là-haut.", "Command: GO. Good luck up there.")
t(f"{C}.liftoff", "Décollage ! L'Arche traverse la tempête. La Lune vous attend.", "Liftoff! The Ark is through the storm. The Moon is waiting.")
t(f"{C}.after_launch", "L'Arche est partie. Grâce à vous, l'humanité a une seconde chance.", "The Ark is gone. Thanks to you, humanity has a second chance.")
for role, fr, en in (
        ("officer", "Chaque litre de carburant compte. Le froid est notre dernier ennemi.", "Every litre of fuel counts. Cold is our last enemy."),
        ("director", "La trajectoire ne pardonne rien. Nous recalculons sans cesse.", "The trajectory forgives nothing. We keep recalculating."),
        ("engineer", "Une tuyère mal soudée et tout part en fumée.", "One bad weld on a nozzle and it all goes up in smoke."),
        ("chemist", "L'oxygène liquide à -183 °C... dehors, il ne fait guère mieux.", "Liquid oxygen at -183 °C... it's hardly warmer outside."),
        ("biologist", "Sans soleil, les sols meurent. L'Arche emporte ce qu'il reste.", "Without sunlight the soil dies. The Ark carries what is left."),
        ("physicist", "Gardez un œil sur votre dosimètre.", "Keep an eye on your dosimeter."),
        ("technician", "On serre les boulons avec des moufles, imaginez !", "Tightening bolts with mittens on, imagine that!"),
        ("operator", "Télémétrie nominale. Enfin, presque.", "Telemetry nominal. Well, nearly.")):
    t(f"{C}.flavor.{role}", fr, en)

# ------------------------------------------------------------------ panneau d'objectif
t(f"{C}.hud.title", "%s/15 · %s", "%s/15 · %s")
t(f"{C}.hud.talk", "Parler à : %s", "Talk to: %s")
t(f"{C}.hud.report", "Rapport à : %s", "Report to: %s")
t(f"{C}.hud.count", "%s : %s / %s", "%s: %s / %s")
t(f"{C}.hud.beacon", "Planter la balise sur un terrain plat, loin des villes", "Plant the beacon on flat ground, far from towns")
t(f"{C}.hud.suit_test", "Tenir 10 s dans le sas du bunker, combinaison fermée", "Stay 10 s in the bunker airlock, suit sealed")
t(f"{C}.hud.launch", "Monter à bord par le bras supérieur et lancer l'allumage", "Board through the upper arm and start ignition")

# ------------------------------------------------------------------ quinze quêtes : titre, ordre, rappel, réussite, suite
Q = [
    (("Réquisition du pas de tir", "Requisitioning the launch site"),
     ("Il nous faut un terrain dégagé, loin des villes. Plantez la balise topographique, puis déblayez la zone.",
      "We need open ground, far from the towns. Plant the survey beacon, then clear the area."),
     ("La balise, soldat : terrain plat, à l'écart, et pas un débris autour.", "The beacon, soldier: flat ground, isolated, and not a piece of debris around."),
     ("Parfait. Le génie monte la clôture et les préfabriqués chauffés. Le directeur du programme arrive à la table à plans.",
      "Perfect. The engineers are raising the fence and heated cabins. The programme director is on the way to the plan table."),
     ("Balise en place. Maintenant, dégagez les débris autour.", "Beacon in place. Now clear the debris around it.")),
    (("Reconversion balistique", "Ballistic conversion"),
     ("Nos missiles savaient viser. Démontez trois calculateurs de trajectoire dans un silo et rapportez les schémas de propulsion de la salle de tir souterraine.",
      "Our missiles knew how to aim. Dismantle three trajectory computers in a silo and bring back the propulsion schematics from the underground firing room."),
     ("Trois calculateurs et les schémas. Le silo est marqué sur votre panneau.", "Three computers and the schematics. The silo is shown on your panel."),
     ("Un missile devient une fusée. On creuse le carneau, les grues arrivent.", "A missile becomes a rocket. We dig the flame trench, the cranes are coming."),
     ("", "")),
    (("Acier de structure", "Structural steel"),
     ("La table de lancement doit encaisser des milliers de tonnes. Fouillez la friche industrielle : poutres, vérins et câbles.",
      "The launch table must take thousands of tonnes. Search the derelict factory: beams, jacks and cables."),
     ("Poutres lourdes, vérins hydrauliques, câbles : la friche en regorge.", "Heavy beams, hydraulic jacks, cables: the old factory is full of them."),
     ("La dalle est coulée et la base de la table monte.", "The slab is poured and the table base is rising."),
     ("", "")),
    (("Énergie haute tension", "High voltage"),
     ("Sans courant, pas de chantier sous la neige. La base navale a des transformateurs et des générateurs marins.",
      "No power, no site work under snow. The naval base has transformers and marine generators."),
     ("Deux transformateurs et deux générateurs à la base navale.", "Two transformers and two generators from the naval base."),
     ("Les projecteurs s'allument. Le bunker de contrôle sort de terre.", "The floodlights are on. The control bunker is coming up."),
     ("", "")),
    (("Le squelette de la tour", "The tower skeleton"),
     ("La tour ombilicale a besoin de modules d'ascenseur industriel et de tuyaux haute pression. Allez au dépôt ferroviaire.",
      "The umbilical tower needs industrial elevator modules and high-pressure pipes. Go to the rail depot."),
     ("Deux modules d'ascenseur, trois tuyaux haute pression.", "Two elevator modules, three high-pressure pipes."),
     ("La tour est debout, bras et ascenseur compris. L'ingénieur propulsion et les opérateurs nous rejoignent.",
      "The tower stands, arms and lift included. The propulsion engineer and the operators are joining us."),
     ("", "")),
    (("Calibrage des radars", "Radar calibration"),
     ("Installez les trois antennes de télémétrie autour du pas de tir, puis activez la console maîtresse dans le bunker.",
      "Install the three telemetry antennas around the pad, then activate the master console in the bunker."),
     ("Les antennes d'abord, la console ensuite.", "Antennas first, then the console."),
     ("Écrans allumés, paraboles en rotation. Nous pourrons suivre l'Arche jusqu'à la Lune.", "Screens on, dishes turning. We can track the Ark all the way to the Moon."),
     ("Antennes en place. Activez la console maîtresse.", "Antennas in place. Activate the master console.")),
    (("Alliages thermorésistants", "Heat-resistant alloys"),
     ("Les tuyères fondraient en quelques secondes. Cherchez des alliages réfractaires dans les montagnes, près des tunnels.",
      "The nozzles would melt in seconds. Find refractory alloys in the mountains, near the tunnels."),
     ("Quatre lingots d'alliage réfractaire, côté montagnes.", "Four refractory alloy ingots, up in the mountains."),
     ("Premier étage et tuyères assemblés sur la table.", "First stage and nozzles assembled on the table."),
     ("", "")),
    (("Remise en route offshore", "Offshore restart"),
     ("La plateforme pétrolière est prise dans la glace. Dégivrez ses deux pompes et ramenez trois fûts de RP-1.",
      "The oil rig is locked in ice. De-ice its two pumps and bring back three drums of RP-1."),
     ("Deux pompes à dégivrer, trois fûts de kérosène fusée.", "Two pumps to de-ice, three drums of rocket kerosene."),
     ("Les cuves sphériques se remplissent et le deuxième étage est en place.", "The spherical tanks are filling and the second stage is in place."),
     ("", "")),
    (("Compresseurs d'oxygène liquide", "Liquid oxygen compressors"),
     ("Récupérez deux compresseurs cryogéniques au laboratoire souterrain, puis raccordez les trois vannes sur la table.",
      "Recover two cryogenic compressors from the underground lab, then connect the three valves on the table."),
     ("Les compresseurs au laboratoire, puis les vannes.", "Compressors from the lab, then the valves."),
     ("Le LOX circule : vapeurs blanches le long de la fusée.", "LOX is flowing: white vapour along the rocket."),
     ("Compresseurs installés. Raccordez les vannes sur la table de lancement.", "Compressors installed. Connect the valves on the launch table.")),
    (("L'Arche", "The Ark"),
     ("Ma serre chauffée attend. Sauvez des semences et des boutures dans les fermes, et de l'eau potable.",
      "My heated greenhouse is waiting. Save seeds and cuttings from the farms, and clean water."),
     ("Trois caisses de semences et deux réserves d'eau.", "Three seed crates and two water reserves."),
     ("Le conteneur cryogénique est chargé. La vie fera le voyage.", "The cryogenic container is loaded. Life will make the trip."),
     ("", "")),
    (("Fenêtre météorologique", "Weather window"),
     ("Il me faut une éclaircie prévisible. Lâchez trois ballons-sondes dans trois régions éloignées (200 blocs au moins).",
      "I need a predictable clear spell. Release three weather balloons in three distant regions (at least 200 blocks apart)."),
     ("Trois stations, bien espacées.", "Three stations, well spread out."),
     ("Le centre de contrôle affiche une fenêtre de tir. Ne la ratons pas.", "The control centre shows a launch window. Let's not miss it."),
     ("", "")),
    (("Cœur de la zone zéro", "Heart of ground zero"),
     ("Voici une tenue NBC. Dans les ruines irradiées de l'ancien ennemi : isotopes, microprocesseurs durcis et pièces de foreuse He-3.",
      "Here is an NBC suit. In the irradiated ruins of the old enemy: isotopes, hardened microprocessors and He-3 drill parts."),
     ("Tenue fermée, toujours. Isotopes, puces et foreuse.", "Suit sealed, always. Isotopes, chips and drill."),
     ("Troisième étage, module hélium-3 et capsule : la fusée est complète sous les projecteurs.",
      "Third stage, helium-3 module and capsule: the rocket stands complete under the floodlights."),
     ("", "")),
    (("Sas et combinaison", "Airlock and spacesuit"),
     ("La combinaison est prête à l'atelier. Enfilez-la et tenez dix secondes dans le sas du bunker : étanchéité, oxygène, chauffage, radio.",
      "The suit is ready in the workshop. Put it on and stay ten seconds in the bunker airlock: seals, oxygen, heating, radio."),
     ("Le sas est dans l'angle du bunker. Combinaison complète.", "The airlock is in the corner of the bunker. Full suit."),
     ("Étanchéité validée. Plein final en cours, le givre couvre la coque : tout le monde au centre de contrôle.",
      "Seals confirmed. Final fuelling under way, frost covers the hull: everyone to the control centre."),
     ("", "")),
    (("Dégivrage de la vanne supérieure", "Upper valve de-icing"),
     ("Ici l'ingénieur, à la radio : la vanne du haut de la tour est prise dans la glace. Montez la purger avant l'annulation automatique !",
      "Engineer on the radio: the valve at the top of the tower is frozen. Get up there and purge it before auto-abort!"),
     ("En haut de la tour, sur le dernier palier.", "At the top of the tower, on the last landing."),
     ("Tous les voyants au vert. Sirène d'évacuation.", "All lights green. Evacuation siren."),
     ("", "")),
    (("Séquence d'allumage final", "Final ignition sequence"),
     ("C'est l'heure. Passez par le bras supérieur, installez-vous dans le cockpit, déroulez la check-list et confirmez l'allumage.",
      "It is time. Cross the upper arm, strap into the cockpit, run the checklist and confirm ignition."),
     ("La fusée vous attend : bras supérieur, cockpit, check-list.", "The rocket is waiting: upper arm, cockpit, checklist."),
     ("Mission accomplie.", "Mission accomplished."),
     ("", "")),
]
for i, (title, brief, remind, done, nxt) in enumerate(Q, 1):
    base = f"quest.{M}.winter.q{i}"
    t(base, *title)
    t(base + ".brief", *brief)
    t(base + ".remind", *remind)
    t(base + ".done", *done)
    if nxt[0]:
        t(base + ".next", *nxt)
