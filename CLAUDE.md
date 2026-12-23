# Consignes de travail (demandées par le propriétaire du dépôt)

- À chaque demande de modification, de correction ou d'ajout : faire le travail, vérifier que le projet compile
  (`./gradlew compileJava`), puis **commit, push, ouvrir la pull request vers `claude/trusting-edison-z1avyc` et la fusionner**,
  ce qui déclenche automatiquement la publication d'une nouvelle version (`.github/workflows/release.yml`).
- Ensuite, contrôler que la compilation de la release a réussi et le dire clairement (version, réussite ou échec).
- Quand un travail est découpé en lots, faire tous les lots d'un coup, sans s'arrêter entre deux.
- Ne pas demander la permission avant d'enchaîner (lots, étapes suivantes) : tout faire d'un coup.
- Les images et vidéos du README se régénèrent avec `python3 tools/readme_images.py` et `python3 tools/readme_videos.py`.
- Les modèles 3D des véhicules viennent de `tools/generate_military_vehicles.py` (fichier `MilGeometry.java` généré : ne pas modifier à la main).

# Cohérence spatiale (directive permanente du propriétaire)

Ne jamais poser bâtiments, véhicules ou infrastructures « à la Tetris » : raisonner comme un ingénieur et un urbaniste,
et corriger soi-même les incohérences **avant** de livrer. S'applique à toute la carte (bases, villes, ports, industrie, rural).

1. **Dégagement (échelle 1:1)** : devant une porte de hangar, tarmac libre sur au moins 2 fois la longueur de l'appareil et
   1,5 fois son envergure (ni clôture, ni mur, ni mirador, ni lampadaire). Garages et dépôts : portes sur une route ou une
   aire de manœuvre au gabarit et au rayon de braquage du véhicule. Quais et grues : rotation libre et accès à la zone de
   chargement. Portes piétonnes : 2 blocs libres devant.
2. **Connexion** : hangar → tarmac → taxiway (au moins 1,35 fois l'envergure) → piste dégagée à ses deux bouts. Tout
   bâtiment est desservi ; aucun accès principal face à un mur, une falaise ou un grillage.
3. **Espacement** : des routes, parkings et aires entre les bâtiments ; distances de sécurité autour des carburants et
   munitions ; clôtures et miradors seulement sur l'enceinte, jamais dans un axe de roulage ; portails dans l'axe des routes.
4. **Orientation et zonage** : miradors et tourelles vers l'extérieur avec champ dégagé, tour de contrôle avec vue sur la
   piste et le tarmac ; zones aéronautique, vie/commandement et logistique distinctes ; chemin de ronde continu (4 à 6 blocs).
5. **Aucun chevauchement** entre ouvrages.

**Auto-vérification obligatoire** après tout changement de plan ou de bâtiment : sur un monde neuf (`bash tools/demo_env.sh`,
joueur connecté), lancer `python3 tools/audit_spatial.py base soviet ...` (ou `/mmaudit x0 z0 x1 z1 nom`), lire
`run/audit/*.txt` et regarder les vues de dessus `run/audit/*.png`. Aucun « ÉCHEC » ne doit subsister : agrandir la
parcelle, tourner l'ouvrage, reculer la clôture ou réorganiser le plan, puis relancer le contrôle.
