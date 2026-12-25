# Cahier des charges : vidéo de présentation du Mode Minecraft

Version du mode au moment de la rédaction : **0.2.113** (NeoForge, Minecraft 1.21.1, Java 21).

## 0. Ma demande en bref

Je veux que tu réalises la vidéo de présentation de mon mode Minecraft. Elle doit montrer **toutes les fonctionnalités** et
**tous les objets ajoutés** (1 610 objets), avec de vraies images du jeu.

| Livrable | Durée visée | Format |
|---|---|---|
| A. Vidéo principale « Présentation » | 12 à 14 min | 1920 × 1080, 60 images/s |
| B. Vidéo « Catalogue complet » (tous les objets) | 5 à 7 min | 1920 × 1080, 60 images/s |
| C. Bande-annonce | 60 à 90 s | 1920 × 1080, 60 images/s |
| D. Trois vidéos courtes verticales | 30 à 45 s chacune | 1080 × 1920 |
| E. Miniature | 1 image | 1280 × 720 |
| F. Texte de la voix off et sous-titres français | | `.md` et `.srt` |

Les durées sont des propositions : si tu penses qu'il faut les changer pour que tout rentre, propose-le-moi avant de monter.

## 1. Contexte et objectifs

Mon mode transforme Minecraft en un grand jeu de guerre froide : une carte dessinée à la main, des villes, des bases
américaines et soviétiques, des armes, des véhicules terrestres, aériens, navals et spatiaux, des PNJ, un scénario et
des milliers de détails.

- **Objectif** : qu'une personne qui ne connaît pas le mode comprenne en 30 secondes ce qu'il est, et en fin de vidéo
  sache tout ce qu'il contient et comment l'installer.
- **Public** : joueurs francophones de Minecraft Java, amateurs de mods militaires, de véhicules et de survie scénarisée.
- **Ton** : sérieux et spectaculaire, ambiance film de guerre froide, sans exagération ni faux suspense.

## 2. Règles impératives

1. **Uniquement de vraies images du jeu.** Pas d'image générée, pas de rendu présenté comme une capture, pas de fonction
   inventée.
2. **Vérifier avant d'annoncer.** Ce document résume le mode ; en cas de différence, **le jeu a raison**. Si quelque
   chose ne marche pas pendant le tournage, ne le simule pas : note-le dans une liste de bugs et remets-la-moi.
3. **Noms exacts** des armes, véhicules et objets (annexe C).
4. Aucune information personnelle à l'écran : pseudo réel, adresse de serveur, notifications, bureau de l'ordinateur.
5. Musique libre de droits uniquement, avec la licence notée. Aucune musique ni extrait de film ou d'un autre jeu.
6. Ne publie rien sans mon accord.

## 3. Sources disponibles

| Source | Contenu |
|---|---|
| Dépôt GitHub `Mode-Minecraft` | code, `README.md` (description détaillée de chaque système), ce document |
| `docs/videos/` | captures en jeu déjà tournées (`jeu_*.mp4` : armes, mêlée, armures, explosifs, bots, blessures, hôpital, aéroport, métro, véhicules, drone, hélicoptère, avion léger, navire, porte-avions, largage) et animations (`presentation`, `train`, `armes`) |
| `docs/images/` | planches et plans. **Ce sont des rendus, pas des captures** : à n'utiliser qu'en fond ou en schéma |
| `docs/plan_carte.png` | plan de la carte, pour les transitions entre les lieux |
| `tools/demo_env.sh`, `tools/demo_lib.py`, `tools/record_demos.py` | tournage automatique (serveur + client, commandes par RCON, clavier et souris virtuels) |
| Page *Releases* du dépôt | fichier `.jar` du mode |

Les anciennes vidéos ont été tournées avec des versions plus anciennes : les sons d'armes et les prix ont changé depuis.
**Retourne les plans** au lieu de les réutiliser quand le son s'entend.

## 4. Moyens de tournage

**Option 1 (recommandée) : tournage sur mon PC** (Intel i5-11400F, 32 Go de RAM, RTX 3060).

- OBS Studio, capture de jeu, 1920 × 1080 à 60 images/s, débit d'au moins 20 Mb/s, son du jeu sur une piste séparée.
- Minecraft : distance d'affichage 16 à 24, volume « Musique » à 0, interface masquée (F1) sauf quand elle est le sujet.
- Si tu ne peux pas contrôler mon PC : donne-moi une **fiche de tournage plan par plan** (lieu, commande, touches,
  durée, angle). Je filme, je te remets les fichiers, tu montes.

**Option 2 : tournage automatique sur une machine virtuelle** avec les scripts du dépôt. Le rendu y est logiciel (sans
carte graphique), donc lent et peu fluide : utile pour une maquette, pas pour la version finale.

## 5. Préparer le monde

1. Installer NeoForge 1.21.1 puis le `.jar` du mode dans le dossier `mods`.
2. Créer un monde **neuf** de type **Guerre froide (carte dessinée)**, en mode créatif, avec les commandes activées.
   Sur un serveur : `level-type=modeminecraft\:guerre_froide`.
3. Faire **deux mondes** : un « bac à sable » (scénario désactivé) pour les démonstrations, un « scénario » en survie
   pour le choix du camp, les missions et la prison.

```
/gamerule modeminecraftScenario false
/gamerule doDaylightCycle false
/gamerule doMobSpawning false
/time set 1000
/weather clear
```

`doMobSpawning false` sert aux plans de démonstration. Remets-le à `true` pour filmer les villes vivantes, les bots, les
patrouilles et les batailles, sinon ils n'apparaissent pas.

4. Onglets créatifs du mode : armes ; véhicules terrestres ; aviation et espace ; naval et grues ; laboratoire et objets
   3D ; architecture ; équipement et soins ; PNJ.

### Commandes utiles au tournage (opérateur)

| Commande | Effet |
|---|---|
| `/tp @s x y z` | aller à un lieu de l'annexe B |
| `/locate structure modeminecraft:<nom>` | trouver une structure |
| `/mmlabo` | construit le laboratoire secret à l'endroit où l'on est |
| `/mmpad <1-5> [us\|urss]` | construit le pas de tir par paliers (face au nord) |
| `/mmwinter start [us\|urss]`, `status`, `next`, `stop` | acte « Hiver nucléaire » |
| `/mmmoon` | aller sur la Lune et revenir |
| `/mmvariant <variante\|off> [taille]` | impose une variante de ville avec `/place structure` |

## 6. Conducteur de la vidéo A

Le texte « Voix off » est une base : garde le sens et les faits, améliore le style si besoin. Chaque nouveau sujet a un
titre à l'écran, et chaque objet montré a son nom en bas à gauche.

### Séquence 1 — Accroche (0:00 à 0:30)
- **Images** : montage rapide (plans de 1 à 2 s) : tir au M1A2, décollage sur porte-avions, champignon atomique, fusée,
  métropole de nuit, assaut de bots. Finir sur la carte puis le titre.
- **Voix off** : « Et si Minecraft devenait une guerre froide ? Une carte entière, deux superpuissances, des centaines
  d'armes et de véhicules, et une course à la bombe qui finit sur la Lune. Voici mon mode. »

### Séquence 2 — La carte « Guerre froide » (0:30 à 1:40)
- **Images** : plan de la carte animé, puis survols : continent américain à l'ouest, soviétique à l'est, océan central,
  banquise, isthme et ligne de front, Caucase, fjords, volcans, steppe d'Aral, bayou, zone d'exclusion, archipel.
- **Montrer** : séquoias et arbres sur mesure, tempête de sable, blizzard, brume, orage, aurore boréale, Lune ronde.
- **Voix off** : « Une carte de six mille blocs de côté, dessinée à la main. À l'ouest les États-Unis, à l'est l'Union
  soviétique, et entre les deux un front. Chaque région a son relief, sa végétation, sa météo et ses lieux à fouiller. »

### Séquence 3 — Villes, bases et lieux (1:40 à 3:00)
- **Images** : un survol de 5 s par ville puis une entrée dans un bâtiment : métropole (gratte-ciel, monorail,
  autoroutes), capitale soviétique (place rouge, métro), base américaine, forteresse soviétique, médina, domaine du
  baron, village sur pilotis, ville western et Route 66, raffinerie, mine, château rebelle, station polaire.
- **Puis en rafale** : ports et bases navales, plateformes pétrolières, porte-avions à quai, silos, bunkers, camps, cité
  pirate, mangrove hantée, champ de bataille 14-18, fausse usine, fermes, aéroports civils, parkings à étages.
- **Vie de la ville** : civils, circulation aux feux, bus, commerçants, police, ambulance, casernes de pompiers.
- **Voix off** : « Aucune ville ne se ressemble. Les civils circulent, les commerçants vendent, la police patrouille, et
  la nuit les lumières s'allument. »

### Séquence 4 — Armes à feu (3:00 à 4:15)
- **Images** : stand de tir. Une arme par famille : pistolet, revolver, PM, fusil d'assaut, précision, pompe,
  mitrailleuse, lance-roquettes, armes spéciales (arbalète, taser, railgun, plasma). Terminer par le mur de toutes les
  armes.
- **Montrer** : visée, rechargement complet (chargeur puis culasse, **son bien audible**), modes de tir (B), inspection
  (H), allongé (X), se pencher, lunettes et thermique, silencieux, laser (T), lampe (L), table de modification, skins,
  menu rapide des accessoires (Y), munitions spéciales (G).
- **Voix off** : « 78 armes à feu, chacune avec son modèle 3D, son rechargement et ses bruits de métal. 138
  accessoires, des munitions spéciales, une balistique avec chute, vent, pénétration et ricochets. »

### Séquence 5 — Armes blanches et magiques (4:15 à 4:45)
- **Images** : katana (dégainage et ruée), claymore, marteau de guerre (onde de choc), tomahawk lancé, parade parfaite
  au bouclier et au sabre, coup dans le dos ; armes magiques ; rubis (minerai, outils, armure).
- **Voix off** : « De la dague à la claymore, avec combos, parades et attaques spéciales. Et un nouveau minerai : le rubis. »

### Séquence 6 — Explosifs et tourelles (4:45 à 5:20)
- **Images** : les 12 grenades (une par une, 1,5 s), C4 et détonateur, mine Claymore, mortier, puis les 6 tourelles
  montées (M2, MG-42, Vickers, Flakvierling, Mk 19, DShK).

### Séquence 7 — Équipement et médecine (5:20 à 6:00)
- **Images** : défilé des casques (12) de l'Antiquité à aujourd'hui, gilets (10) et plaques, pantalons et rangers (8 + 8),
  tenues d'infiltration, sac à dos, jumelles de vision nocturne. Puis une chute : fracture, attelle, plâtre ;
  saignement, garrot, défibrillateur, hôpital.
- **Voix off** : « Chaque pièce se voit sur le personnage et change vraiment le combat. Et une blessure se soigne. »

### Séquence 8 — Véhicules terrestres (6:00 à 6:50)
- **Images** : chars (M1A2, T-90, T-14, T-80), blindés, Humvee, camions, lance-roquettes multiples, véhicules civils,
  voiture de police (sirène), pompiers (canon à eau, échelle, ambulance), puis les **6 supercars** : intérieur, portes,
  moteur, mode de conduite, recharge à la borne, flammes d'échappement.
- **Montrer** : changement de place (C), tir au canon, vision thermique, dégâts aux chenilles, écrasement d'arbres.
- **Voix off** : « À l'échelle un pour un. Un char se conduit, se ravitaille, se répare. »

### Séquence 9 — Ciel et drones (6:50 à 7:50)
- **Images** : au moins 4 avions soviétiques et 4 américains, B-29 et soute à bombes, furtifs, cockpit avec HUD, bang
  supersonique, leurres, siège éjectable, C-130 qui largue un véhicule, hélicoptères (Black Hawk, Apache, Mi-24), avion
  léger civil, avion de ligne ; drones en caméra FPV (les 5 modèles), brouillage.

### Séquence 10 — Mer, ports et rails (7:50 à 8:50)
- **Images** : porte-avions pilotés (catapulte, appontage), croiseurs, destroyers, sous-marins, torpille et missile
  antinavire, navire qui coule ; portique, pont roulant, grue offshore, chariot élévateur, conteneurs ; monorail, train
  du Mesa (ticket, contrôleur), TGV, train de marchandises, métro.

### Séquence 11 — Missiles et arme nucléaire (8:50 à 9:30)
- **Images** : S-400 (écran radar, interception), S-500, Iskander, missile de croisière ; puis le bombardement
  nucléaire : flash, champignon, onde de choc, cratère, radiations, compteur Geiger, tenue Hazmat.
- **Plan à tourner en dernier**, sur une copie du monde.

### Séquence 12 — Scénario et factions (9:30 à 10:40)
- **Images** (monde scénario) : choix du camp, dortoir et casier, officiers « ! » et « ? », livre de quêtes (huit
  chapitres), journal (J), grades et réputation, armurerie (**paiement en or ou en diamant uniquement**), capture aux
  serre-flex, prison et interrogatoire, stand de tir, bombardier ennemi et compte à rebours.
- **Factions** : police, SWAT, milice, rebelles, soviétiques, US Army, cartel, gangs, shérifs, mercenaires, Faucons
  Blancs et leur Chef à la Pourfendeuse de Dragons, les six chefs de faction.
- **Voix off** : « Choisissez votre camp. Montez en grade. Et empêchez l'ennemi d'avoir la bombe avant vous. »

### Séquence 13 — Laboratoire et décors (10:40 à 11:10)
- **Images** : laboratoire secret (sas, microscope, centrifugeuse, coffre biométrique) ; traveling le long des
  collections de décors : maison, rue, base US, base soviétique, désert, cartel, nature (plus de 700 objets).

### Séquence 14 — Hiver nucléaire et Lune (11:10 à 12:20)
- **Images** : pluie de cendres et blizzard, les six spécialistes, construction du pas de tir en 5 paliers, combinaison
  EVA, tableau de bord et IGNITION, décollage, voyage, alunissage, pesanteur 1/6, empreintes, drapeau, Terre dans le
  ciel noir, retour.
- **Voix off** : « Après la bombe, l'hiver. Quinze quêtes pour construire une fusée, et quitter la Terre. »

### Séquence 15 — Confort de jeu et conclusion (12:20 à 13:10)
- **Images** : livre des recettes (R recette, U utilisations), table d'armement, établis, son dans un tunnel puis au
  loin, mise à jour automatique (notification), comment installer.
- **Voix off** : « Installez-le une fois, il se met à jour tout seul. Lien en description. »
- **Écran final** (8 s) : titre, version, « NeoForge 1.21.1 », emplacement pour le lien.

## 7. Liste de contrôle des fonctionnalités

Chaque ligne doit apparaître au moins une fois dans la vidéo A. Coche-les et rends-moi la liste avec le minutage.

**Monde**
- [ ] Carte « Guerre froide » et toutes ses régions
- [ ] Lieux des régions : cimetière de navires, radar Duga, tours de guet, centrale géothermique, phare, pétrolier brisé,
  contrebandiers, fête foraine abandonnée, grottes marines, arches, pont suspendu, mine, gouffre, scierie
- [ ] Météo et terrain : tempête de sable, blizzard, brume, orage, aurore, brume de chaleur, boue, sable, glace mince, houle
- [ ] Nature : végétation sur mesure, sources chaudes et geysers, banquise et icebergs, courant des rivières, cueillette
- [ ] Faune : corbeaux, vautours, coyotes, serpents, ours, loups, cerfs, phoques, aigles, mouettes, scorpions, zèbres
- [ ] Campagne : fermes, champs, moulins, hameaux, ruines, stations-service, campements et tentes

**Villes et bâtiments**
- [ ] Toutes les villes de l'annexe B et les styles de bâtiments
- [ ] Bases US et URSS : piste, hangars, tour de contrôle, héliports, armurerie, hôpital, cantine, dortoir, prison,
  bunker de commandement, bunker du général, gare militaire, dépôt de carburant, station radar
- [ ] Silos, bunkers, bases navales, plateformes, porte-avions, laboratoire secret, poste frontière

**Combat**
- [ ] Armes à feu (78), accessoires (138), munitions et munitions spéciales, niveaux d'arme et skins
- [ ] Balistique : chute, vent, pénétration, ricochet, zones du corps, respiration, se pencher, ramper, surchauffe
- [ ] Armes blanches, magiques, bouclier balistique
- [ ] Grenades, C4, Claymore, mortier, mines antichars, tourelles
- [ ] Casques, gilets, plaques, pantalons, rangers, tenues d'infiltration, sac à dos, lampes, vision nocturne

**Véhicules**
- [ ] Blindés et camions, patrouilles et blindés pilotés par l'IA, grandes batailles
- [ ] Voitures civiles et électriques, bornes de recharge, supercars, police, pompiers, ambulance
- [ ] Avions militaires et civils, hélicoptères, drones, furtivité, parachutes, réarmement
- [ ] Navires, sous-marins, porte-avions pilotables, semi-rigides, drone naval
- [ ] Monorail, train du Mesa, TGV, fret, métro, bus
- [ ] Grues, portique, chariot élévateur, conteneurs, largage aérien
- [ ] S-400, S-500, Iskander, HIMARS, lance-roquettes fixes, bombes, arme nucléaire

**Jeu**
- [ ] Scénario : camps, histoire en huit chapitres, missions, petites tâches, contrats de chasse, réputation, grades,
  économie (liasses, or, diamants), marché noir, gadgets, prisonniers, désertion, victoire
- [ ] Factions, civils, braquages, témoins et radio, cartes d'accès et chambres fortes, chefs et boss, micro-événements
- [ ] Blessures et soins
- [ ] Hiver nucléaire (15 quêtes), pas de tir, fusée, combinaison EVA, Lune
- [ ] Livre des recettes, tables et établis, son 3D, mise à jour automatique

## 8. Vidéo B : catalogue complet

- Les **1 610 objets** de l'annexe C doivent tous apparaître, avec leur nom lisible.
- Un chapitre par onglet créatif (titre avec le nombre d'objets), chapitres repérés par minutage dans la description.
- Objets ordinaires : grilles de 30 à 40 icônes ou objets posés, 5 à 6 s par grille.
- Pièces maîtresses (armes, véhicules, supercars, fusées, objets de laboratoire) : 1 à 2 s chacune, en rotation.
- Les 805 objets de l'onglet « Laboratoire et objets 3D » sont posés en rangées par thème et filmés en traveling, avec
  une grille récapitulative des noms.
- Contrôle : `/mmitems` écrit la liste officielle dans `audit/items.txt` ; compare-la à ta liste de plans et signale
  tout objet manquant.

## 9. Bande-annonce et vidéos verticales

- **Bande-annonce** : aucune voix off obligatoire ; phrases courtes à l'écran (« UNE CARTE », « DEUX CAMPS », « UNE
  BOMBE », « LA LUNE »), montage sur le rythme, titre et « disponible pour NeoForge 1.21.1 ».
- **Verticales** : (1) les armes et leurs rechargements, (2) les véhicules, (3) de la bombe à la Lune. Le sujet reste au
  centre de l'image, texte lisible sur téléphone.

## 10. Montage, son et habillage

- Plans de 2 à 5 s, mouvements de caméra lents et réguliers, pas de secousses inutiles. Fondus entre chapitres seulement.
- Habillage guerre froide : dossiers classifiés, carte d'état-major, police lisible façon machine à écrire pour les
  titres ; rouge pour l'URSS, bleu pour les États-Unis.
- **Les sons du jeu sont importants** (culasses, rechargements, moteurs, sabre) : baisser la musique pendant ces plans.
- Voix off en français, débit calme. Niveau final environ -14 LUFS, sans saturation.
- Sous-titres français relus, noms d'armes et de véhicules vérifiés.
- Export : MP4 H.264, 16 à 20 Mb/s, audio AAC 320 kb/s.

## 11. Déroulement et validations

1. Tu lis ce document et le `README.md`, puis tu me poses tes questions en une seule fois.
2. Tu me remets le **plan de tournage** (liste des plans) : je le valide.
3. Tournage, avec la liste des bugs rencontrés.
4. **Maquette** de la vidéo A en basse qualité : je la valide.
5. Versions finales, puis les fichiers B à F.

## 12. Critères d'acceptation

- [ ] Toutes les cases de la partie 7 sont cochées avec un minutage.
- [ ] Les 1 610 objets apparaissent dans la vidéo B.
- [ ] Aucune image qui ne vient pas du jeu n'est présentée comme le jeu.
- [ ] Aucune information personnelle visible, licences des musiques fournies.
- [ ] 1080p à 60 images/s, fluide, sans interface parasite.
- [ ] Je remets la vidéo à quelqu'un qui ne connaît pas le mode : il sait l'expliquer après l'avoir vue.

## Annexe A : touches par défaut (notation clavier AZERTY)

| Situation | Touches |
|---|---|
| Arme à feu | clic gauche tirer, clic droit viser, R recharger, B mode de tir, H inspecter, G type de munition, T laser, L lampe (Maj : mode), V sous le canon, C crosse ou baïonnette, Y accessoires, A / E se pencher, Maj retenir son souffle, X ramper |
| Équipement | N visière ou vision nocturne, V visière EVA, K sac à dos, L lampes du casque |
| Véhicules | Z/Q/S/D conduire, C changer de place, W zoom (véhicule militaire), H déployer les lance-missiles ou sirène de police |
| Aviation | Z/S gaz, souris direction, Ctrl postcombustion, G train, O soute, R arme, X leurres, C maintenu éjection |
| Supercar | I moteur, L phares, `,` `;` `:` clignotants et warnings, G mode, K klaxon, H capote, B antipatinage, Espace frein à main |
| Grues et chariot | Z/Q/S/D, R / F ou molette monter et descendre, Espace ou G accrocher |
| Pompiers | K stabilisateurs, L gyrophares, J mât, R canon à eau, V type de jet |
| Interface | J journal, O panneau des recettes, R recette, U utilisations |

Les touches des véhicules peuvent changer selon le type : vérifie dans *Options > Commandes > Mode Minecraft*.

## Annexe B : lieux de la carte « Guerre froide »

Coordonnées X / Y / Z au centre du lieu. Arrive en volant en mode créatif et ajoute 40 à Y pour ne pas apparaître dans un mur.

| Lieu | X | Y | Z |
|---|---|---|---|
| Métropole | -1944 | 71 | -248 |
| Base aérienne américaine | -1144 | 68 | -952 |
| Ville western (Mesa) | -1544 | 78 | 696 |
| Raffinerie | -2152 | 82 | 1144 |
| Mine à ciel ouvert | -744 | 96 | 344 |
| Domaine du baron (cartel) | -1896 | 69 | 1896 |
| Village sur pilotis | -904 | 65 | 1976 |
| Capitale et base soviétiques | 1896 | 70 | -456 |
| Château rebelle | 1352 | 69 | 552 |
| Médina du désert | 1496 | 70 | 1800 |
| Station polaire | -456 | 68 | -2152 |
| Silo à missiles US | -824 | 96 | -1592 |
| Silo à missiles soviétique | 824 | 96 | -1528 |
| Bunker US | -520 | 77 | -520 |
| Bunker soviétique | 536 | 71 | 104 |
| Laboratoire secret | 856 | 71 | 904 |
| Base navale américaine | -2472 | 63 | 616 |
| Base navale soviétique | 2504 | 63 | 568 |
| Porte-avions américain | -2856 | 63 | -1544 |
| Porte-avions soviétique | 2856 | 63 | -952 |
| Plateforme pétrolière | 8 | 63 | 1656 |
| Plateforme pétrolière | 2744 | 63 | 2504 |
| Forteresse de béton soviétique | 976 | 70 | -794 |
| Tunnel sous la montagne | 8 | 139 | -1404 |
| Pont fortifié | -160 | 65 | -286 |
| Checkpoint Charlie | 150 | 69 | 411 |
| Mur de la zone interdite | 124 | 70 | 560 |
| Base sous la glace | 688 | 65 | -2292 |
| Radar arctique | 1608 | 71 | -2302 |
| Navire pris dans les glaces | 2302 | 62 | -2498 |
| Alvéoles à sous-marins | -2562 | 63 | 426 |
| Plage de débarquement | -2444 | 63 | 766 |
| Arsenal | -2246 | 72 | 584 |
| Repaire de pirates | 2520 | 62 | 2464 |
| Lanceurs mobiles US | -924 | 81 | -1444 |
| Lanceurs mobiles soviétiques | 876 | 80 | -1374 |
| Ligne fortifiée US | -214 | 76 | -624 |
| Ligne fortifiée soviétique | 126 | 72 | 36 |
| Abri antiatomique US | -916 | 68 | -736 |
| Abri antiatomique soviétique | 2134 | 67 | -166 |
| Laboratoire d'expériences | -1412 | 68 | -1982 |
| Fausse usine | -632 | 84 | 1038 |
| Cimetière de navires | 1952 | 64 | 1052 |
| Radar Duga | 2432 | 65 | 1292 |
| Tour de guet incendie | -2308 | 71 | -1558 |
| Centrale géothermique | 2056 | 69 | -1444 |
| Phare | -88 | 87 | 2072 |
| Épave sur les récifs | 30 | 62 | 2500 |
| Camp de contrebande du bayou | -616 | 63 | 1984 |
| Fête foraine abandonnée | 828 | 66 | 1118 |
| Grotte marine | -104 | 62 | 2204 |
| Bunker dans le roc | 1012 | 102 | -1308 |
| Mine abandonnée | -2028 | 69 | 752 |
| Pont des gorges du Caucase | 1640 | 185 | -1264 |
| Arche de mer | -266 | 62 | 2284 |
| Arche de grès | -1816 | 89 | 984 |
| Gouffre | -2436 | 79 | 244 |
| Scierie | -2024 | 66 | -1374 |
| Casemate radar | -2516 | 71 | -1796 |
| Balise météo | 892 | 66 | -2308 |
| Champ de bataille 14-18 | -72 | 64 | -232 |
| Station-service US | -354 | 72 | 483 |
| Champ de bataille | 371 | 69 | -1845 |
| Ruines | 656 | 71 | -1841 |
| Château d'eau | 872 | 80 | -1835 |
| Pylône radio | 916 | 77 | -1867 |
| Champs cultivés | 549 | 73 | -1781 |
| Moulin | 1530 | 75 | -1564 |
| Étang | 1632 | 75 | -1455 |
| Hameau | -2443 | 68 | -915 |
| Ferme | -2229 | 67 | -889 |

## Annexe C : liste complète des 1610 objets

Format : nom en jeu (`identifiant`). Pour obtenir un objet : `/give @s modeminecraft:identifiant`.

### Armes et munitions (355)

Épée en rubis (`rubis_sword`) · Dague en rubis (`rubis_dagger`) · Marteau de guerre en rubis (`rubis_war_hammer`) · Épée de flammes (`flame_sword`) · Lame de givre (`frost_sword`) · Dague venimeuse (`venom_dagger`) · Lame de l'End (`ender_blade`) · Marteau du tonnerre (`thunder_hammer`)  
Arc en rubis (`rubis_bow`) · Bâton de feu (`fire_staff`) · Munitions 9 mm (`ammo_9mm`) · Munitions .45 ACP (`ammo_45acp`) · Munitions .50 AE (`ammo_50ae`) · Munitions .357 Magnum (`ammo_357`) · Munitions 5,7 mm (`ammo_57`) · Munitions 4,6 mm (`ammo_46`)  
Munitions 7,62×25 mm (`ammo_762x25`) · Munitions 5,45 mm (`ammo_545`) · Munitions 5,56 mm (`ammo_556`) · Munitions 7,62 mm (`ammo_762`) · Munitions 7,62×54R (`ammo_762x54r`) · Munitions 7,92 mm Mauser (`ammo_792`) · Munitions .338 Lapua (`ammo_338`) · Munitions .50 BMG (`ammo_50bmg`)  
Balles .45 Colt (`ammo_45colt`) · Balles .500 S&W (`ammo_500sw`) · Balles .44 Magnum (`ammo_44mag`) · Balles .408 CheyTac (`ammo_408`) · Balle de plomb (`lead_ball`) · Carreau d'arbalète (`crossbow_bolt`) · Cartouche de taser (`taser_cartridge`) · Cellule de rubis (`ruby_cell`)  
Ogive de Panzerfaust 3 (`pzf3_warhead`) · Missile Stinger (`stinger_missile`) · Missile Javelin (`javelin_missile`) · Plasma (`plasma_ball`) · Cartouches calibre 12 (`shotgun_shell`) · Grenade 40 mm (`grenade_40mm`) · Canon de rechange (`spare_barrel`) · Roquette RPG (`rpg_rocket`)  
Glock 17 (`glock17`) · Desert Eagle (`desert_eagle`) · Beretta M9 (`beretta_m9`) · Colt M1911 (`colt_m1911`) · Colt Python (`colt_python`) · Makarov PM (`makarov`) · MP5 (`mp5`) · UZI (`uzi`)  
FN P90 (`p90`) · MP7 (`mp7`) · Thompson M1928 (`thompson`) · Kriss Vector (`vector`) · PPSh-41 (`ppsh41`) · AK-47 (`ak47`) · AK-74 (`ak74`) · M4 (`m4`)  
HK416 (`hk416`) · FAMAS (`famas`) · FN SCAR-H (`scar_h`) · HK G36 (`g36`) · Steyr AUG (`aug`) · Tavor TAR-21 (`tavor`) · M16A4 (`m16a4`) · HK G3 (`g3`)  
AN-94 (`an94`) · Barrett M82 (`barrett_m82`) · AWM (`awm`) · Dragunov SVD (`dragunov`) · Mosin-Nagant (`mosin_nagant`) · Kar98k (`kar98k`) · M14 EBR (`m14_ebr`) · Remington 870 (`remington_870`)  
Benelli M4 (`benelli_m4`) · SPAS-12 (`spas12`) · AA-12 (`aa12`) · Fusil à canon scié (`sawed_off`) · M249 (`m249`) · PKM (`pkm`) · M60 (`m60`) · Minigun M134 (`minigun`)  
RPG-7 (`rpg7`) · M32 MGL (`m32_mgl`) · M79 (`m79`) · AT4 (`at4`) · SIG Sauer P226 (`sig_p226`) · USP-S .45 (`usp_s`) · FN Five-seveN (`five_seven`) · CZ-75 Auto (`cz75_auto`)  
Luger P08 (`luger_p08`) · Pistolet à silex (`flintlock`) · Smith & Wesson Model 500 (`sw_model_500`) · Colt Single Action Army (`colt_saa`) · Mateba Unica 6 (`mateba_unica`) · Taurus Raging Bull (`raging_bull`) · Taurus Judge (`taurus_judge`) · Glock 18 (`glock18`)  
UMP-45 (`ump45`) · PP-19 Bizon (`pp19_bizon`) · MAC-10 (`mac10`) · Scorpion EVO 3 (`scorpion_evo`) · AK-74U (`ak74u`) · Galil ACE (`galil_ace`) · FN FAL (`fn_fal`) · AK-12 (`ak12`)  
M1 Garand (`m1_garand`) · Mossberg 590 (`mossberg_590`) · M24 SWS (`m24`) · CheyTac M200 Intervention (`cheytac_m200`) · M72 LAW (`m72_law`) · Panzerfaust 3 (`panzerfaust3`) · FIM-92 Stinger (`stinger`) · FGM-148 Javelin (`javelin`)  
Arbalète tactique (`tactical_crossbow`) · Taser (`taser`) · Railgun en rubis (`ruby_railgun`) · Fusil à plasma (`plasma_rifle`) · VSS Vintorez (`vss`) · Fusil brouilleur anti-drone (EMP) (`emp_jammer_rifle`) · Browning M2HB (.50 Cal) (`m2_browning`) · DShK 12,7 mm (`dshk`)  
MG-42 sur trépied Lafette (`mg42`) · Vickers (`vickers`) · Maxim M1910 (affût Sokolov) (`maxim_m1910`) · Flakvierling 20 mm (`flakvierling`) · Lance-grenades automatique Mk 19 (`mk19`) · Caisse de munitions .50 BMG (100) (`ammo_box_50`) · Caisse de 250 cartouches 7,92 mm Mauser (`ammo_box_792`) · Bande en toile de 250 cartouches .303 British (`ammo_belt_303`)  
Bande en toile de 250 cartouches 7,62x54R (`ammo_belt_762r`) · Chargeur de 20 obus de 20 mm (`flak_magazine_20mm`) · Caisse de 32 grenades de 40 mm liées (`ammo_box_40mm`) · Couteau de combat (`combat_knife`) · Karambit (`karambit`) · Katana (`katana`) · Masse d'armes (`mace`) · Marteau de guerre (`war_hammer`)  
Hache tactique (tomahawk) (`tomahawk`) · Matraque électrique (`stun_baton`) · Machette (`machete`) · Kukri (`kukri`) · Wakizashi (`wakizashi`) · Dague (`dagger`) · Claymore (épée à deux mains) (`claymore`) · Rapière (`rapier`)  
Cimeterre (`scimitar`) · Lance (`lance`) · Hallebarde (`halberd`) · Faux de guerre (`war_scythe`) · Poing américain (`brass_knuckles`) · Pied-de-biche (`crowbar`) · Sabre d'abordage (`cutlass`) · Machette en or d'El Patrón (`golden_machete`)  
Bouclier balistique lourd (`ballistic_shield`) · Grenade à fragmentation M67 (`frag_grenade`) · Grenade offensive MK3A2 (`offensive_grenade`) · Semtex (grenade collante) (`semtex`) · Cocktail Molotov (`molotov`) · Grenade à sous-munitions (`cluster_grenade`) · Grenade flashbang M84 (`flashbang`) · Grenade fumigène M18 (`smoke_grenade`)  
Grenade à gaz toxique (`gas_grenade`) · Grenade IEM (`emp_grenade`) · Grenade leurre (`decoy_grenade`) · Grenade à impulsion (`impulse_grenade`) · Grenade de détection (`sensor_grenade`) · Mini-grenade (`bomblet`) · C4 (`c4`) · Détonateur (`detonator`)  
Mine Claymore M18A1 (`claymore_mine`) · Mortier (`mortar`) · Obus de mortier (`mortar_shell`) · Mine antichar TM-62 (`tm62_mine`) · Mine antichar M15 (`m15_mine`) · Viseur point rouge (`red_dot_sight`) · Viseur holographique (`holo_sight`) · Lunette x4 (`acog_scope`)  
Silencieux (`silencer`) · Compensateur (`compensator`) · Poignée verticale (`vertical_grip`) · Poignée inclinée (`angled_grip`) · Chargeur 24 coups (`magazine_24`) · Chargeur 36 coups (`magazine_36`) · Chargeur camembert (75) (`drum_magazine`) · Poignée courte (`stubby_grip`)  
Poignée d'angle Magpul AFG (`magpul_afg`) · Poignée Magpul RVG (`magpul_rvg`) · Poignée Magpul MVG (`magpul_mvg`) · Poignée BCM KAG (`bcm_kag`) · Butée de main (`hand_stop`) · Grip-Pod (bipied intégré) (`grip_pod`) · Bipied Harris (`harris_bipod`) · Poignée lampe tactique (`flashlight_grip`)  
Poignée laser (`laser_grip`) · Poignée lampe + laser (`light_laser_grip`) · Poignée avant en bois (`wooden_foregrip`) · Poignée pliante (`folding_grip`) · Poignée en carbone (`carbon_grip`) · Poignée avant en caoutchouc (`rubber_foregrip`) · Lance-grenades M203 (`m203`) · Fusil à pompe M26 MASS (`m26_mass`)  
Baïonnette (`bayonet`) · Poignée avant en rubis (`ruby_foregrip`) · Poignée Tango Down (`tango_down_grip`) · Poignée Magpul MOE (`magpul_moe`) · Poignée Magpul K2 (`magpul_k2`) · Poignée Hogue (`hogue_grip`) · Poignée BCM Gunfighter (`bcm_gunfighter`) · Poignée Tango Down Battle Grip (`tango_battle_grip`)  
Poignée ergonomique (`ergo_grip`) · Poignée en noyer (`walnut_grip`) · Poignée nacrée (`pearl_grip`) · Poignée gravée en or (`gold_grip`) · Poignée pistolet en rubis (`ruby_pistol_grip`) · Poignée squelette (`skeleton_grip`) · Poignée compacte (`compact_grip`) · Poignée de compétition (`competition_grip`)  
Poignée granitée (`stippled_grip`) · Poignée à repose-pouce (`thumb_rest_grip`) · Crimson Trace Lasergrip (`lasergrip`) · Poignée avec rangement (`storage_grip`) · Poignée à empreintes de doigts (`finger_groove_grip`) · Poignée Magpul MIAD (`magpul_miad`) · Poignée amortissante en gel (`gel_grip`) · Lunette thermique (`thermal_scope`)  
Lunette de vision nocturne (`night_vision_scope`) · Viseur Kobra (`kobra_sight`) · Viseur RMR (`rmr_sight`) · Viseur réflexe mini (`mini_reflex`) · Viseur holographique + loupe x3 (`holo_magnifier`) · Lunette variable 1-6x (`lpvo`) · Lunette x6 (`scope_x6`) · Lunette x8 (`scope_x8`)  
Lunette de sniper x12 (`scope_x12`) · Lunette PSO-1 (`pso1`) · Lunette télémétrique (`rangefinder_scope`) · ELCAN SpecterDR (`elcan`) · Viseur prismatique x2 (`prism_x2`) · Hausse ghost ring (`ghost_ring`) · Lunette x4 + viseur à 45° (`canted_scope`) · Laser PEQ-15 (`peq15`)  
Lunette de chasse x4 (`hunting_scope`) · Lunette numérique (`digital_scope`) · Lunette en rubis (`ruby_scope`) · Crosse fixe A2 (`a2_stock`) · Crosse télescopique CTR (`ctr_stock`) · Crosse Magpul PRS (`prs_stock`) · Crosse squelette (`skeleton_stock`) · Crosse pliante (`folding_stock`)  
Crosse filaire (`wire_stock`) · Crosse en bois (`wooden_stock`) · Crosse sniper avec appui-joue (`cheek_rest_stock`) · Crosse à trou de pouce (`thumbhole_stock`) · Sans crosse (retirée) (`no_stock`) · Attelle de pistolet (`pistol_brace`) · Tube tampon seul (`buffer_tube`) · Talon amortisseur Limbsaver (`limbsaver_pad`)  
Crosse hydraulique Knoxx (`knoxx_stock`) · Crosse en carbone (`carbon_stock`) · Crosse avec monopode (`monopod_stock`) · Crosse Accuracy International (`ai_stock`) · Crosse AK Zhukov (`zhukov_stock`) · Crosse pliante latérale SCAR (`scar_folding_stock`) · Crosse en rubis (`ruby_stock`) · Frein de bouche (`muzzle_brake`)  
Cache-flamme (`flash_hider`) · Chargeur étendu (+35 %) (`extended_mag`) · Chargeur rapide (`fast_mag`) · Lance-grenades M320 (`m320`) · Lance-grenades GP-25 Kostyor (`gp25`) · Lance-grenades AG36 (`ag36`) · Lance-grenades FN EGLM (`fn_eglm`) · Lance-grenades HK79 (`hk79`)  
Laser tactique rouge (`laser_red`) · Laser tactique vert (`laser_green`) · Laser tactique bleu (`laser_blue`) · Laser tactique violet (`laser_purple`) · Laser tactique jaune (`laser_yellow`) · Laser tactique orange (`laser_orange`) · Laser tactique cyan (`laser_cyan`) · Laser tactique blanc (`laser_white`)  
Laser arc-en-ciel (`laser_rainbow`) · Lampe torche de fortune scotchée (`duct_tape_flashlight`) · Lampe tactique SureFire M600 Scout (`surefire_m600`) · Projecteur tactique Streamlight TLR-1 HL (`streamlight_tlr1`) · Boîtier laser-lampe AN/PEQ-15 (`an_peq15`) · Illuminateur infrarouge MAWL-C1+ IR (`mawl_c1`) · Silencieux SilencerCo Omega 9K (`omega_9k`) · Silencieux SilencerCo Osprey 45 (`osprey_45`)  
Silencieux Gemtech GM-9 (`gemtech_gm9`) · Silencieux B&T Impuls-IIA (`bt_impuls`) · Silencieux Dead Air Wolfman (`dead_air_wolfman`) · Silencieux SilencerCo Hybrid 46 (`hybrid_46`) · Silencieux Rugged Obsidian 45 (`obsidian_45`) · Silencieux AAC Ti-RANT 45 (`ti_rant_45`) · Silencieux SureFire SOCOM556-RC2 (`socom556`) · Silencieux Huxwrx Flow 556 (`huxwrx_flow`)  
Silencieux B&T Rotex-V (`bt_rotex`) · Silencieux Dead Air Sandman-S (`sandman_s`) · Silencieux PBS-1 (`pbs1`) · Silencieux PBS-4 (`pbs4`) · Silencieux TGP-A (`tgp_a`) · Silencieux Rugged Surge 7.62 (`surge_762`) · Silencieux SureFire SOCOM762-RC2 (`socom762`) · Silencieux AAC 762-SDN-6 (`aac_sdn6`)  
Silencieux SilencerCo Omega 300 (`omega_300`) · Silencieux Thunder Beast Ultra 9 (`thunder_beast`) · Silencieux intégral (type MP5SD) (`integral_sd`) · Silencieux artisanal (bouteille) (`bottle_silencer`) · Silencieux en rubis (`ruby_silencer`) · Silencieux à écho (sculk) (`echo_silencer`) · Silencieux d'obsidienne (`obsidian_silencer`) · Silencieux OSS Helix 6 (`oss_helix`)  
Lunette de sniper Leupold Mark 4 x6 (`leupold_x6`) · Lunette de sniper Schmidt & Bender x12 (`sb_x12`) · Lunette de sniper Nightforce x20 (`nightforce_x20`) · Lunette variable S&B PM II 5-25x (`sb_pm2_5_25`) · La Pourfendeuse de Dragons (`dragonslayer`) · Caisse de 14,5 mm (`ammo_box_145`) · Bande AP-I (25 / 30 mm) (`ap_i_belt`) · Bande HE-I (25 / 30 mm) (`he_i_belt`)  
Obus flèche APFSDS (`apfsds_shell`) · Obus explosif HE-FRAG (`he_shell`) · Obus à charge creuse HEAT-MP (`heat_shell`) · Missile 9M119 Refleks (`cannon_atgm_missile`) · Roquette 122 mm (Grad) (`grad_rocket`) · Roquette de 107 mm (`rocket_107`) · Lance-roquettes Type 63 (trépied) (`type63_launcher`) · Roquette guidée 227 mm (`mlrs_rocket`)  
Missile tactique ATACMS (`atacms_missile`) · Roquette S-8 (80 mm) (`s8_rocket`) · Roquette Hydra-70 (`hydra_rocket`) · Missile antichar guidé (`atgm_missile`) · Missile 48N6E3 (S-400) (`missile_48n6e3`) · Missile 9M96E2 (S-400) (`missile_9m96e2`) · Intercepteur 77N6-N (S-500) (`missile_77n6n`) · Missile 40N6M (S-500) (`missile_40n6m`)  
Missile 9M723-HE (Iskander) (`iskander_he`) · Missile 9M723-Cluster (Iskander) (`iskander_cluster`) · Missile 9M723-EMP (Iskander) (`iskander_emp`) · Bombe explosive AN-M65 (500 kg) (`bomb_500kg_he`) · Bombe incendiaire AN-M76 (napalm) (`bomb_incendiary_napalm`) · Bombe nucléaire stratégique (`strategic_nuclear_bomb`) · Missile air-air infrarouge (`aam_ir_missile`) · Missile air-air à guidage radar (`aam_radar_missile`)  
Missile air-sol de précision (`agm_missile`) · Missile anti-radar (`arm_missile`) · Missile de croisière (`cruise_missile`) · Obus naval (130 mm) (`naval_shell`) · Bande de CIWS (20/30 mm) (`ciws_belt`) · Missile antinavire rasant (`ashm_missile`) · Missile hypersonique (Zircon / CPS) (`hypersonic_missile`) · Missile antiaérien naval (`naval_sam_missile`)  
Torpille lourde (533 mm) (`torpedo`) · Roquette anti-sous-marine (`asw_rocket`) · Bombe guidée laser / GPS (`guided_bomb`)

### Véhicules terrestres (59)

Clé à molette (`wrench`) · Moteur diesel (`vehicle_engine`) · Turbine à gaz (`gas_turbine`) · Train de chenilles (`track_set`) · Train de roues (`wheel_set`) · Tube de canon (`cannon_barrel`) · Affût d'arme de bord (`autocannon_mount`) · Module de conduite de tir (`fire_control_module`)  
Module lance-missiles (`launcher_module`) · Cyber Roadster EV (`cyber_roadster_ev`) · Stealth Hyper EV (`stealth_hyper_ev`) · Prototype LMDh EV (`lmdh_proto_ev`) · Rosso GT3 V8 (`rosso_gt3_v8`) · Toro SV V12 (`toro_sv_v12`) · Aero Spider V8 (`aero_spider_v8`) · Clé de supercar (`supercar_keyfob`)  
Ticket de train Mesa (`mesa_train_ticket`) · UAZ-469 (`uaz_469`) · GAZ-2975 Tigr (`tigr`) · KamAZ-4310 (`kamaz`) · BRDM-2 (`brdm_2`) · BTR-80 (`btr_80`) · BMP-2 (`bmp_2`) · BM-21 Grad (`bm_21_grad`)  
ZSU-23-4 Shilka (`zsu_23_4`) · T-90M Proryv (`t_90m`) · T-80BVM (`t_80bvm`) · T-14 Armata (`t_14_armata`) · BMPT Terminator (`bmpt_terminator`) · 2S25 Sprut-SD (`sprut_sd`) · HMMWV Humvee M1151 (`humvee`) · Oshkosh M-ATV (`m_atv`)  
M939 (`m939`) · M1126 Stryker (`stryker`) · M113 (`m113`) · M2A3 Bradley (`m2a3_bradley`) · M1A2 Abrams (`m1a2_abrams`) · M142 HIMARS (`m142_himars`) · M1097 Avenger (`avenger`) · S-400 Triumf (`s_400`)  
S-500 Prometey (`s_500`) · 9K720 Iskander (`iskander`) · Tuyau en fer (`iron_pipe`) · Bidon de carburant (`jerrycan`) · Quad (`quad`) · Voiture de police (`police_car`) · Jeep militaire (`jeep`) · Camion blindé (`armored_truck`)  
Berline (`sedan`) · Taxi (`taxi`) · Bus urbain (`bus`) · FPT — Fourgon pompe-tonne (`fire_engine`) · EPA — Échelle pivotante 30 m (`ladder_truck`) · VSAV — Secours aux victimes (`vsav`) · Berline électrique (`ev_sedan`) · Tracteur (`tractor`)  
Chariot élévateur (`forklift_truck`) · Citadine électrique (`ev_city`) · Ambulance (`ambulance`)

### Aviation et espace (75)

Ensemble rotor (`rotor_assembly`) · Borne d'oxygène et de recharge (`eva_station`) · Drapeau lunaire (US) (`lunar_flag_us`) · Drapeau lunaire (URSS) (`lunar_flag_urss`) · Balise radio d'alunissage (`lunar_beacon`) · Échantillon d'hélium-3 (`helium3_sample`) · Foreuse de prélèvement (`lunar_drill`) · Fusée lunaire Hélios-V (US) (`lunar_rocket_us`)  
Fusée lunaire Selen-M (URSS) (`lunar_rocket_urss`) · Cellule de carburant (`rocket_fuel_cell`) · Treillis de tour de lancement (`launch_truss`) · Caillebotis industriel (`launch_grating`) · Pince de maintien (`launch_clamp`) · Conduite cryogénique (`cryo_pipe`) · Cuve sphérique cryogénique (`cryo_sphere`) · Calculateurs de trajectoire (`trajectory_computer`)  
Schémas de propulsion (`propulsion_schematics`) · Poutres d'acier lourd (`steel_beam`) · Vérins hydrauliques (`hydraulic_jack`) · Câbles haute résistance (`steel_cable`) · Transformateurs (`power_transformer`) · Générateurs marins (`marine_generator`) · Modules d'ascenseur (`elevator_module`) · Tuyaux haute pression (`pressure_pipe`)  
Antennes de télémétrie (`telemetry_antenna`) · Alliages réfractaires (`refractory_alloy`) · Fûts de RP-1 raffiné (`rp1_drum`) · Compresseurs cryogéniques (`cryo_compressor`) · Semences et boutures (`seed_crate`) · Eau potable (`clean_water`) · Isotopes rares (`rare_isotope`) · Microprocesseurs durcis (`hardened_chip`)  
Pièces de foreuse He-3 (`he3_drill_part`) · Balise topographique 3D (`survey_beacon`) · Ballon-sonde météo (`weather_balloon`) · Mi-24 Hind (`mi_24`) · UH-60 Black Hawk (`uh_60_black_hawk`) · AH-64E Apache (`ah_64e_apache`) · Boeing B-29 Superfortress (`b29_superfortress`) · Iliouchine Il-2 Sturmovik (`il2_sturmovik`)  
Lavotchkine La-7 (`la7`) · Mikoyan-Gourevitch MiG-15bis (`mig15`) · Tupolev Tu-95 Bear (`tu95_bear`) · Mikoyan-Gourevitch MiG-21bis (`mig21`) · Mikoyan-Gourevitch MiG-25 Foxbat (`mig25`) · Soukhoï Su-25 Frogfoot (`su25`) · Mikoyan MiG-29 Fulcrum (`mig29`) · Soukhoï Su-34 Fullback (`su34`)  
Soukhoï Su-57 Felon (`su57`) · North American P-51D Mustang (`p51_mustang`) · North American F-86 Sabre (`f86_sabre`) · McDonnell Douglas F-4E Phantom II (`f4_phantom`) · Lockheed C-130 Hercules (`c130_hercules`) · Fairchild A-10 Thunderbolt II (`a10_thunderbolt`) · Lockheed F-117 Nighthawk (`f117_nighthawk`) · McDonnell Douglas F-15E Strike Eagle (`f15e_strike_eagle`)  
General Dynamics F-16C Fighting Falcon (`f16_falcon`) · Northrop B-2 Spirit (`b2_spirit`) · Lockheed Martin F-22 Raptor (`f22_raptor`) · Avion léger biplace civil (`light_civil_plane`) · Avion de ligne régional (`regional_airliner`) · Moteur d'avion en étoile (`aircraft_engine`) · Cockpit pressurisé (`pressurized_cockpit`) · Turboréacteur (`jet_engine`)  
Suite avionique (`avionics_suite`) · Panneau absorbant radar (`radar_absorbent_panel`) · Télécommande tactique de drone (`drone_controller`) · Micro-drone « Black Hornet » (`black_hornet`) · Drone kamikaze FPV « Frelon » (`fpv_frelon`) · Drone bombardier « Mavic Tactique » (`mavic_tactique`) · Drone d'assaut « Wasp-MG » (`wasp_mg`) · Drone lourd « Reaper-X » (`reaper_x`)  
Hélices silencieuses en carbone (`silent_rotors`) · Batterie haute capacité LiPo-Titan (`high_cap_battery`) · Module cargo (soute 9 cases) (`cargo_module`)

### Naval et grues (29)

Bouée (`buoy`) · Bollard et cordage (`bollard_rope`) · Filet de pêche (`fishing_net`) · Gouvernail décoratif (`ship_wheel`) · Bouée échouée (`beached_buoy`) · Croiseur lance-missiles Kirov (projet 1144) (`kirov_cruiser`) · Frégate Amiral Gorshkov (projet 22350) (`admiral_gorshkov`) · Croiseur Slava (projet 1164) (`slava_cruiser`)  
Destroyer Oudaloï (projet 1155) (`udaloy_destroyer`) · Corvette Bouïan-M (projet 21631) (`buyan_corvette`) · Destroyer Arleigh Burke (DDG-51) (`arleigh_burke`) · Croiseur Ticonderoga (CG-47) (`ticonderoga_cruiser`) · Destroyer furtif Zumwalt (DDG-1000) (`zumwalt_destroyer`) · Sous-marin Ohio (SSGN) (`ohio_submarine`) · Sous-marin Virginia (SSN) (`virginia_submarine`) · Semi-rigide des mercenaires (RHIB) (`mercenary_rhib`)  
Intercepteur Viper-Craft (`mercenary_interceptor_boat`) · Drone naval explosif (USV) (`mercenary_explosive_usv`) · Porte-avions USS Gerald R. Ford (CVN-78) (`uss_gerald_r_ford`) · Porte-avions Amiral Kouznetsov (projet 1143.5) (`admiral_kuznetsov`) · Section de coque (`ship_hull_section`) · Antenne sonar (`sonar_array`) · Réacteur nucléaire naval (`naval_reactor`) · Palette de fret (`cargo_pallet`)  
Conteneur 20 pieds (`cargo_container_20`) · Conteneur 40 pieds (`cargo_container_40`) · Portique porte-conteneurs (`port_gantry`) · Pont roulant de hangar (`bridge_crane`) · Grue Offshore Hydraulique (`item_offshore_crane`)

### Laboratoire et objets 3D (805)

Feu tricolore (`traffic_light`) · Transformateur haute tension (`high_voltage_transformer`) · Sac de couchage (`sleeping_bag`) · Casier de police (`police_locker`) · Porte de cellule coulissante (`sliding_jail_door`) · Lit de cellule (`prison_bunk_bed`) · Lit superposé militaire (US) (`military_bunk_bed_us`) · Lit superposé militaire (URSS) (`military_bunk_bed_soviet`)  
Casier de dortoir (`barracks_locker`) · Terminal des plans (`plans_terminal`) · Terminal de sécurité (`keycard_terminal`) · Antenne radar tournante (`rotating_radar`) · Sanitaire de cellule (inox) (`prison_toilet_sink`) · Banc métallique (`prison_bench`) · Pupitre d'ouverture des cellules (`cell_control_panel`) · Moniteur de surveillance (`surveillance_monitor`)  
Caisse enregistreuse (`cash_register`) · Haut-parleur d'ambiance (`ambient_speaker`) · Enseigne néon (rose) (`neon_sign`) · Enseigne néon (cyan) (`neon_sign_cyan`) · Écran géant (`giant_screen`) · Bouche d'égout fumante (`steam_vent`) · Jet de fontaine (`fountain_spout`) · Climatiseur (`ac_unit`)  
Horloge murale (`wall_clock`) · Cône de signalisation (`traffic_cone`) · Carrousel à bagages (`baggage_carousel`) · Comptoir d'enregistrement (`check_in_desk`) · Scanner à rayons X (`xray_scanner`) · Chariot à bagages (`baggage_cart`) · Panneau des vols (`flight_board`) · Comptoir d'embarquement (`boarding_gate_desk`)  
Pile de valises (`suitcase_pile`) · Feux d'approche de piste (`runway_light`) · Brancard (`hospital_stretcher`) · Pied à perfusion (`iv_stand`) · Moniteur cardiaque (`heart_monitor`) · Armoire à pharmacie (`medical_cabinet`) · Fauteuil roulant (`wheelchair`) · Scialytique (`surgical_light`)  
Rideau d'hôpital (`hospital_curtain`) · Signal ferroviaire (`rail_signal`) · Distributeur de billets de train (`ticket_machine`) · Portillon de métro (`metro_turnstile`) · Néon de tunnel (`tunnel_light`) · Panneau de sortie de secours (`exit_sign`) · Ventilateur de tunnel (`vent_fan`) · Groupe électrogène de secours (`emergency_generator`)  
Armoire électrique (`electrical_cabinet`) · Canapé (`sofa`) · Fauteuil club (`armchair`) · Table basse (`coffee_table`) · Table à manger (`dining_table`) · Télévision et meuble TV (`tv_set`) · Bibliothèque (`bookshelf`) · Cheminée (`fireplace`)  
Lampadaire d'intérieur (`standing_lamp`) · Ficus en pot (`floor_plant`) · Cactus en pot (`potted_cactus`) · Tapis rond (`round_rug`) · Aquarium (`aquarium`) · Piano droit (`upright_piano`) · Tableau (`wall_painting`) · Miroir (`wall_mirror`)  
Cuisinière (`kitchen_stove`) · Réfrigérateur (`fridge`) · Évier de cuisine (`kitchen_sink`) · Plan de travail (`kitchen_counter`) · Four à micro-ondes (`microwave`) · Baignoire (`bathtub`) · Cabine de douche (`shower_cabin`) · Toilettes (`toilet`)  
Lavabo (`bathroom_sink`) · Lave-linge (`washing_machine`) · Armoire (`wardrobe`) · Commode (`dresser`) · Table de chevet (`nightstand`) · Lampe de chevet (`bedside_lamp`) · Rayon de supermarché (`supermarket_shelf`) · Caddie (`shopping_cart`)  
Étal de marché (`market_stall`) · Vitrine réfrigérée (`display_case`) · Machine à café (`coffee_machine`) · Comptoir de bar (`bar_counter`) · Table de restaurant (`restaurant_table`) · Congélateur coffre (`freezer_chest`) · Mannequin de vitrine (`shop_mannequin`) · Ardoise de menu (`menu_board`)  
Boîte aux lettres (`mailbox`) · Cabine téléphonique (`phone_booth`) · Balançoire (`swing`) · Toboggan (`slide`) · Barbecue (`bbq_grill`) · Parasol (`patio_umbrella`) · Nain de jardin (`garden_gnome`) · Statue de parc (`statue`)  
Table de pique-nique (`picnic_table`) · Parterre de fleurs (`flower_bed`) · Bain d'oiseaux (`bird_bath`) · Rack à vélos (`bike_rack`) · Kiosque à journaux (`newspaper_stand`) · Distributeur de billets (`atm_machine`) · Bureau (`office_desk`) · Ordinateur (`computer_monitor`)  
Imprimante (`printer`) · Photocopieuse (`copier`) · Classeur métallique (`filing_cabinet`) · Chaise de bureau (`office_chair`) · Tableau noir (`blackboard`) · Pupitre (`school_desk`) · Casier scolaire (`school_locker`) · Vidéoprojecteur (`projector`)  
Globe terrestre (`globe`) · Tableau blanc (`whiteboard`) · Palette de bois (`wooden_pallet`) · Pile de caisses (`crate_stack`) · Fûts d'huile (`oil_barrels`) · Établi d'atelier (`industrial_workbench`) · Pupitre de commande (`control_panel`) · Caisse à outils (`toolbox`)  
Barrière de chantier (`construction_barrier`) · Bétonnière (`cement_mixer`) · Tapis roulant industriel (`conveyor_belt`) · Tuyauterie (`pipe_run`) · Cuve de stockage (`storage_tank`) · Pile de caisses de munitions (`ammo_crate_stack`) · Poste radio militaire (`radio_set`) · Table d'état-major (`field_table`)  
Lit de camp (`army_cot`) · Projecteur de chantier (`floodlight`) · Armoire à armes (`weapon_locker`) · Bureau de garde (`guard_desk`) · Table d'interrogatoire (`interrogation_table`) · Panneau de cartes (`map_board`) · Comptoir de diner et tabourets (`diner_counter`) · Juke-box (`jukebox`)  
Enseigne de motel (`motel_sign`) · Pompe à essence rétro (`retro_gas_pump`) · Mât et drapeau américain (`us_flagpole`) · Distributeur de journaux (`news_vending_box`) · Affiche de propagande (`propaganda_poster`) · Monument à l'étoile rouge (`red_star_monument`) · Samovar (`samovar`) · Poêle en faïence (`tile_stove`)  
Citerne à kvas (`kvas_tank`) · Haut-parleur de rue (`street_loudspeaker`) · Lanterne marocaine (`moroccan_lantern`) · Narguilé (`hookah`) · Jarres d'argile (`clay_jars`) · Divan bas à coussins (`low_divan`) · Tapis berbère mural (`berber_rug_wall`) · Étal d'épices (`spice_stall`)  
Portes battantes de saloon (`saloon_doors`) · Abreuvoir (`water_trough`) · Avis de recherche « Wanted » (`wanted_poster`) · Poste de télégraphe (`telegraph_desk`) · Roue de chariot (`wagon_wheel`) · Pompe à eau de ranch (`ranch_pump`) · Mât de drapeau de base (`base_flag_mast`) · Poste de contrôle d'accès (`checkpoint_booth`)  
Radar rotatif (`radar_dish`) · Herse anti-véhicules (`tank_trap`) · Table de mess et plateaux (`mess_table`) · Panneau d'affichage des missions (`mission_board`) · Étoile rouge murale (`red_star_wall`) · Carte de situation éclairée (`situation_map`) · Téléphone à manivelle (`crank_telephone`) · Ventilateur de bunker (`bunker_blower`)  
Lit de fer (`iron_bed`) · Coffre-fort mural (`wall_safe`) · Caméra de surveillance rotative (`security_camera`) · Comptoir d'accueil blindé (`armored_reception`) · Casiers de preuves (`evidence_lockers`) · Tableau des personnes recherchées (`most_wanted_board`) · Poste radio de police (`police_radio_desk`) · Gyrophare de toit (`roof_beacon`)  
Feu de camp avec marmite (`campfire_pot`) · Tente de camp (`camp_tent`) · Hamac (`hammock`) · Réchaud à gaz (`gas_stove`) · Traîneau à chiens (`dog_sled`) · Jerricans empilés (`jerrycan_stack`) · Table de comptage de billets (`cash_counting_table`) · Alambic de laboratoire (`still_alembic`)  
Malles de billets (`money_trunks`) · Bar de villa avec bouteilles (`villa_bar`) · Tête de taureau en trophée (`bull_head_trophy`) · Lustre lumineux (`chandelier`) · Graffiti mural (`graffiti_wall`) · Baril de feu (`burning_barrel`) · Canapé abandonné (`abandoned_couch`) · Caddie renversé (`overturned_cart`)  
Fil à linge (`clothesline`) · Pneus empilés (`tire_stack`) · Bannière de faction murale (`faction_banner`) · Antenne radio de fortune (`improvised_antenna`) · Table de cartes rebelles (`rebel_map_table`) · Drapeau déchiré (`torn_flag`) · Tonneau de poudre (`powder_keg`) · Torchère (`gas_flare`)  
Wagonnet de mine (`mine_cart`) · Pompe à balancier (`pumpjack`) · Grande vanne (`giant_valve`) · Casier de mineur avec casque (`miner_locker`) · Tuyaux de forage (`drill_pipe`) · Lampe de phare (`lighthouse_lamp`) · Transat (`deck_chair`) · Râtelier de planches de surf (`surfboard_rack`)  
Filet de volley (`volleyball_net`) · Canoë (`canoe`) · Pédalo (`pedalo`) · Tente igloo (`igloo_tent`) · Hamac de plage (`beach_hammock`) · Trône (`throne`) · Brasero (`brazier`) · Statue de dragon (`dragon_statue`)  
Coffre au trésor décoratif (`treasure_chest_deco`) · Porte-bannières de faction (`banner_stand`) · Pilier runique lumineux (`rune_pillar`) · Lustre de salle du trône (`throne_chandelier`) · Guirlandes lumineuses (`string_lights`) · Sapin de Noël (`christmas_tree`) · Citrouille d'Halloween (`jack_o_lantern`) · Boule à facettes (`disco_ball`)  
Borne d'arcade (`arcade_cabinet`) · Baby-foot (`foosball_table`) · Table de billard (`billiard_table`) · Grand bureau du général (`general_desk`) · Portrait du dirigeant (`leader_portrait`) · Drapeau soviétique à franges (`soviet_flag_fringed`) · Table de maquettes tactiques (`model_table`) · Télescripteur (`teleprinter`)  
Coffre à codes (`code_safe`) · Armoire d'archives (`archive_cabinet`) · Machine à écrire (`typewriter`) · Encrier et tampon (`inkwell_stamp`) · Courrier pneumatique (`pneumatic_mail`) · Horloge murale à cadran (`russian_wall_clock`) · Tableau des effectifs (`staffing_board`) · Buste du dirigeant (`leader_bust`)  
Statue de l'ouvrier et du soldat (`worker_soldier_statue`) · Banderole de slogan (`slogan_banner`) · Coin rouge (`red_corner`) · Vitrine de médailles (`medal_case`) · Panneau « Gloire à l'armée rouge » (`glory_panel`) · Radio à lampes (`tube_radio`) · Enregistreur à bandes (`tape_recorder`) · Standard téléphonique à fiches (`switchboard`)  
Table d'écoute (`listening_table`) · Carte des fréquences (`frequency_map`) · Brouilleur de fréquences (`signal_jammer`) · Grande marmite (`big_cauldron`) · Louches et plateaux (`ladle_rack`) · Étagère de conserves (`canned_goods_shelf`) · Fût de choux (`cabbage_barrel`) · Table de réfectoire (`mess_hall_table`)  
Affiche de rationnement (`ration_poster`) · Armoire de paquetage (`soldier_locker`) · Bottes alignées (`boots_row`) · Patère à chapkas (`ushanka_rack`) · Valise de soldat (`soldier_suitcase`) · Tableau de service (`duty_roster_board`) · Miroir de caserne (`barracks_mirror`) · Poêle de banya (`banya_stove`)  
Seau et louche de sauna (`bucket_ladle`) · Lampe à ultraviolets (`uv_lamp`) · Bocaux médicaux (`medical_jars`) · Table de soins (`treatment_table`) · Armoire à pharmacie soviétique (`soviet_med_cabinet`) · Table d'échecs (`chess_table`) · Table de dominos (`domino_table`) · Balalaïka sur support (`balalaika_stand`)  
Accordéon (`accordion`) · Table de cartes (`card_game_table`) · Coin thé et vodka (`tea_vodka_corner`) · Râtelier de fusils (`rifle_rack`) · Caisses de grenades (`grenade_crates`) · Établi de réparation d'armes (`repair_bench`) · Sacs de munitions (`ammo_sacks`) · Bidon d'huile (`oil_drum`)  
Mannequin de tir (`shooting_dummy`) · Moteur sur support (`engine_block_stand`) · Chenille de char en réparation (`tank_track_repair`) · Palan à chaîne (`chain_hoist`) · Fosse de visite (`inspection_pit`) · Pile de pneus d'Oural (`ural_tire_pile`) · Pompe à carburant soviétique (`soviet_fuel_pump`) · Maquette de fusée (`rocket_model`)  
Console de lancement (`launch_console`) · Double clé de lancement (`dual_launch_keys`) · Trappe de silo (`silo_hatch_deco`) · Panneau radiation (`radiation_sign`) · Compteur Geiger (`geiger_bench`) · Nid de mitrailleuse (`mg_nest`) · Projecteur de DCA (`aa_searchlight`) · Porte blindée de bunker (`armored_hatch_door`)  
Périscope (`periscope`) · Barrière de poste de garde (`guard_checkpoint_bar`) · Poste de sentinelle (`sentry_post`) · Panneau « СТОП » en cyrillique (`cyrillic_stop_sign`) · Panneau « ВЫХОД » (sortie) (`cyrillic_exit_sign`) · Panneau « ОПАСНО » (danger) (`cyrillic_danger_sign`) · Gyrophare d'alarme rouge (`alarm_beacon`) · Sirène murale (`wall_siren`)  
Lampe de bunker grillagée (`caged_bunker_lamp`) · Tuyaux de vapeur (`steam_pipes`) · Caisses défoncées (`broken_crates`) · Drapeau soviétique troué (`torn_soviet_flag`) · Impacts de balles (`bullet_holes_wall`) · Carcasse de véhicule (`wrecked_car_shell`) · Mannequin criblé (`shot_up_dummy`) · Châlit de baraquement (`barracks_bunk_frame`)  
Tour de garde avec projecteur (`guard_tower_light`) · Cloche d'appel (`call_bell`) · Bureau des dossiers (`file_stamp_desk`) · Tabouret de punition (`punishment_stool`) · Écriteau de règlement (`rules_sign`) · Bureau du colonel (`colonel_desk`) · Portrait du président (`president_portrait`) · Drapeaux de bureau (`desk_flag_set`)  
Globe terrestre sur pied (`standing_globe`) · Téléphone rouge (`red_hotline_phone`) · Valise nucléaire (`nuclear_football`) · Podium de briefing (`briefing_podium`) · Rangée de chaises pliantes (`folding_chair_row`) · Écran de projection (`projector_screen`) · Percolateur à café (`coffee_urn`) · Corbeilles de courrier (`admin_inbox_tray`)  
Tableau calendrier (`wall_calendar_board`) · Aigle doré (`golden_eagle`) · Drapeau plié sous vitrine (`folded_flag_case`) · Mur de photos (`photo_wall`) · Vitrine de la Purple Heart (`purple_heart_case`) · Plaque commémorative (`memorial_plaque`) · Buste de président (`president_bust`) · Rack de serveurs (`server_rack`)  
Écran tactique (`tactical_screen`) · Téléphone satellite (`satellite_phone`) · Console radio (`radio_console_us`) · Casque et micro de poste (`headset_mic_desk`) · Mât d'antenne de campagne (`field_antenna_mast`) · Grill à burgers (`burger_grill`) · Distributeur de snacks (`snack_vending_us`) · Étagère du PX (`px_shelf`)  
Frigo à boissons (`drink_fridge`) · Stand de hot-dogs (`hotdog_stand`) · Comptoir de service de la cafétéria (`cafeteria_tray_line`) · Coffre de caserne (`footlocker_us`) · Sac de marin (`sea_bag`) · Bottes de combat (`combat_boots_pair`) · Mini-frigo (`mini_fridge`) · Ventilateur de bureau (`desk_fan`)  
Radio de chevet (`bedside_radio_us`) · Banc de musculation (`weight_bench`) · Râtelier d'haltères (`dumbbell_rack`) · Tapis de course (`treadmill`) · Punching-ball (`punching_bag`) · Barre de traction (`pullup_bar`) · Tapis de sol (`exercise_mat`) · Table de ping-pong (`ping_pong_table`)  
Jeu de fléchettes (`dartboard`) · Panier de basket (`basketball_hoop`) · Table de poker (`poker_table`) · Barbecue de camp (`camp_bbq`) · Écran de cinéma en plein air (`outdoor_movie_screen`) · Râtelier de M4 (`m4_rack`) · Caisses de munitions US (`ammo_crates_us`) · Établi d'armurier (`armorer_bench`)  
Mannequin de tir US (`target_dummy_us`) · Casiers d'équipement (`gear_lockers`) · Bidons d'huile empilés (`oil_can_stack`) · Escabeau d'avion (`aircraft_boarding_ladder`) · Support de casque de pilote (`pilot_helmet_stand`) · Parachute plié (`folded_parachute`) · Fûts de carburant JP-8 (`jp8_fuel_drums`) · Tableau de maintenance (`maintenance_board`)  
Console de lancement US (`us_launch_console`) · Poste à double clé (`dual_key_station`) · Trappe de silo à missile (`missile_silo_hatch`) · Table des plans d'opération (`op_plans_table`) · Mannequin tactique (`tactical_mannequin`) · Support de gilets pare-balles (`body_armor_rack`) · Poste de garde (`guard_post_us`) · Herse routière (`spike_barrier`)  
Mirador de surveillance (`watchtower_post`) · Filet de camouflage (`camo_net`) · Projecteur de base (`base_floodlight`) · Porte blindée américaine (`blast_door_us`) · Panneau « Restricted Area » (`restricted_area_sign`) · Panneau « No Smoking » (`no_smoking_sign`) · Numéro de bâtiment (`building_number_sign`) · Limitation de vitesse (`speed_limit_sign`)  
Panneau de directions (`direction_arrows_sign`) · Gyrophare d'alarme (`alarm_light_us`) · Tente de campagne US (`field_tent_us`) · Feu de camp américain (`campfire_us`) · Glacière (`cooler_box`) · Lit pliant (`folding_cot`) · Table de campagne (`field_table_us`) · Groupe électrogène de chantier (`site_generator`)  
Enseigne de barbier (`barber_pole`) · Enseigne de cinéma (`cinema_marquee`) · Chariot de glaces (`ice_cream_cart`) · Petite église (`little_church`) · Arrêt de bus scolaire (`school_bus_stop`) · Boîte postale américaine (`post_box_us`) · Guirlande aux couleurs US (`usa_bunting`) · Banderole du 4 juillet (`fourth_july_banner`)  
Maïs de Thanksgiving (`thanksgiving_corn`) · Tas de citrouilles (`pumpkin_stack`) · Feux d'artifice (`firework_display`) · Couronne de Noël (`christmas_wreath`) · Table basse en cuivre (`low_brass_table`) · Coffre de mariage (`wedding_chest`) · Panneau de zellige (`zellige_panel`) · Niche en arc (`arched_niche`)  
Pile de poufs (`pouf_stack`) · Support de jarres d'eau (`water_jug_stand`) · Réchaud à tajine (`tagine_stove`) · Four à pain en argile (`clay_bread_oven`) · Jarres d'huile d'olive (`olive_oil_jars`) · Bassin de hammam (`hammam_basin`) · Banc de vapeur (`steam_bench`) · Presse à argan (`argan_press`)  
Trône du cheikh (`sheikh_throne`) · Divan de soie et d'or (`silk_gold_divan`) · Fontaine du palais (`palace_fountain`) · Arcade dorée (`gilded_arch`) · Lustre ciselé (`ornate_chandelier`) · Coffre du sultan (`sultan_coffer`) · Mihrab (`mihrab`) · Minbar (`minbar`)  
Lutrin à Coran (`quran_stand`) · Lampe à huile suspendue (`hanging_oil_lamp`) · Fontaine d'ablutions (`ablution_fountain`) · Cadran solaire sur stèle (`sundial_stele`) · Cônes d'épices (`spice_cones`) · Balance de marchand (`merchant_scales`) · Étal de tapis suspendus (`hung_rugs_stall`) · Pile de poteries (`pottery_stack`)  
Chariot du vendeur de thé (`tea_seller_cart`) · Rouleaux d'étoffes (`fabric_bolts`) · Forge de forgeron (`blacksmith_forge`) · Tour de potier (`potter_wheel`) · Métier à tisser (`weaving_loom`) · Cuve de tanneur (`tannery_vat`) · Cuves de teinturier (`dye_vats`) · Établi de bijoutier (`jeweler_bench`)  
Puits à balancier (`shaduf_well`) · Séchoir à dattes (`date_drying_rack`) · Noria (`noria_wheel`) · Dromadaire (`camel_standing`) · Canal d'irrigation (`irrigation_channel`) · Tas de sacs de grain (`grain_sack_pile`) · Tente bédouine (`bedouin_tent`) · Selle de dromadaire sur support (`camel_saddle_stand`)  
Support d'outres (`waterskin_rack`) · Ballots de cargaison (`cargo_bales`) · Foyer nomade (`nomad_fire`) · Poteau de caravane (`caravan_signpost`) · Râtelier d'AK du désert (`desert_rifle_rack`) · Caisses de la milice (`militia_crates`) · Drapeau de la milice (`militia_flag`) · Support de lance-roquettes (`rpg_rack`)  
Mannequin de tir du désert (`desert_target_dummy`) · Guérite de contrôle du désert (`checkpoint_booth_d`) · Tour de guet en adobe (`adobe_watchtower`) · Projecteur de mirador (`desert_floodlight`) · Caisses du trafiquant (`smuggler_crates`) · Trappe de cache (`false_floor_hatch`) · Balance de précision (`precision_scale`) · Bureau du trafiquant (`smuggler_desk`)  
Jerricans cachés (`hidden_jerrycans`) · Valise de billets (`cash_suitcase_d`) · Crépi criblé d'impacts (`bullet_pocked_stucco`) · Pick-up calciné (`wrecked_pickup`) · Dune de sable accumulée (`sand_drift`) · Drapeau de milice déchiré (`torn_militia_flag`) · Tas de gravats (`rubble_pile_d`) · Enseigne de boutique en arabe (`arabic_shop_sign`)  
Plaque de calligraphie (`calligraphy_plate`) · Bannière du souk (`souk_banner`) · Plaque de rue en zellige (`street_name_tile`) · Stèle de pierre gravée (`stone_stele`) · Enseigne d'hôtel du désert (`hotel_sign_d`) · Oud sur support (`oud_stand`) · Darboukas (`darbouka_drums`) · Guirlande de lampions (`festival_lantern_string`)  
Tapis de danse (`dance_carpet`) · Grand tambour de fête (`festival_drum`) · Feux d'artifice de fête (`festival_fireworks`) · Plateau de thé (`tea_tray`) · Table de backgammon (`backgammon_table`) · Jeu de dames (`dama_board`) · Réchaud à bouilloire (`kettle_stove`) · Cafetière dallah (`dallah_coffee_pot`)  
Coussins de jeu (`game_cushion_set`) · Étagère d'herboriste (`herbalist_shelf`) · Bocaux d'herbes (`herb_jars`) · Mur de talismans (`talisman_wall`) · Brûle-encens (`incense_burner`) · Lit du dispensaire (`dispensary_cot`) · Armoire à remèdes (`remedy_cabinet`) · Sablier du devin (`sundial_hourglass`)  
Bureau du narco-patron (`patron_desk`) · Fauteuil de patron (`boss_leather_chair`) · Vitrine de pistolets dorés (`gold_pistol_case`) · Cave à cigares (`cigar_humidor`) · Portrait du patron (`patron_portrait`) · Meuble à tequila (`tequila_cabinet`) · Canapé léopard (`leopard_sofa`) · Grand lustre de cristal (`crystal_chandelier_big`)  
Tigre empaillé (`stuffed_tiger`) · Buste doré du patron (`golden_bust`) · Télé géante murale (`giant_tv_wall`) · Chariot mini-bar (`mini_bar_trolley`) · Transat de piscine (`pool_lounger`) · Enceintes de piscine (`pool_speaker_stack`) · Piñata suspendue (`pinata_hanging`) · Guirlande de fiesta (`fiesta_banner`)  
Fontaine de champagne (`champagne_fountain`) · Tabourets de bar de piscine (`pool_bar_stools`) · Autel de la Santa Muerte (`santa_muerte_altar`) · Mur d'ex-voto (`ex_voto_wall`) · Statue de saint (`saint_statue`) · Grand chandelier à cierges (`tall_candle_stand`) · Table d'offrandes (`offering_table`) · Banc de prière (`prayer_bench`)  
Cuve chimique (`chemical_vat`) · Support de fioles (`flask_rack`) · Table de conditionnement (`packing_table`) · Hotte chimique (`fume_hood`) · Fûts de produits chimiques (`chemical_drums`) · Presse à comprimés (`pill_press`) · Plants de coca (`coca_plants`) · Séchoir à feuilles (`leaf_drying_rack`)  
Serre camouflée (`camouflaged_greenhouse`) · Tuyaux d'irrigation (`irrigation_pipes_j`) · Sacs de feuilles (`leaf_sacks`) · Cuve de pressage (`press_tub`) · Compteuse de billets (`bill_counter_machine`) · Palette de dollars (`dollar_pallet`) · Bureau des comptes (`ledger_desk`) · Sacs de sport remplis de billets (`cash_duffel_bags`)  
Déchiqueteuse (`paper_shredder`) · Mur de coffres (`safe_deposit_wall`) · Balise de piste (`airstrip_beacon`) · Fûts de carburant de la jungle (`jungle_fuel_drums`) · Pile de caisses de contrebande (`contraband_crate_stack`) · Rack de moteurs hors-bord (`boat_motor_rack`) · Manche à air (`wind_sock`) · Ballot de cargaison sous filet (`cargo_net_bundle`)  
Râtelier d'AK des sicarios (`ak_wall_rack`) · Caisses de bandes de munitions (`ammo_belt_crates`) · Support de lance-roquettes du cartel (`rpg_cartel_rack`) · Gilets des sicarios (`sicario_vest_rack`) · Mannequin de tir des sicarios (`sicario_target_dummy`) · Établi de nettoyage d'armes (`gun_cleaning_bench`) · Mirador en bambou (`bamboo_watchtower`) · Projecteur de la jungle (`jungle_floodlight`)  
Chenil des chiens de garde (`guard_dog_kennel`) · Mât de vidéosurveillance (`cctv_pole`) · Nid de mitrailleuse de la jungle (`mg_nest_j`) · Cage en bambou (`bamboo_cage`) · Chaise d'interrogatoire (`interrogation_chair`) · Table de torture (`torture_table`) · Grille de fosse (`pit_grate`) · Seau de cellule (`prison_slop_bucket`)  
Fosse à pieux (`spike_pit`) · Fil piégé (`tripwire_trap`) · Cabane de camouflage (`camo_hide_hut`) · Filet de chasse (`hunting_net_trap`) · Piège à mâchoires (`foot_trap`) · Section de tranchée (`trench_section`) · Rangée de hamacs superposés (`hammock_bunk_row`) · Cuisine de campagne de la jungle (`jungle_field_kitchen`)  
Poste radio du cartel (`cartel_radio_set`) · Tente de jungle (`jungle_tent`) · Feu de camp du cartel (`cartel_campfire`) · Cache de ravitaillement (`supply_cache`) · Fougère géante (`giant_fern`) · Lianes pendantes (`hanging_vines`) · Ruche sauvage dans un tronc (`wild_beehive_log`) · Perchoir à perroquet (`parrot_perch`)  
Orchidées sauvages (`orchid_cluster`) · Statue envahie par la végétation (`overgrown_statue`) · Mur tagué du cartel (`cartel_tag_wall`) · Panneau « Propiedad privada » (`private_property_sign`) · Bannière du cartel (`cartel_banner_j`) · Affiches de récompense (`reward_posters`) · Panneau à tête de mort (`skull_warning_sign`) · Poteau de sentier (`jungle_trail_sign`)  
Guitare sur support (`guitar_stand_c`) · Accordéon norteño (`norteno_accordion`) · Juke-box néon (`neon_jukebox`) · Table de dominos (`cartel_domino_table`) · Bar à tequila (`tequila_bar_c`) · Hamac de détente (`hammock_lounge`) · Tronc creux (`hollow_log`) · Champignons géants (`giant_mushrooms`)  
Souche moussue (`mossy_stump`) · Branches tombées (`fallen_branches`) · Touffe de fougères (`forest_fern_patch`) · Pile de bûches (`log_pile_stack`) · Cairn de pierres (`stone_cairn`) · Bloc erratique (`erratic_boulder`) · Amas de cristaux (`crystal_cluster`) · Éboulis (`scree_pile`)  
Petite arche rocheuse (`rock_arch_small`) · Aiguille de roche (`mountain_spire`) · Squelette dans les dunes (`dune_skeleton`) · Cactus saguaro (`saguaro_cactus`) · Boule de broussaille (`tumbleweed`) · Crâne blanchi (`bleached_skull`) · Dune ridée par le vent (`wind_rippled_dune`) · Puits de caravane isolé (`wild_caravan_well`)  
Nénuphars géants (`giant_lily_pads`) · Racines de palétuvier (`mangrove_roots`) · Souche à champignons de marais (`swamp_fungus_stump`) · Fleur géante de la jungle (`giant_jungle_flower`) · Fosse de boue (`mud_pit`) · Petite hutte sur pilotis (`stilt_hut_small`) · Ponton en bois (`wooden_jetty`) · Barque amarrée (`moored_rowboat`)  
Filet de pêche qui sèche (`drying_fishing_net`) · Touffe de roseaux (`reed_clump`) · Petit moulin à eau (`small_water_mill`) · Pas de géant (`stepping_stones`) · Tas de coquillages (`shell_pile`) · Tas de bois flotté (`driftwood_pile`) · Rochers à crabes (`beach_crab_rocks`) · Tas d'algues (`seaweed_heap`)  
Château de sable (`sandcastle`) · Bonhomme de neige (`roadside_snowman`) · Stalagmites de glace (`ice_stalagmites`) · Petit igloo (`snow_igloo_small`) · Geyser gelé (`frozen_geyser`) · Traces de pas dans la neige (`snow_footprints`) · Grappe de glaçons (`icicle_cluster`) · Cratère de météorite (`meteorite_crater`)  
Fulgurite de foudre (`fulgurite_glass`) · Aire d'aigle (`eagle_aerie`) · Tipi des plaines (`plains_tipi`) · Mât à banderoles (`wind_banner_pole`) · Pluviomètre sur piquet (`rain_gauge_post`) · Terrier (`burrow_mound`) · Nid d'oiseau au sol (`ground_bird_nest`) · Empreintes d'animaux (`animal_tracks`)  
Carcasse et ossements (`carcass_bones`) · Ruche sauvage (`bee_skep_wild`) · Toiles et cocons d'araignée (`spider_web_cocoons`) · Affût de chasseur (`hunter_blind`) · Séchoir à peaux (`pelt_drying_rack`) · Panier de baies (`berry_basket`) · Collet de chasseur (`snare_trap`) · Fumoir à poissons (`fish_smoker`)  
Paniers de champignons (`mushroom_baskets`) · Rouleaux de foin (`hay_bale_roll`) · Épouvantail de champ (`scarecrow_field`) · Auge à fourrage (`feed_trough`) · Clôture rustique (`rustic_fence_section`) · Éolienne de pompage (`wind_pump`) · Potager (`vegetable_patch`) · Tente de randonneur (`hiker_tent`)  
Foyer en cercle de pierres (`camp_fire_ring`) · Poteau de balisage (`trail_marker_post`) · Hamac entre deux arbres (`tree_hammock`) · Ancrage de pont de corde (`rope_bridge_anchor`) · Banc de refuge (`refuge_bench`) · Colonne brisée (`broken_column`) · Arc de temple envahi (`overgrown_temple_arch`) · Dalle de tombe ancienne (`old_tomb_slab`)  
Tête de statue moussue (`mossy_statue_head`) · Mur en pierre sèche (`dry_stone_wall`) · Puits en ruine (`ruined_well`) · Cercle de menhirs (`menhir_ring`) · Autel runique (`runic_altar`) · Arbre sacré et offrandes (`sacred_tree_shrine`) · Portail ancien (`ancient_portal_arch`) · Nuée de lucioles (`firefly_swarm`)  
Chaudron de sorcière en pleine nature (`witch_cauldron_wild`) · Filon de minerai (`ore_vein_rock`) · Wagonnet de mine abandonné (`mine_cart_wreck`) · Étai de mine en bois (`timber_support`) · Cristaux lumineux de grotte (`cave_glow_crystals`) · Groupe de stalagmites (`stalagmite_cluster`) · Lanterne de mineur accrochée (`miner_lantern_hook`) · Aile d'avion écrasé (`crashed_plane_wing`)  
Voiture rouillée (`rusted_car_wreck`) · Caisse de largage (`airdrop_crate`) · Parachute emmêlé (`tangled_parachute`) · Balise de détresse (`distress_beacon`) · Côtes d'épave de bateau (`shipwreck_ribs`) · Agave (`agave_plant`) · Cactus fleuri rouge (`flowering_cactus_red`) · Cactus fleuri jaune (`flowering_cactus_yellow`)  
Cactus tonneau (`barrel_cactus`) · Buisson sec (`dry_shrub`) · Plante grasse en rosette (`succulent_rosette`) · Quenouilles hautes (`cattail_tall`) · Berge de roseaux (`reed_bank`) · Populage des marais (`marsh_marigold`) · Iris d'eau (`water_iris`) · Nénuphar à fleur rose (`pink_lily_pad`)  
Nénuphar à fleur blanche (`white_lily_pad`) · Évent de source chaude (`hot_spring_vent`) · Flaque d'eau (`water_puddle`) · Console de jeu blanche à ailettes (`console_white`) · Console de jeu tour noire (`console_tower_black`) · Console portable sur son socle (`console_dock`) · Téléviseur mural éteint (`wall_tv_off`) · Téléviseur mural (informations) (`wall_tv_news`)  
Téléviseur mural (jeu vidéo) (`wall_tv_game`) · Meuble TV et barre de son (`tv_stand_soundbar`) · Poste de jeu : deux écrans et tour vitrée (`gaming_pc_desk`) · Fauteuil de jeu (`gaming_chair`) · Enceinte sans fil (`bluetooth_speaker`) · Platine vinyle et pochettes (`vinyl_player`) · Casque sur son support (`headphone_stand`) · Casque de réalité virtuelle (`vr_headset`)  
Montre de luxe dans son écrin (`luxury_watch_case`) · Montre connectée sur son chargeur (`smart_watch_dock`) · Coiffeuse et boîte à bijoux (`jewelry_box`) · Colliers sur buste de présentation (`necklace_bust`) · Lunettes et vide-poche (`sunglasses_tray`) · Téléphone en charge (`smartphone_charging`) · Console d'entrée : clés et portefeuille (`keys_wallet`) · Livres empilés et magazines (`books_magazines`)  
Réveil numérique (`digital_alarm_clock`) · Parfums et flacons (`perfume_bottles`) · Canapé d'angle gris (`corner_sofa_grey`) · Canapé d'angle bleu marine (`corner_sofa_navy`) · Canapé d'angle beige (`corner_sofa_beige`) · Table basse en verre, télécommande et mug (`glass_coffee_table`) · Tapis géométrique bleu (`geometric_rug_blue`) · Tapis géométrique terre cuite (`geometric_rug_terra`)  
Lampadaire arc (`arc_floor_lamp`) · Panier à linge (`laundry_basket`) · Chaussures près de la porte (`shoes_by_door`) · Miroir sur pied (`standing_mirror`) · Penderie coulissante entrouverte (`open_wardrobe`) · Réfrigérateur américain (`american_fridge`) · Four encastré et plaque à induction (`oven_induction`) · Grille-pain et bouilloire (`toaster_kettle`)  
Plan de travail et vaisselle (`dishes_counter`) · Chaise de salle à manger (`dining_chair`) · Vasque et miroir lumineux (`vanity_led_mirror`) · Porte-serviettes (`towel_rack`) · Douche à l'italienne vitrée (`walk_in_shower`) · Monstera en pot (`monstera_pot`) · Ficus en pot (`ficus_tree`) · Cadres photos de famille (`photo_frames`)  
Tableau abstrait (`abstract_art`) · Horloge murale design (`design_wall_clock`) · Climatiseur mural (`wall_air_conditioner`) · Armoire métallique US (`locker_us_metal`) · Armoire métallique US ouverte (`locker_us_metal_open`) · Armoire métallique soviétique (`locker_su_metal`) · Armoire métallique soviétique ouverte (`locker_su_metal_open`) · Table de chambrée (`barracks_table_set`)  
Sac à dos militaire (`military_rucksack`) · Fanion d'unité US (`unit_pennant_us`) · Fanion d'unité soviétique (`unit_pennant_su`) · Extincteur mural (`wall_extinguisher`) · Lavabos collectifs en inox (`collective_sink`) · Bureau d'officier (`officer_field_desk`) · Étagère de manuels militaires (`field_manual_shelf`) · Râtelier d'armes (`weapon_rack`)  
Râtelier à trophées (`trophy_weapon_rack`) · Cible de tir (`shooting_target`) · Petit rocher lunaire (`lunar_boulder_small`) · Rocher lunaire (`lunar_boulder_medium`) · Gros rocher lunaire (`lunar_boulder_large`) · Centrifugeuse à uranium (`uranium_centrifuge`) · Portail coulissant motorisé (`security_gate`) · Enseigne western (`western_sign`)  
Étoile de shérif (`sheriff_star`) · Croix de bois (`grave_cross`) · Stèle érodée (`headstone`) · Rocking-chair (`rocking_chair`) · Barre d'attache (`hitching_post`) · Corde de cloche (`bell_rope`) · Statue monumentale (`monument`) · Plaque commémorative (`monument_plaque`)  
Panneau de parking (`parking_sign`) · Marquage de parking (`parking_marking`) · Équipement de parking (`parking_fixture`) · Barrière levante (`parking_barrier`) · Bouton d'ascenseur (`lift_button`) · Borne de recharge standard (`ev_charger`) · Borne de recharge rapide (`ev_fast_charger`) · Paillasse de laboratoire (`block_lab_bench`)  
Paillasse à tiroirs (`block_lab_bench_drawers`) · Microscope binoculaire (`block_lab_microscope`) · Verrerie de chimie (`block_lab_glassware_set`) · Sorbonne ventilée (`block_lab_fume_hood`) · Centrifugeuse de paillasse (`block_lab_centrifuge`) · Ordinateur scientifique (`block_lab_laptop`) · Moniteur mural (`block_lab_wall_monitor`) · Commutateur d'éclairage (`block_lab_light_switch`)  
Buse de décontamination (`lab_mist_nozzle`) · Vestiaire stérile (`lab_wardrobe`) · Étagère à réactifs (`lab_reagent_shelf`) · Coffre-fort biométrique (`lab_biometric_safe`) · Baie de serveurs d'archives (`lab_server_rack`)

### Architecture et blocs (74)

Saguaro (`saguaro_stem`) · Feuilles mortes (`leaf_litter`) · Tapis d'aiguilles (`needle_litter`) · Galets (`pebbles`) · Achillée médicinale (`medicinal_herb`) · Feu de balise (`beacon_lamp`) · Suintement de pétrole (`oil_seep`) · Source d'eau potable (`water_spring`)  
Minerai de rubis (`rubis_ore`) · Minerai de rubis des abîmes (`deepslate_rubis_ore`) · Bloc de rubis (`rubis_block`) · Bouche d'incendie (`fire_hydrant`) · Extincteur (`fire_extinguisher`) · Portique détecteur de métaux (`metal_detector`) · Plafonnier urbain (`city_lamp`) · Néon urbain (`city_neon`)  
Lanterne de lampadaire (`street_lantern`) · Toile de tente (`tent_canvas`) · Escalier en toile de tente (`tent_canvas_stairs`) · Porte verrouillée (bois) (`locked_wooden_door`) · Porte verrouillée (métal) (`locked_metal_door`) · Porte blindée à carte du Général (`keycard_blast_door`) · Porte à contrôle d'accréditation (`rank_security_door`) · Angle de sacs de sable (`sandbag_corner`)  
Fil de fer barbelé (`razor_wire`) · Barricade de planches (`plank_barricade`) · Rouleau de barbelés (`barbed_coil`) · Mur de sacs de sable du désert (`desert_sandbag_wall`) · Muraille crénelée (`crenel_wall`) · Herse de porte fortifiée (`portcullis_gate`) · Barricade de madriers (`timber_barricade`) · Pan de mur fissuré (`cracked_wall_section`)  
Clôture barbelée de la jungle (`barbed_fence_j`) · Mur à chaînes (`chain_wall`) · Tour de brouillage haute sécurité (`jammer_tower_block`) · Table d'armement (`armament_table`) · Établi d'artillerie (`artillery_table`) · Établi d'assemblage (`assembly_table`) · Table de modification d'armes (`modification_table`) · Minerai de titane (`titanium_ore`)  
Minerai de titane des abîmes (`deepslate_titanium_ore`) · Régolithe fin lunaire (`lunar_regolith_dust`) · Régolithe compacté (`lunar_regolith_packed`) · Basalte des mers lunaires (`lunar_mare_basalt`) · Anorthosite des hauts plateaux (`lunar_anorthosite`) · Gisement d'hélium-3 (`lunar_helium3_regolith`) · Béton armé banché (`launch_concrete`) · Brique réfractaire (`flame_brick`)  
Porte blindée (carte bleue) (`vault_door_blue`) · Porte blindée (carte rouge) (`vault_door_red`) · Porte blindée (carte noire) (`vault_door_black`) · Minerai de plomb (`lead_ore`) · Minerai de plomb des abîmes (`deepslate_lead_ore`) · Minerai d'uranium (`uranium_ore`) · Minerai d'uranium des abîmes (`deepslate_uranium_ore`) · Citerne de kérosène (`kerosene_tank`)  
Caisse de munitions d'aviation (`aviation_ammo_crate`) · Grillage haute sécurité (`security_fence`) · Grillage haute sécurité vert (`security_fence_green`) · Barbelés concertina (`concertina_wire`) · Barrière anti-bélier STOP (`wedge_barrier`) · Portillon sécurisé à badge (`security_wicket`) · Projecteur au sol (`floor_spotlight`) · Porte sectionnelle vitrée (`sectional_door`)  
Déclencheur d'alerte 18 (`fire_alarm`) · Gyrophare de remise (`alarm_lamp`) · Sol époxy de salle blanche (`lab_epoxy_floor`) · Panneau mural stérile (`lab_wall_panel`) · Baie d'observation en aluminium (`lab_window`) · Faux plafond technique (`lab_ceiling_panel`) · Pavé LED de laboratoire (`lab_ceiling_light`) · Bouche de soufflage HEPA (`lab_hepa_vent`)  
Tuyauterie technique (`lab_pipes`) · Porte de sas hermétique (`lab_airlock_door`)

### Équipement, tenues et soins (176)

Rubis (`rubis`) · Carte d'accès Niveau 5 — Haut-Commandement (`general_access_card`) · Puce de cryptage militaire (`military_crypto_chip`) · Bidon d'uranium (`uranium_canister`) · Module de guidage inertiel & altimètre radar (`nuclear_guidance_unit`) · Noyau réflecteur de neutrons au béryllium (`nuclear_neutron_reflector`) · Lentilles explosives à implosion (`nuclear_implosion_lenses`) · Détonateur krytron & système d'armement (`nuclear_krytron_trigger`)  
Documents du laboratoire (`lab_documents`) · Plans secrets (`secret_plans`) · Fût de pétrole brut (`oil_barrel`) · Brouilleur portatif (`portable_jammer`) · Talkie-walkie de commandement (`command_radio`) · Mallette de frappe stratégique (`strategic_briefcase`) · Serre-flex (`zip_ties`) · Livre de quêtes (`quest_book`)  
Carte tactique des bases (`strategic_bases_map`) · Guitare (`acoustic_guitar`) · Bombe de peinture (`spray_can`) · Liasse de billets (`cash_bundle`) · Smartphone (`smartphone`) · Montre (`wristwatch`) · Ration militaire (`military_ration`) · Tente de camping (`camping_tent`)  
Pioche en rubis (`rubis_pickaxe`) · Hache en rubis (`rubis_axe`) · Pelle en rubis (`rubis_shovel`) · Houe en rubis (`rubis_hoe`) · Casque en rubis (`rubis_helmet`) · Plastron en rubis (`rubis_chestplate`) · Jambières en rubis (`rubis_leggings`) · Bottes en rubis (`rubis_boots`)  
Masque à gaz (`gas_mask`) · Pile tactique CR123A (`tactical_battery`) · Titane brut (`raw_titanium`) · Lingot de titane (`titanium_ingot`) · Plaque de titane (`titanium_plate`) · Préforme céramique-titane (`composite_preform`) · Composite céramique-titane (`ceramic_titanium_composite`) · Fer carburé (`carburized_iron`)  
Lingot d'acier (`steel_ingot`) · Plaque d'acier (`steel_plate`) · Fibre d'aramide (kevlar) (`kevlar_fiber`) · Plaque de kevlar (`kevlar_plate`) · Kevlar multicouche (`multilayer_kevlar`) · Casque de légionnaire romain (Galea) (`galea`) · Heaume médiéval (`great_helm`) · Casque Adrian M15 (`adrian_m15`)  
Casque Brodie Mk I (`brodie_mk1`) · Casque M1 américain (`m1_helmet`) · Stahlhelm M40 (`stahlhelm_m40`) · Casque SSh-40 soviétique (`ssh40`) · Casque PASGT (`pasgt`) · Casque Altyn / K6-3 (`altyn`) · Casque MICH 2000 / ACH (`mich_2000`) · Casque Ops-Core FAST XP (`ops_core_fast`)  
Casque exosquelette tactique « Juggernaut » (`juggernaut_helmet`) · Casque EVA (US, Projet Hélios) (`eva_helmet_us`) · Scaphandre EVA (US, Projet Hélios) (`eva_chestplate_us`) · Pantalon pressurisé EVA (US, Projet Hélios) (`eva_leggings_us`) · Surbottes lunaires (US, Projet Hélios) (`eva_boots_us`) · Casque EVA (URSS, Programme Selen) (`eva_helmet_soviet`) · Scaphandre EVA (URSS, Programme Selen) (`eva_chestplate_soviet`) · Pantalon pressurisé EVA (URSS, Programme Selen) (`eva_leggings_soviet`)  
Surbottes lunaires (URSS, Programme Selen) (`eva_boots_soviet`) · Cartouche d'O₂ de secours (`eva_o2_cartridge`) · Manuel d'armement & d'ingénierie militaire (`military_field_manual`) · Tissu Cordura / nylon balistique (`ballistic_nylon`) · Sangle tactique MOLLE (`tactical_strap`) · Plaque balistique en acier (IIIA) (`steel_ballistic_plate`) · Plaque balistique en céramique (IV) (`ceramic_ballistic_plate`) · Plaque balistique titane-netherite (IV+) (`netherite_ballistic_plate`)  
Cuirasse d'infanterie 14-18 (Sappenpanzer) (`wwi_cuirass`) · Gilet pare-éclats M12 (`m12_flak_vest`) · Gilet PASGT (`pasgt_vest`) · Gilet lourd 6B3 / 6B5 (`vest_6b3`) · Gilet tactique SWAT / GIGN (`swat_vest`) · Porte-plaques JPC 2.0 (`jpc_plate_carrier`) · Gilet lourd IOTV / Osprey Mk4 (`iotv_vest`) · Porte-plaques forces spéciales AVS (`avs_plate_carrier`)  
Armure lourde Fort Defender-2 / Zabralo (`fort_defender`) · Combinaison de démineur EOD « Juggernaut » (`eod_suit`) · Pantalon d'infanterie 14-18 (bandes molletières) (`wwi_trousers`) · Pantalon parachutiste M42 (`m42_paratrooper_pants`) · Treillis BDU camouflage Woodland (`bdu_woodland_pants`) · Pantalon d'intervention SWAT / GIGN (`swat_pants`) · Pantalon de combat Crye G3 (`crye_g3_pants`) · Pantalon tactique « Infiltrator » (`infiltrator_pants`)  
Pantalon balistique lourd « Ratnik » (`ratnik_pants`) · Pantalon à assistance exosquelettique « TALOS » (`talos_exo_pants`) · Brodequins cloutés 14-18 (`wwi_hobnail_boots`) · Rangers parachutistes « Corcoran » (`corcoran_jump_boots`) · Rangers de combat M65 / BMJA (`m65_combat_boots`) · Bottes de jungle « Panama » (`panama_jungle_boots`) · Rangers désert « Lowa Zephyr » (`lowa_zephyr_boots`) · Bottes furtives « Salomon Forces » (`salomon_forces_boots`)  
Bottes blindées anti-mines EOD (`eod_boots`) · Rangers à amortisseurs « Apex-Jump » (`apex_jump_boots`) · Carte d'accès bleue (`blue_access_card`) · Carte d'accès rouge (`red_access_card`) · Carte d'accès noire (`black_access_card`) · Bandage (`bandage`) · Trousse de premiers secours (`first_aid_kit`) · Seringue d'adrénaline (`adrenaline_syringe`)  
Garrot (`tourniquet`) · Attelle (`splint`) · Plâtre (`plaster_cast`) · Défibrillateur (`defibrillator`) · Casquette de police (`police_uniform_helmet`) · Chemise et gilet de police (`police_uniform_chestplate`) · Pantalon d'uniforme de police (`police_uniform_leggings`) · Bottes d'intervention (`police_uniform_boots`)  
Casquette d'officier du désert (`desert_boss_helmet`) · Plastron d'uniforme du désert (`desert_boss_chestplate`) · Pantalon tactique du désert (`desert_boss_leggings`) · Bottes renforcées du désert (`desert_boss_boots`) · Casquette d'officier soviétique (`soviet_uniform_helmet`) · Vareuse d'officier soviétique (`soviet_uniform_chestplate`) · Pantalon d'uniforme soviétique (`soviet_uniform_leggings`) · Bottes soviétiques (`soviet_uniform_boots`)  
Casque de l'US Army (`special_forces_helmet`) · Treillis de l'US Army (`special_forces_chestplate`) · Pantalon de l'US Army (`special_forces_leggings`) · Rangers de l'US Army (`special_forces_boots`) · Chapeau du cartel (`cartel_outfit_helmet`) · Chemise du cartel (`cartel_outfit_chestplate`) · Pantalon blanc du cartel (`cartel_outfit_leggings`) · Bottes en cuir du cartel (`cartel_outfit_boots`)  
Chapeau de shérif (`sheriff_outfit_helmet`) · Chemise et gilet de shérif (`sheriff_outfit_chestplate`) · Jean de contremaître (`sheriff_outfit_leggings`) · Bottes de cow-boy (`sheriff_outfit_boots`) · Carte d'accès : Coffre Fédéral SWAT (`boss_card_swat_hq`) · Carte d'accès : Trésor du Palais (`boss_card_desert_palace`) · Carte d'accès : Pentagone / Commandement US (`boss_card_forest_bunker`) · Carte d'accès : Réserve Stratégique URSS (`boss_card_soviet_hq`)  
Carte d'accès : Chambre Forte du Cartel (`boss_card_cartel_villa`) · Carte d'accès : Coffre de la Raffinerie (`boss_card_badlands_refinery`) · Carte d'accès : Salle des Coffres Offshore (`boss_card_offshore_vault`) · Plomb brut (`raw_lead`) · Lingot de plomb (`lead_ingot`) · Uranium brut (`raw_uranium`) · Lingot d'uranium (`uranium_ingot`) · Cœur d'uranium enrichi (`enriched_uranium_core`)  
Détonateur électronique de haute précision (`precision_detonator`) · Toile caoutchoutée (`rubberized_canvas`) · Cartouche filtrante NBC (`nbc_filter`) · Compteur Geiger-Müller (`geiger_counter`) · Kit de combinaison Hazmat (`hazmat_kit`) · Capuche Hazmat à visière (`hazmat_suit_helmet`) · Combinaison Hazmat (`hazmat_suit_chestplate`) · Pantalon Hazmat (`hazmat_suit_leggings`)  
Bottes Hazmat (`hazmat_suit_boots`) · Masque à gaz NBC à double cartouche (`nbc_suit_helmet`) · Combinaison de combat NBC plombée (`nbc_suit_chestplate`) · Pantalon de combat NBC (`nbc_suit_leggings`) · Bottes étanches NBC (`nbc_suit_boots`) · Désignateur laser (`laser_designator`) · Lance à débit variable (`fire_hose`) · Tuyau d'alimentation (`supply_hose`)  
Hache de pompier (`fire_axe`) · Extincteur portatif (`extinguisher`) · Appareil respiratoire isolant (`breathing_apparatus`) · Veste de feu (`fire_suit`) · Remorque agricole (`farm_trailer`) · Sac à dos tactique (`tactical_backpack`) · Contrat de chasse (`hunting_contract`) · Boussole de traque (`tracking_compass`)  
Insigne du Faucon Blanc (`falcon_insignia`) · Seringue de prélèvement (`sample_syringe`) · Tube de sang (`blood_sample`) · Plasma sanguin (`blood_plasma`) · Isotope purifié (`isotope_sample`) · Compte rendu d'analyse (`lab_report`) · Ampoule de morphine (`morphine`) · Blouse de laboratoire (`lab_coat`)

### PNJ et créatures (37)

Œuf d'apparition : Policier (`bot_egg_police`) · Œuf d'apparition : Agent du SWAT (`bot_egg_swat`) · Œuf d'apparition : Milicien (`bot_egg_militia`) · Œuf d'apparition : Rebelle (`bot_egg_rebel`) · Œuf d'apparition : Soldat de l'US Army (`bot_egg_garrison`) · Œuf d'apparition : Patrouilleur soviétique (`bot_egg_soviet`) · Œuf d'apparition : Mercenaire arctique (`bot_egg_arctic`) · Œuf d'apparition : Agent de sécurité minière (`bot_egg_mine_security`)  
Œuf d'apparition : Mercenaire de cartel (`bot_egg_cartel`) · Œuf d'apparition : Membre de gang (`bot_egg_gang`) · Œuf d'apparition : Shérif (`bot_egg_sheriff`) · Œuf d'apparition : Milicien de raffinerie (`bot_egg_refinery`) · Œuf d'apparition : Habitant (`bot_egg_civilian`) · Œuf d'apparition : Marchand clandestin (`bot_egg_trader`) · Œuf d'apparition : Faucon Blanc (`bot_egg_falcon`) · Œuf d'apparition : Mercenaire Offshore (`bot_egg_offshore`)  
Œuf d'apparition : personnel ferroviaire (`bot_egg_railway`) · Œuf d'apparition : Chef des Troupes de Choc (`bot_egg_falcon_chief`) · Œuf d'apparition : Escouade des Faucons Blancs (15) (`bot_egg_falcon_squad`) · Œuf : Officier de commandement (`npc_egg_command_officer`) · Œuf : Directeur scientifique (`npc_egg_science_director`) · Œuf : Ingénieur propulsion (`npc_egg_propulsion_engineer`) · Œuf : Chimiste (`npc_egg_chemist`) · Œuf : Biologiste (`npc_egg_biologist`)  
Œuf : Physicien nucléaire (`npc_egg_nuclear_physicist`) · Œuf : Soldat US (`npc_egg_soldier_us`) · Œuf : Soldat soviétique (`npc_egg_soldier_ussr`) · Œuf : Aigle (`wild_egg_eagle`) · Œuf : Mouette (`wild_egg_gull`) · Œuf : Scorpion (`wild_egg_scorpion`) · Œuf : Serpent (`wild_egg_snake`) · Œuf : Cerf (`wild_egg_deer`)  
Œuf : Corbeau (`wild_egg_crow`) · Œuf : Vautour (`wild_egg_vulture`) · Œuf : Coyote (`wild_egg_coyote`) · Œuf : Ours (`wild_egg_bear`) · Œuf : Phoque (`wild_egg_seal`)

## Annexe D : PNJ, véhicules et entités visibles en jeu (188 noms)

Balle, Roquette, Grenade 40 mm, Mitrailleuse lourde, Missile, Carreau, Plasma, Tomahawk, Grenade, Nuage, Explosif, Policier, Policier (tireur d'élite), Agent du SWAT, Agent du SWAT (tireur d'élite), Milicien, Milicien (tireur d'élite), Rebelle, Rebelle (tireur d'élite), Soldat de l'US Army, Soldat de l'US Army (tireur d'élite), Patrouilleur soviétique, Patrouilleur soviétique (tireur d'élite), Mercenaire arctique, Mercenaire arctique (tireur d'élite), Agent de sécurité minière, Agent de sécurité minière (tireur d'élite), Mercenaire de cartel, Mercenaire de cartel (tireur d'élite), Membre de gang, Membre de gang (tireur d'élite), Shérif, Shérif (tireur d'élite), Milicien de raffinerie, Milicien de raffinerie (tireur d'élite), Habitant, Habitant (tireur d'élite), Marchand clandestin, Marchand clandestin (tireur d'élite), Faucon Blanc, Faucon Blanc (tireur d'élite), Bot humain, Chef des Troupes de Choc, Commandant des Faucons Blancs, Escouade des Faucons Blancs (15), Largage aérien, Geyser, Donneur de contrats, Véhicule, Commissaire Divisionnaire SWAT, Général Suprême de la Milice, Général 4 étoiles de l'US Army, Maréchal de l'Est, El Patrón, Drone, Opérateur de drones, Pigeon, UAZ-469, GAZ-2975 Tigr, KamAZ-4310, BRDM-2, BTR-80, BMP-2, BM-21 Grad, ZSU-23-4 Shilka, Mi-24 Hind, T-90M Proryv, T-80BVM, T-14 Armata, BMPT Terminator, 2S25 Sprut-SD, HMMWV Humvee M1151, Oshkosh M-ATV, M939, M1126 Stryker, M113, M2A3 Bradley, M1A2 Abrams, M142 HIMARS, M1097 Avenger, UH-60 Black Hawk, AH-64E Apache, S-400 Triumf, S-500 Prometey, 9K720 Iskander, Obus, Baron du Pétrole, Lance-roquettes, Lance-roquettes Type 63 — 4 x 107 mm, Batterie fixe — 12 x 122 mm, Boeing B-29 Superfortress, Bombe d'aviation, Champignon atomique, Iliouchine Il-2 Sturmovik, Lavotchkine La-7, Mikoyan-Gourevitch MiG-15bis, Tupolev Tu-95 Bear, Mikoyan-Gourevitch MiG-21bis, Mikoyan-Gourevitch MiG-25 Foxbat, Soukhoï Su-25 Frogfoot, Mikoyan MiG-29 Fulcrum, Soukhoï Su-34 Fullback, Soukhoï Su-57 Felon, North American P-51D Mustang, North American F-86 Sabre, McDonnell Douglas F-4E Phantom II, Lockheed C-130 Hercules, Fairchild A-10 Thunderbolt II, Lockheed F-117 Nighthawk, McDonnell Douglas F-15E Strike Eagle, General Dynamics F-16C Fighting Falcon, Northrop B-2 Spirit, Lockheed Martin F-22 Raptor, Mercenaire Offshore, Mercenaire Offshore (tireur d'élite), Commandant Mercenaire « Blackwater-01 », Croiseur lance-missiles Kirov (projet 1144), Frégate Amiral Gorshkov (projet 22350), Croiseur Slava (projet 1164), Destroyer Oudaloï (projet 1155), Corvette Bouïan-M (projet 21631), Destroyer Arleigh Burke (DDG-51), Croiseur Ticonderoga (CG-47), Destroyer furtif Zumwalt (DDG-1000), Sous-marin Ohio (SSGN), Sous-marin Virginia (SSN), Semi-rigide des mercenaires (RHIB), Intercepteur Viper-Craft, Drone naval explosif (USV), Officier recruteur (US Army), Officier recruteur (Armée rouge), Armurier (US Army), Armurier (Armée rouge), Cuisinier (US Army), Cuisinier (Armée rouge), Infirmier (US Army), Infirmier (Armée rouge), Scientifique transfuge, Ranger (élite), Spetsnaz (élite), Contrebandier, Avion léger biplace civil, Train des villes du Mesa, Conducteur de train, Guichetier de la gare, Contrôleur du train, Porte-avions USS Gerald R. Ford (CVN-78), Porte-avions Amiral Kouznetsov (projet 1143.5), Avion de ligne régional, Aigle, Mouette, Scorpion, Serpent, Cerf, Officier des tâches, Zèbre, Monorail, Engin de sapeurs-pompiers, Voiture électrique, Grue offshore, Fusée Hélios-V, Fusée Selen-M, Officier de commandement, Directeur scientifique, Ingénieur propulsion, Chimiste cryogénie, Biologiste climatologue, Physicien nucléaire, Technicien, Opérateur, Membre du programme spatial, Supercar, Corbeau, Vautour, Coyote, Ours brun, Phoque, Virevoltant, Charge, Palette de fret, Conteneur 20 pieds, Conteneur 40 pieds, Chariot élévateur, Portique, Chimiste, Biologiste, Soldat US, Soldat soviétique.
