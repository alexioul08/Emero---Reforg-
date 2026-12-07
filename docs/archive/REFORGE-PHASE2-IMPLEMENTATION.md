# Émero – Reforgé : tranche d'intégration initiale

## Ajouts dans cette archive
- Pont serveur `ReforgedBridge` entre les événements NeoForge existants et le moteur de quêtes.
- Suivi des activités minage, fabrication, combat, agriculture, pêche, commerce avec villageois et exploration.
- Première rotation de 3 quêtes quotidiennes et 3 hebdomadaires, déterminée de façon reproductible selon la date.
- Filtrage explicite des identifiants de la rotation courante : les quêtes des jours/semaines précédents ne reçoivent plus de progression.
- Notifications serveur lorsqu'une quête est terminée.
- Commandes joueur `/emero quetes`, `/emero quetes recuperer <id>` et `/emero pass`.
- Tests du moteur étendus au filtrage des quêtes hors rotation.

## Limites à traiter dans les prochaines tranches
- La rotation actuelle utilise des modèles simples et déterministes ; le générateur hybride configurable (conditions serveur, pondérations, anti-répétition) reste à construire.
- Les objectifs de marche, livraison, commandes de marché, projets communautaires et scénarios ne sont pas encore raccordés.
- La piste de récompenses détaillée du Pass (50 paliers et catalogue de récompenses) reste à implémenter ; cette tranche expose XP, niveau et date de fin.
- L'administration en jeu des saisons, modèles et quêtes reste à faire.
- La réclamation et le crédit économique sont encore persistés dans deux fichiers séparés. Le reçu anti-double-réclamation couvre les scénarios testés, mais une transaction distribuée réellement atomique face à une coupure brutale nécessite une évolution du journal économique.
- La compilation complète NeoForge n'a pas été vérifiée dans cet environnement : le projet cible Java 25 et l'environnement disponible fournit Java 21, sans distribution Gradle 9.2.1 préinstallée.

## Tests exécutés
Compilation Java autonome du noyau économique et du moteur Reforgé, puis exécution de `ReforgedTests` et `EconomyTests` avec le JDK 21. Les deux suites passent.
