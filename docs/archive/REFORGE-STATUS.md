# Émero – Reforgé : première tranche de développement

## Inclus dans cette tranche
- Nouveau moteur Java autonome `emero.Reforged`.
- Saisons configurables par identifiant, dates et durée (1 à 366 jours). 56 jours est uniquement la valeur proposée par défaut.
- Pass gratuit représenté par une progression XP/niveaux (50 niveaux et 100 XP/niveau par défaut).
- Modèle de quêtes typées : quotidiennes, hebdomadaires, spéciales, scénarisées et communautaires ; activités mine, craft, kill, marche, agriculture, pêche, commerce, exploration et livraison.
- Suivi serveur générique des objectifs, états de complétion et réclamation de récompenses.
- Sauvegarde dédiée `emero/reforged.dat`, indépendante du fichier historique de l'économie.
- Première suite de tests autonome `reforgedTests`.
- Chargement/sauvegarde du nouveau moteur raccordés au cycle de vie de `Service`.

## Vérification effectuée
- Compilation Java directe du noyau économique et de `ReforgedTests` réussie avec le JDK 21 disponible dans l'environnement.
- `emero.ReforgedTests` exécuté : réussite pour durée variable, suivi de quête, paiement unique dans le scénario nominal et persistance après rechargement.

## Limites explicites : ce n'est pas encore une version jouable complète
- Les événements Minecraft ne sont pas encore raccordés aux activités du moteur.
- Les quêtes quotidiennes/hebdomadaires ne sont pas encore distribuées automatiquement et leur rotation n'est pas implémentée.
- Le générateur hybride, les campagnes scénarisées, les objectifs communautaires et l'interface ne sont pas encore implémentés.
- L'administration en jeu des saisons et des quêtes reste à faire.
- Le paiement et la sauvegarde du moteur Reforgé et de l'économie sont encore deux fichiers distincts : la garantie anti-duplication en cas d'arrêt brutal au milieu d'une réclamation doit être renforcée avant une mise en production.
- La compilation Gradle/NeoForge complète n'a pas pu être lancée ici : le wrapper devait télécharger Gradle 9.2.1, mais l'environnement n'a pas d'accès DNS à `services.gradle.org`. Le projet cible Java 25 ; le JDK disponible ici est Java 21.

## Prochaine tranche
1. Rendre la réclamation atomique avec le registre de transactions de l'économie.
2. Brancher les événements NeoForge (minage, craft, kills, pêche, exploration, etc.) au moteur.
3. Ajouter le planificateur quotidien/hebdomadaire et la génération hybride.
4. Ajouter commandes admin/joueur puis l'interface Quêtes et Pass.
