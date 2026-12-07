# Émero 3.2.0 — économie vivante et interface complète pour Minecraft

Émero ajoute une économie persistante côté serveur : comptes, virements, boutique à prix dynamiques, monnaie convertible en émeraudes, prêts, métiers, niveaux, propriétés, taxes, faillites et outils d'administration. Cible du projet : **Minecraft 26.3 / NeoForge 26.3.0.98 / Java 25**.

## Nouveautés de la version 3.2.0

### Refonte graphique complète

L'interface adopte un langage visuel commun : surfaces sombres, bordures fines, hiérarchie typographique stable, cartes et boutons cohérents. Chaque onglet garde son accent propre sans changer l'identité globale : émeraude pour l'accueil, cuivre pour le marché, bleu pour la banque, turquoise pour les entreprises, vert naturel pour les terrains, violet pour la progression et rouge pour l'administration.

- Navigation latérale sur sept espaces : Accueil, Marché, Banque, Entreprises, Terrains, Progression et Administration.
- Banque : ajout d'un sous-onglet Assurance présentant les formules Standard, Plus et Premium, leurs primes, leur couverture et les actions de souscription/résiliation.
- Entreprises : vues Vue générale, Investir et Équipe ; création, trésorerie, dépôts/retraits, vente de parts, achat de parts, dividendes, ventes de ressources et gestion des contrats salariés.
- Les données d'assurance, des entreprises et des salariés sont incluses dans l'instantané serveur envoyé au client. Les actions graphiques passent par le serveur et réutilisent les contrôles d'autorisation du moteur.
- Animations générales : révélation douce de l'écran, balayage d'accent au changement d'onglet, retours d'action dans la barre d'état et états de survol colorés selon l'onglet.
- HUD d'expérience : panneau de progression animé, barre XP avec reflet mobile, gains XP flottants, bannière de nouveau niveau avec rang et prime, bannières de métier et particules discrètes.

## Nouveautés de la version 3.1.0

### Entreprises de joueurs

Les joueurs peuvent créer et gérer des entreprises persistantes. Chaque société dispose d'une trésorerie, de 10 000 parts sociales et d'un fondateur. Le fondateur peut apporter ou retirer des fonds, recruter des salariés, fixer leurs salaires, ouvrir une partie de son capital à des investisseurs et distribuer des dividendes. Les investisseurs paient les parts directement à la trésorerie de l'entreprise ; le fondateur doit conserver au moins 10 % du capital.

Les salariés peuvent vendre des ressources au marché au nom de leur entreprise. Les recettes nettes des frais de vente sont créditées à la trésorerie sociale. Les salaires sont versés à chaque période configurée. Si la trésorerie est insuffisante, les arriérés restent enregistrés et sont réglés au prochain apport. Les trésoreries d'entreprise sont intégrées à la masse monétaire bloquée du moteur afin que l'invariant reste exact.

Commandes : `/emero entreprise liste`, `creer`, `info`, `depot`, `retrait`, `embaucher`, `salaire`, `licencier`, `parts`, `investir`, `dividendes` et `vendre`.

### Assurance à trois formules

L'assurance foncière propose désormais Standard, Plus et Premium, chacune avec une prime périodique et un taux de remboursement distincts en cas de saisie d'un terrain. Les anciennes souscriptions sont migrées vers Standard.

Commandes : `/emero assurance souscrire [standard|plus|premium]`, `statut` et `resilier`.

## Nouveautés de la version 3.0.0

### Monnaie indexée sur le marché

La valeur de change de l'émeraude n'est plus réinitialisée à une parité fixe. Le cours suit l'indice pondéré du panier de marchandises du marché : chaque prix courant est comparé à son prix de base, selon le poids configuré de l'article. La parité nominale reste le point de référence ; l'écart est borné et le mouvement est lissé à chaque actualisation.

- `parity=100` correspond à la parité nominale **1 Ɇ par émeraude** (les montants internes sont stockés en centièmes d'Émero).
- `emeraldIndexWeightBps=10000` applique intégralement l'écart de l'indice.
- `emeraldMaxSwingBps=2500` borne le cours à ±25 % autour de la parité nominale.
- `emeraldMaxStepBps=250` limite une actualisation à 2,5 % de variation du cours courant.
- `emeraldSpreadBps=100` applique un écart achat/vente de 1 % autour du cours moyen.
- Un historique du cours est conservé et consultable depuis l'onglet Banque > Courbes.

Le dépôt et le retrait utilisent deux prix distincts : prix de vente de l'émeraude à la banque (spread déduit) et prix d'achat auprès de la banque (spread ajouté, arrondi supérieur). Les réserves physiques d'émeraudes continuent de limiter les retraits.

### Provenance des émeraudes déposées

Par défaut, `minedEmeraldsOnly=1` : le joueur ne peut déposer qu'un nombre d'émeraudes inférieur ou égal au nombre de véritables drops d'émeraude enregistrés lors du minage des minerais d'émeraude vanilla. Le nombre de drops tient compte de Fortune ; Silk Touch ne donne pas de crédit, puisqu'il ne produit pas d'émeraude. Les compteurs disponibles et cumulés sont sauvegardés dans `economy.dat` (version 7).

**Précision importante :** il s'agit d'un quota de dépôt par joueur, non d'une étiquette attachée à chaque objet de l'inventaire. Le compteur empêche de déposer plus d'émeraudes que le nombre enregistré comme miné, mais ne distingue pas deux piles d'émeraudes identiques. Le suivi des blocs de minerai posés par les joueurs reste en mémoire pendant la session ; il n'est pas encore persistant après un redémarrage brutal du serveur.

Pour migrer un ancien monde, les anciennes sauvegardes (versions 3 à 6) restent lisibles. En revanche, elles ne contiennent aucun historique des émeraudes minées : les quotas sont donc initialisés à zéro. Pour convertir les émeraudes déjà détenues avant la mise à jour, l'administrateur peut temporairement mettre `minedEmeraldsOnly=0`, effectuer les dépôts de migration, puis remettre `minedEmeraldsOnly=1`. Les émeraudes déjà déposées dans les réserves restent intactes et peuvent être retirées normalement.

### Progression repensée

La courbe XP possède désormais des paliers de difficulté progressifs : niveaux 1–10 plus accessibles, 11–25 au rythme normal, puis accélération graduelle jusqu'au niveau 100. Les rangs globaux sont : Recrue, Initié, Aventurier, Vétéran, Spécialiste, Expert, Maître, Grand maître, Héros, Légende, Immortel et Mythique. L'interface affiche le prochain rang à atteindre. Les métiers, leurs niveaux et leurs prérequis restent indépendants de la progression globale.

### Interface et fiabilité

- Le tableau de bord bancaire affiche le cours moyen de l'émeraude et sa variation récente.
- Le graphique bancaire « Cours » présente l'historique du taux flottant.
- L'écran des niveaux met en avant le rang, le prochain palier, les barres de progression animées et l'effet de passage de niveau.
- Les commandes `/solde` et `/emero` affichent les prix de dépôt et de retrait actuels, au lieu d'annoncer un taux fixe.
- Les achats et ventes du marché valident les soldes, caisses, taxes et stocks avant de modifier l'état ; des vérifications arithmétiques empêchent les débordements de montants dans ces chemins.
- Les transferts et retraits de crise prévalident également les compteurs sensibles avant mutation.

## État de validation

| Partie | Validation |
|---|---|
| Moteur économique (`src/main/java/emero`) | Compilé avec `javac` et testé localement : **56 tests réussis, 0 échec** |
| Adaptateur graphique et réseau (`fr.emero.mod`) | Refonte intégrée aux sources ; analyse syntaxique de tous les fichiers Java de l'adaptateur sans erreur de syntaxe. La compilation typée contre Minecraft / NeoForge reste à effectuer. |
| Compilation NeoForge | **Non exécutée dans cet environnement** : le projet demande JDK 25 et le wrapper Gradle doit télécharger sa distribution. |
| Tests en jeu | À effectuer sur un serveur et un client Minecraft 26.3. |

## Compilation et tests

Prérequis : JDK 25 et accès réseau à Gradle / aux dépôts Maven et NeoForge.

Sous Linux/macOS :

```bash
chmod +x gradlew
./gradlew --no-daemon coreTests jar
```

Sous Windows :

```bat
gradlew.bat --no-daemon coreTests jar
```

Le JAR attendu est `build/libs/emero-3.2.0.jar`. Le workflow GitHub Actions `.github/workflows/build.yml` est configuré pour tester et compiler directement ce projet, puis publier l'artefact `emero-3.2.0-jar` lorsqu'il est exécuté dans un environnement GitHub avec accès aux dépendances.

Exemple de cycle d'entreprise : `/emero entreprise creer "Atelier Titan"`, puis noter son identifiant ; `/emero entreprise depot <id> 100`, `/emero entreprise embaucher <id> Joueur 15`, `/emero entreprise parts <id> 2000 2`, `/emero entreprise investir <id> 100`, `/emero entreprise vendre <id> iron_ingot 32` et `/emero entreprise dividendes <id> 25`. Les montants sont exprimés en Émeri et peuvent utiliser des décimales.

Les tests du moteur indépendant peuvent aussi être lancés sans Gradle :

```bash
javac -encoding UTF-8 -d .core-classes src/main/java/emero/*.java src/test/java/emero/EconomyTests.java
java -cp .core-classes emero.EconomyTests
```

## Installation en jeu

1. Installer Minecraft 26.3 et NeoForge 26.3.0.98 ou une version compatible.
2. Copier `emero-3.2.0.jar` dans `mods/` du serveur et de chaque client.
3. Démarrer une première fois le serveur pour générer `config/emero.properties` et `config/emero-items.txt`.
4. Les données économiques sont stockées dans `<monde>/emero/economy.dat` avec sauvegarde atomique et copies de secours.

## Fonctionnalités déjà présentes dans le moteur

- Comptes, virements (y compris vers des joueurs hors ligne connus), historique et détection de requêtes déjà traitées.
- Banque, mots de passe hachés avec PBKDF2-HMAC-SHA256, temporisation après échecs, sessions et limites de retrait.
- Boutique à prix dynamiques, stock, demande, frais et catalogue personnalisable.
- Prêts, intérêts, échéances, pénalités, ratios de réserves et mécanismes de crise/faillite.
- Métiers, progression XP, atténuation des actions répétées et prérequis de vente.
- Propriétés par chunks, joueurs de confiance, drapeaux de protection, loyers et taxes.
- Systèmes optionnels selon la configuration : actions de marché, bourse, enchères, commandes, locations et chèques. Les interfaces d'assurance et d'entreprise sont désormais intégrées à la navigation principale.

## Réglages économiques majeurs

Les paramètres sont définis dans `config/emero.properties`. Les unités suffixées `Bps` sont exprimées en points de base : 10 000 = 100 %, 100 = 1 %.

Les contrôles de l'indice sont indépendants du spread de la boutique (`spreadBps`) et de celui de la banque (`emeraldSpreadBps`). Le poids du panier est configuré article par article dans `config/emero-items.txt` : `id;nom;catégorie;prix de base;stock cible;poids`.

## Limites connues à traiter avant une publication publique

- La refonte graphique et l'adaptateur NeoForge doivent être compilés avec le JDK 25 et testés sur un serveur/client 26.3 réels ; les tests du moteur indépendant ne remplacent pas un lancement en jeu.
- Le quota de minage est un compteur par compte joueur, pas une provenance cryptographique des piles d'objets.
- Le registre anti-replacement des minerais n'est pas encore restauré après un redémarrage brutal.
- La charge de l'économie et des paquets doit être testée avec plusieurs dizaines de joueurs et un catalogue important.
- Les sauvegardes 3–6 sont lisibles, mais le JAR ne doit pas être déployé sur une copie unique du monde : faire une sauvegarde externe avant toute mise à jour majeure.

## Configuration 3.1.0 (inchangée en 3.2.0)

Les entreprises sont activées par défaut avec `companiesOn=1`. Les principaux réglages sont `companyCreateFee=5000`, `companyPayrollEveryMs=86400000`, `companyMaxPerOwner=2`, `companyMaxEmployees=10`, `companyMinSalary=100` et `companyMinSharePrice=100`. Les trois formules d'assurance utilisent `expInsureCost`/`expInsurePayoutPct`, `expInsurePlusCost`/`expInsurePlusPayoutPct` et `expInsurePremiumCost`/`expInsurePremiumPayoutPct`.
