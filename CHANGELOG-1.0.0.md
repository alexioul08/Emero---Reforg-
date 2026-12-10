# Émero Reforgé 1.0.0

Repartir de zéro côté nom et version : nom affiché « Émero Reforgé », version 1.0.0 (identifiant technique `emero` conservé pour ne pas casser les mondes existants ; anciennes notes dans `docs/archive/`).

## Ajouté
- **Cosmétiques Émero** (`Cosmetics`) : 20 cosmétiques sur 8 emplacements, 4 raretés, répartis sur le Pass (paliers 3 à 49).
- **Casier** (`Locker`, onglet « Casier », `/emero hub casier`) : équiper / retirer par emplacement, état verrouillé avec niveau requis, sauvegardé dans `reforged.dat` (format v3 ; les v1 et v2 se chargent).
- **Objets vanilla dans le Pass** : 9 paliers (2, 7, 12, 17, 22, 27, 32, 37, 42). Remis une seule fois ; un objet non remis (identifiant inconnu) reste en attente.
- **Thèmes** : le thème équipé recolore l'interface du hub.
- **Reliques évolutives** : Pioche et Lame d'Émero, 5 stades selon le niveau général (affichage avec icônes vanilla).
- Interface : effets animés (désactivables), HUD arrondi, menus simplifiés, Économie regroupée sous Profil.

- **Accès direct** : 5 touches modifiables (K hub, J quêtes, B Pass, V casier, N économie) et une rangée de 4 boutons dans l'inventaire (Émero, Quêtes, Pass, Casier).

- **Casier avec personnage** : scène animée avec un personnage en blocs qui porte la tenue équipée (cape, chapeau, sac, ailes, armure, aura, emotes, cadre de nom) ; survoler un cosmétique l'essaie en aperçu, même verrouillé.
- **Quêtes** : cartes de mission colorées (pastille d'activité, dégradé par difficulté, étincelles à récupérer, entrée échelonnée).
- **Pass** : bannière vivante avec médaille de niveau, rail dégradé animé, tuiles teintées par rareté, tuiles prêtes brillantes, marqueur « ▼ » sur le niveau actuel.

- **Hub refait** : plus de menu latéral. Menu principal en grandes tuiles animées (Quêtes, Pass, Casier, Profil, Économie, Admin) avec infos en direct, badges, survol qui soulève la tuile ; pastilles d'onglets colorées en haut de chaque écran pour changer sans repasser par le menu ; bouton « Tout récupérer » sur le bandeau d'accueil.

## Vérifié
- Noyau Java : 56 tests économie et 90 vérifications Reforgé (catalogue, objets en attente, équipement, persistance v3, reliques).
- Hub (`ReforgedScreen`, `Fx`, `ReforgedToasts`) : typage contre des classes factices uniquement.

## Non vérifié / non fait
- Aucun build Gradle réel, aucun test en jeu ; `ReforgedBridge`, `EmeroScreen`, `EmeroHud` relus mais non compilés.
- **Pas encore de rendu en jeu** des cosmétiques portés : capes, chapeaux, sacs à dos, armures personnalisées, auras de particules, emotes. Ils exigent modèles, textures et moteurs de rendu NeoForge à valider sur une vraie chaîne de build : prochaine étape.
- Les reliques ne sont pas encore de vrais objets : elles s'affichent dans le casier avec des icônes vanilla.
- Remise d'objets : sauvegarde « en attente » puis remise puis sauvegarde ; un arrêt brutal entre la remise et la seconde sauvegarde peut remettre l'objet une seconde fois.
- Les mêmes cosmétiques sont proposés à chaque saison tant que le catalogue n'a pas de jeux saisonniers distincts.
- L'administration peut créer un palier de type « Objet » sans identifiant d'objet valide : il n'offrira rien.
- Les touches et boutons (`EmeroClient`) n'ont pas été compilés ni testés en jeu ; vérifiez les conflits de touches avec d'autres mods.
- Le personnage du casier est une silhouette stylisée dessinée en blocs, **pas votre skin** : l'affichage du vrai skin demande une API de rendu d'entité que je n'ai pas pu vérifier.

- Dépendance mise à jour vers NeoForge 26.3.0.119 (Minecraft 26.3 inchangé). Le changement de version n'a pas pu être compilé ici : un build réel peut révéler des changements d'API.

## Interface harmonisée et nouvelles fonctions
- Barre latérale commune (Accueil, Quêtes, Pass, Casier, Profil, Économie, Admin) avec icônes, pastilles de notification et en-tête de page identique partout ; réduite aux icônes sur petite fenêtre.
- Casier : favoris (★), filtres (Tous / Favoris / Débloqués / À débloquer), 4 tenues préréglées (enregistrer / équiper en un clic).
- Quêtes : bouton « Suivre » ; jusqu'à 3 quêtes épinglées affichées à l'écran avec leur progression (masquées quand un écran Émero est ouvert).
- Pass : « Tout récupérer » (déjà présent).
- Sauvegarde Reforgé passée en version 4 (les versions 1 à 3 se chargent toujours) ; 97 vérifications du moteur passent.
- Non vérifié en jeu : mise en page de la barre latérale, du casier et du suivi à l'écran (aucune capture possible).

## 14 nouvelles récompenses 3D du Pass
Chapeaux (sorcier, viking, halo, haut-de-forme, couronne de feuilles, tricorne), capes (flammes, royale, cosmos), dos (ailes de chauve-souris et de dragon, réacteur, carquois, sac de mineur). Chacune est un objet physique 3D, porté en jeu, collectionnable et disponible en créatif.
