# Émero – Reforgé · Phase 3 (hub, Pass 50 paliers, quêtes enrichies)

## Vérifié ici (JDK 21, noyau sans Minecraft)
- `emero.ReforgedTests` + `emero.ReforgedV2Tests` : 77 vérifications (paliers, double clic x64 en concurrence,
  rollback si l'économie échoue, migration v1→v2, saison/cosmétiques/historique, quêtes scénarisées/communautaires/expirées,
  élagage, instantané serveur→client, permissions admin, journal d'audit).
- `emero.EconomyTests` : inchangés.
- Les classes Minecraft nouvelles (`ReforgedScreen`, `ReforgedToasts`, `ClientPrefs`, `ReforgedBridge`) ont été
  **typées contre des stubs** calqués sur l'API déjà utilisée par le projet. Cela ne remplace pas une compilation Gradle.

## NON vérifié (aucun Minecraft/NeoForge/Java 25 ici)
Compilation Gradle réelle, rendu en jeu, lisibilité aux différentes résolutions, réseau réel, sons.
Test minimal à faire : `./gradlew build`, lancer un monde, touche K, /emero hub, réclamer une quête et un palier,
redémarrer le serveur et vérifier l'absence de double récompense.

## Nouveautés
- Hub `ReforgedScreen` : Accueil, Quêtes (5 catégories), Saisons (piste horizontale 50 paliers, aperçu, fenêtre de déblocage),
  Progression, Économie (raccourcis vers l'interface existante), Administration (saison, quêtes, paliers, joueurs, journal).
- Touche K et bouton d'inventaire ouvrent le hub ; `/emero hub [quetes|saison|progression]`. L'ancien écran économique reste
  intact (bouton « ◀ Quêtes et Pass » pour revenir).
- Option « Animations : oui/non » (config/emero-client.properties), respectée par le HUD, les toasts et le hub.
- Moteur : `Reforged` v2 (paliers, cosmétiques persistants, titres, historique, audit, fonctionnalités désactivables,
  expiration/élagage, quêtes à prérequis, communautaires, rotation automatique de saison).

## Corrections de la phase 2
- Les récompenses étaient affichées en unités brutes (« 45 É » pour 0,45) : affichage via `Money`.
- Une nouvelle saison conservait l'XP de l'ancienne : archivage + remise à zéro.
- Les quêtes quotidiennes/hebdomadaires s'accumulaient indéfiniment : expiration + élagage.
- Réclamation : état posé avant le versement et annulé si l'économie échoue.
- Sauvegarde : Reforgé écrit avant l'économie (jamais de double versement après une coupure) ; copie `reforged.pre-v2.bak`.

## Limites connues
- Icônes, emblèmes, effets, décorations et trophées sont débloqués et listés (collection persistante) ; leur rendu en jeu
  n'est pas implémenté. Seuls les titres sont équipables (affichés dans le hub).
- Assurances et Crédits ouvrent l'onglet Banque (pas de sous-onglet adressable dans l'ancien écran).
- Les quêtes « Marcher » et « Livrer » existent dans le moteur mais aucun événement ne les alimente.
- Pas de compatibilité des cosmétiques avec un éventuel affichage au-dessus des joueurs.

## 3.4.0 — Interface vivante (Fx)
Nouveau `Fx.java` (dégradés, halos, reflets, rayures, poussières lumineuses, anneaux, rayons, confettis plafonnés à 300 particules).
Appliqué à : cadre et en-tête animés, navigation à barre glissante et entrée échelonnée, badges pulsants, cartes dégradées avec survol,
barres avec reflet et pointe lumineuse, boutons avec halo et reflet, éclat à l'ouverture, confettis + anneaux + bordure dorée sur
niveau/quête/palier, fenêtre de récompense (rayons, anneaux, étincelles, rebond), toasts et bannière de niveau (éclair, anneaux).
Tout est désactivé par l'option « animations » (dégradés statiques conservés).
**Vérifié** : typage de Fx, ReforgedScreen, ReforgedToasts contre les stubs ; tests du noyau. **Non vérifié** : build Gradle réel, rendu en jeu
(performances, lisibilité des couleurs). Les valeurs (opacités, durées) sont à ajuster d'après vos captures.

## 3.4.1 — Menus simplifiés
Menu latéral réduit à 4 entrées (Accueil, Quêtes, Pass, Profil) + Admin pour les administrateurs ; Économie regroupée sous Profil (bouton « Banque, marché, métiers → » et carte Solde de l'accueil). Accueil réduit à 4 cartes cliquables : Pass, quêtes du jour, solde et récompenses, niveau. Vérifié : typage contre les stubs ; non vérifié en jeu.

## 3.5.0 — HUD arrondi et quêtes simplifiées
HUD : pastille arrondie (médaille ronde du niveau, barre fine arrondie, métier à droite du titre), bannière et toasts à coins arrondis (`Fx.round`). Quêtes : 3 groupes (Aujourd'hui, Cette semaine, Autres) au lieu de 5 ; les catégories complètes restent côté administration.
Vérifié : typage contre les stubs (EmeroHud : seules les lacunes connues des stubs, lignes sans rapport avec la refonte). Non vérifié en jeu.

## 3.5.1 — Interface Économie
Même style vivant que le hub (cadre, en-tête, navigation, cartes, boutons, poussières). « Accueil » retiré du menu (le hub est l'accueil) : Banque s'ouvre par défaut. Banque : 3 entrées (Compte, Prêts et assurance, Économie) avec liens contextuels (Solde/Virement ; Prêts/Assurance/Faillite). Les pages internes sont inchangées.
NON vérifié : EmeroScreen n'a pas pu être compilé (stubs insuffisants pour ce fichier : 2350 lignes) ; équilibre des accolades contrôlé seulement. Aucun bug précis n'a été décrit : aucun correctif fonctionnel n'a été fait.
