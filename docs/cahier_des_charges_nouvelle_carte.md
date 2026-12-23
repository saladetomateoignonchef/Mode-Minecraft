# Cahier des charges : nouvelle carte complète

## Objectif

Une carte entièrement dessinée pour le mod, sans le terrain généré par Minecraft : un nouveau type de monde, choisi à la
création, où le relief, les côtes, les fleuves, les routes et l'emplacement de chaque lieu sont fixés d'avance.

## Géographie choisie : un continent coupé en deux

Ouest américain, Est soviétique, une ligne de front au milieu (chaîne de montagnes, fleuve, villes disputées).

## Thèmes choisis (QCM)

Quand plusieurs thèmes sont cités, le lieu les réunit tous (par exemple un quartier par thème).

| Lieu | Thèmes choisis |
|---|---|
| Métropole | Ville futuriste : tours de verre, monorail, écrans géants, routes surélevées |
| Ville du désert | Médina orientale : ruelles, souks, minarets, palais, oasis |
| Ville soviétique | Capitale stalinienne : place rouge, avenues de parade, tours monumentales, métro luxueux |
| Base américaine | Base aérienne géante **et** QG ultramoderne |
| Base soviétique | Forteresse de béton : murs épais, miradors, étoile rouge géante, cour de parade |
| Cartel (jungle) | Domaine du baron : villa, piscine, zèbres, piste d'avion privée, gardes |
| Village sur pilotis | Marché flottant, repaire de contrebandiers, village dans les arbres, mangrove fantôme |
| Bastion rebelle (forêt) | Château en ruine réoccupé, remparts réparés avec de la tôle |
| Ville western (canyons) | Far West 1880 et Route 66 |
| Raffinerie | Complexe géant : colonnes, cuves, torchères, passerelles à escalader |
| Station polaire | Station scientifique, base sous la glace, brise-glace piégé, station radar arctique |
| Ville minière | Mine à ciel ouvert, mine d'uranium, galeries profondes, cité ouvrière |
| Base navale | Arsenal militaire, base de sous-marins, port de débarquement |
| Plateforme pétrolière | Plateforme géante et repaire de pirates |
| Silo nucléaire | Complexe enterré géant, silo dans la montagne, lanceurs mobiles |
| Bunker | Sous la colline, ligne fortifiée, abri antiatomique |
| Laboratoire secret | Sous une cabane (plus grand), expériences interdites, fausse usine |
| Poste frontière | Checkpoint Charlie, pont fortifié, mur et zone interdite, tunnel de montagne |
| Campements | Camps abandonnés |

Porte-avions, gares, trains et aéroports : pas de nouveau thème demandé, ils sont conservés.

## Propositions à valider

- **Taille :** environ 6 000 x 6 000 blocs, entourée par l'océan.
- **Ouest :** métropole futuriste, base américaine, base navale, canyons (western, raffinerie, mine).
- **Est :** capitale stalinienne, base soviétique, forêt du château rebelle, grand nord (stations polaires).
- **Sud :** désert (médina), jungle (domaine du baron, village sur pilotis).
- **Centre :** la ligne de front et ses postes frontière.
- **Camps ennemis :** les bases ne sont pas reliées. Aucune route ne traverse le front ; les passages sont fermés et
  se franchissent à pied, par la ruse ou par la force.
- **En mer :** plateformes pétrolières et porte-avions.
- **Compatibilité :** la carte ne concerne que les nouveaux mondes ; les mondes actuels restent jouables.

## Plan de la carte (validé)

![Plan de la carte](plan_carte.png)

Le dessin est produit par `python3 tools/generate_world_plan.py` : les coordonnées des côtes, fleuves, montagnes,
climats, routes et lieux y sont décrites en blocs et serviront à fabriquer le terrain.

## Découpage proposé

1. Plan de la carte dessiné et validé, puis terrain (relief, côtes, fleuves, climats, routes) et nouveau type de monde.
2. Métropole futuriste et capitale stalinienne.
3. Bases américaine et soviétique, ligne de front et postes frontière.
4. Médina, domaine du baron, village sur pilotis.
5. Western et Route 66, raffinerie, mine, château rebelle.
6. Stations polaires, base navale, plateformes.
7. Silos, bunkers, laboratoires, campements.

## Avancement

**Lot 1 fait :** terrain, climats, fleuves, routes et type de monde « Guerre froide ». Les villes, ports, silos, bunkers,
laboratoire et camps **actuels** sont posés aux positions du plan (`python3 tools/generate_map_data.py`).

Pas encore en jeu : voies ferrées et aéroports hors métropole.

**Campagne (ajout demandé après le lot 1) :** plaines vallonnées avec bosquets, et environ 360 lieux à position fixe
(liste `rural` de `plan.json`, construits par `Countryside.java`).

**Lot 2 fait :** métropole futuriste (`FutureCity.java`) et capitale stalinienne (`StalinCity.java`, métro luxueux dans
`Metro.java`), seulement sur la carte « Guerre froide » ; les mondes ordinaires gardent les anciens styles.

**Lots 3 à 7 faits** (monde neuf nécessaire) :

- **Lot 3 :** base aérienne américaine, forteresse de béton soviétique (la base de départ soviétique reste dans la
  capitale), tunnel sous la montagne, ponts fortifiés, Checkpoint Charlie, mur de la zone interdite (`FrontLine.java`).
- **Lot 4 :** médina orientale, domaine du baron avec zoo (zèbres), village sur pilotis (`MapCities.java`).
- **Lot 5 :** western et Route 66, raffinerie géante, mine à ciel ouvert et mine d'uranium, château en ruine
  (`MapCities2.java`).
- **Lot 6 :** station polaire colorée, base sous la glace, radar arctique, navire pris dans la banquise, alvéoles à
  sous-marins, plages de débarquement, arsenaux, annexe de plateforme, repaire de pirates.
- **Lot 7 :** silos dans la montagne, lanceurs mobiles, lignes fortifiées, abris antiatomiques, expériences interdites,
  fausse usine, laboratoire sous la cabane agrandi, camps abandonnés (`Landmarks.java`).

**Monorail roulant :** rame de 4 voitures en 3D sur la boucle de la métropole (`entity/monorail/`), virages arrondis,
4 stations, horaire calculé sur l'heure du monde (rien à sauvegarder), monde neuf nécessaire pour les nouveaux quais.
