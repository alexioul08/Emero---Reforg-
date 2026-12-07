# Émero 3.0.0

## Économie et monnaie
- Rétablissement d'un cours flottant de l'émeraude, indexé sur l'indice pondéré du panier de marchandises.
- Ajout des paramètres de poids d'indice, spread, amplitude maximale et lissage du cours.
- Distinction entre cours moyen, prix de dépôt et prix de retrait ; arrondi du retrait en faveur de la banque.
- Historique du cours et nouveau graphique bancaire.
- Valorisation des réserves d'émeraudes au cours courant pour le calcul de la capacité de prêt et de la couverture bancaire.
- Ajout d'un quota persistant d'émeraudes issues des drops réellement obtenus en minant les minerais d'émeraude vanilla.

## Progression
- Nouvelle courbe de progression globale à difficulté croissante par tranches de niveaux.
- Ajout de 12 rangs/titres et indication du prochain palier dans l'écran des niveaux.
- Conservation de la progression des métiers, de leurs récompenses et des prérequis.

## Fiabilité
- Prévalidation des achats et ventes du marché avant mutation des soldes, trésoreries et stocks.
- Prévalidation des retraits en période de crise et des limites de virements mobiles.
- Calculs de prix du marché protégés contre les débordements intermédiaires.
- Version de sauvegarde 7 : persistance du total d'émeraudes minées et du quota encore déposable.
- Compatibilité de lecture maintenue pour les sauvegardes versions 3 à 6.
- Migration de configuration vers la version 7.

## Interface et documentation
- Cours moyen, variation et cotations achat/vente visibles dans l'interface bancaire.
- Ajout du cours de l'émeraude aux graphiques de la banque.
- Affichage du prochain rang dans la progression.
- Mise à jour des commandes d'aide et de solde pour ne plus présenter un taux fixe.
- Mise à jour de la chaîne de compilation GitHub Actions et ajout de la tâche Gradle `coreTests`.

## Validation
- Moteur économique indépendant : 44 tests réussis, 0 échec avec `javac` local.
- Compilation complète NeoForge 26.3 et validation en jeu non réalisées dans l'environnement de travail ; JDK 25 et accès aux dépôts Gradle/Maven requis.
