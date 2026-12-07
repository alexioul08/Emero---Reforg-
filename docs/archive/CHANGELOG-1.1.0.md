# 2.2.0 — Économie dynamique (tout est désactivé par défaut)
Activation : `/emero admin config <clé> 1`. Sauvegarde passée en v6 (anciennes sauvegardes lues normalement).
- `expSalaryOn` : salaire périodique selon les niveaux de métier, pour les joueurs actifs, payé par la banque.
- `expStocksOn` : bourse par catégorie (`/emero bourse`), cours = indice de la catégorie (sensible aux événements), frais 1 %.
- `expRankOn` : classements (`/emero top`) + primes hebdomadaires au top 3.
- `expWealthOn` : impôt sur la fortune au-delà d'un seuil, versé au trésor.
- `expInsureOn` : assurance terrain (`/emero assurance`), remboursement partiel en cas de saisie.
- `expAuctionOn` : enchères entre joueurs (`/emero enchere …`), fonds et objets en séquestre, frais 5 %.
- `expOrdersOn` : commandes du marché avec prime (`/emero commandes`, `/emero livrer`).
- `expRentOn` : location de terrains entre joueurs (`/emero loyer …`).
- `expChequeOn` : chèques à code (`/emero cheque …`) ; les fonds sont bloqués jusqu'à l'encaissement.
- Invariant monétaire étendu au séquestre (enchères, chèques, parts de bourse).

# 2.1.0 — Fonctions expérimentales (désactivées par défaut)
- **Événements de marché** (`expEventsOn 1`) : famine, récolte exceptionnelle, boom de la construction, soldes, flambée… multiplient les prix d'une catégorie pendant `expEventForMs`, annoncés dans le chat. Fréquence : `expEventEveryMs`. Lancement manuel : `/emero admin evenement <id|stop>`.
- **Épargne à intérêts** (`expSavingsOn 1`) : la banque verse `expSavingsBps` (centièmes de %) par période (`expSavingsEveryMs`) sur les soldes jusqu'à `expSavingsCap`, payé par le trésor de la banque, seulement quand elle est stable.
- Réglage : `/emero admin config <clé> <valeur>`.

# 2.0.0 — Émero 2.0
- **Monnaie unifiée** : 1 émeraude = 1 Émero, taux fixe. Plus de spread ni de cours de l'émeraude ; dépôt et retrait au pair. Montants affichés et saisis avec décimales (12,50).
- Onglet Banque : « Cours » devient « Économie » (indice des prix, monnaie, prêts, flux).
- **Commandes simplifiées en français** : `/solde`, `/payer <joueur> <montant>`, `/emero ouvrir [marche|banque|terrains|niveaux]`, `/emero prix|niveau|historique|aide`.
- **Admin regroupé** (`/emero admin` affiche l'aide) : economie, donner, xp ajouter|reset, metier ajouter, prerequis, faillite joueur|gracier|banque, motdepasse reset, config, sauvegarde, actualiser.
- Anciennes commandes (balance, pay, prices, admin treasury/issue/…) supprimées.

# Émero 1.2.2
Nouvelle commande : `/emero admin xpreset <joueur|all> [global|jobs|tout]` (défaut : tout). `global` = XP et niveau, `jobs` = métiers, `tout` = les deux + découvertes d'exploration. Les primes déjà versées ne sont pas reprises. Journalisée.

# Émero 1.2.1
Correctif de compilation : `Options.hideGui` retiré (les couches HUD sont déjà masquées avec F1) et son via `Level.playSound`.

# Émero 1.2.0 — métiers, hyperinflation, HUD d'XP animé

## Métiers (6) : Mineur, Bûcheron, Fermier, Chasseur, Artisan, Explorateur
- Chaque action rapporte de l'XP global **et** de l'XP dans le métier correspondant (mêmes règles anti-farm). Niveau max 50, petite prime d'argent à chaque niveau.
- Le niveau de métier **débloque l'achat** de certains objets au marché (modifiable) : fer (Mineur 3), or (6), diamant (10), débris de netherite (25), perle de l'Ender (Chasseur 8), bâton de blaze (Chasseur 12), verre/briques (Artisan 3/5), etc. Un objet verrouillé est grisé avec le niveau requis.
- Chunks : niveau global minimal `landMinLevel` (2) pour le premier, puis +`landLevelPerChunk` par chunk au-delà du 4e.
- Admin : `/emero admin req <objet> <métier|none> <niveau>`, `/emero admin job <joueur> <métier> <points>`. Config : `jobXpPct`, `jobBase/Linear/Quad`, `jobMaxLevel`, `jobRewardBase/PerLevel`, `jobRequirements` (0 = désactive les prérequis).

## Faillite de la banque = hyperinflation
Quand la banque est en faillite (état « EN FAILLITE »), tous les prix (objets, cours de l'émeraude, chunks, taxes) montent d'heure en heure (`inflCrisisPerHourBps`, plafond `inflMaxBps` = prix x11). Sous tension : légère dérive (`inflTensionPerHourBps`, plafond `inflTensionCapBps`). Une fois la banque rétablie, l'inflation retombe avec une demi-vie (`inflHalfLifeMs`, 6 h). Annonce dans le chat à chaque changement d'état ; bandeau rouge dans l'interface ; visible dans `/emero admin treasury`.

## Interface d'expérience
- **HUD en jeu** (nouveau) : panneau de niveau qui glisse à l'écran à chaque gain, badge de niveau, barre d'XP animée avec reflet, ligne du métier concerné, gains flottants (+XP, +Mineur), **bannières plein écran** de montée de niveau / de métier avec lettres révélées, particules, liste des objets débloqués, son.
- **Onglet Progression** : badge de niveau pulsant avec rang (Recrue → Mythique), barre animée (compte jusqu'à la valeur à l'ouverture, pulse en or près du prochain niveau), explosion de particules à la montée de niveau, 6 cartes de métiers avec barres animées, liste « débloque » du métier choisi (✔/✖), conseils de progression.

## Notes
- Sauvegarde v5 (lit v3 et v4). Config version 4 (nouvelles clés ajoutées automatiquement).
- Le HUD utilise `RegisterGuiLayersEvent.registerAboveAll` (API vérifiée dans les sources NeoForge) ; le reste de la couche Minecraft n'est toujours pas compilé ici. Les animations sont calculées à l'heure réelle (pas de test visuel en jeu).

# Émero 1.1.3

## Correctif : création / changement de mot de passe refusé
Cause : le serveur inversait l'ancien et le nouveau mot de passe à l'appel de `setPassword`. À la création, le « nouveau » mot de passe était donc une chaîne vide, toujours rejetée (« au moins 4 caractères »), quoi qu'on saisisse. Corrigé (le déverrouillage n'était pas concerné).
Interface : le bouton de création n'est plus grisé silencieusement ; il explique ce qui manque (longueur minimale, champs différents) et un compteur de caractères s'affiche. Le masquage des caractères est rendu plus robuste.

# Émero 1.1.2

## Correctif : impossible d'acheter des chunks
Cause : l'achat exige un terminal déverrouillé, mais l'onglet Propriété n'offrait aucun moyen de se déverrouiller (le bouton « Acheter » restait grisé, sans explication, tant qu'on n'était pas passé par Banque › Compte). Désormais, dans l'onglet Propriété, si le compte est verrouillé, un encart propose directement la saisie (ou la création) du mot de passe ; hors terminal, un message indique d'ouvrir un terminal à moins de 8 blocs. Le serveur sauvegarde aussi l'économie après chaque achat. La logique d'achat elle-même (prix, solde, protection) est couverte par les tests du cœur.

## Faillite imposée par les administrateurs
- Onglet Admin › Sanctions : choisir un joueur, « Imposer la faillite » (confirmation en deux clics) ou « Lever la faillite » ; l'état de la banque peut être imposé (Auto / Stable / Tension / Crise, remis en automatique au redémarrage).
- Commandes : `/emero admin bankrupt <joueur>`, `/emero admin pardon <joueur>`, `/emero admin bankstate <auto|stable|tension|crise>`.
- Une faillite imposée n'exige pas de patrimoine négatif ; dettes effacées, chunks saisis si nécessaire, interdit bancaire pour la durée configurée. Toutes les opérations sont journalisées.

## Interface
Lignes de marché zébrées avec barre de défilement, bandeau de notification coloré, graphiques encadrés, cartes à bordure, bouton « danger », sous-onglets Admin (Économie / Sanctions), correction du chevauchement texte/boutons de l'onglet Admin.

# Émero 1.1.1 — refonte visuelle

- Nouvelle palette sombre (fond, cartes à bordure, accent émeraude) et boutons à 4 états (principal, secondaire, ligne, pastille) avec survol et désactivation lisibles.
- En-tête avec solde en pastille, menu latéral à repère d'onglet, filet de séparation et barre d'état en bas ; numéro de version affiché.
- Textes alignés : paires « libellé … valeur » calées à gauche/à droite, cartes de statistiques à repère coloré, textes tronqués proprement (jamais de débordement), légende de la carte alignée sur la largeur réelle des mots.
- Écrans retouchés : Accueil, Compte (taux de dépôt/retrait, zone mot de passe séparée), Faillite, Propriété (colonne de synthèse), Niveaux (conseils en carte), Admin (tableau aligné).
- Aucune modification de la logique, des données ou du protocole réseau (compatible avec les mondes 1.1.0).
- Non vérifié visuellement en jeu (pas de client Minecraft ici) : si un texte déborde à une résolution donnée, envoyez-moi une capture.

# Émero 1.1.0

Mise à jour : niveaux d'XP, terminal bancaire à mot de passe, propriété privée, taxes foncières, faillite économique, marché/banque séparés.

## 1. Niveaux d'XP (onglet Niveaux + barre d'XP en jeu)
- XP pondéré par la difficulté : récolte/labour/cuisson (faible) < minerais communs/élevage < diamant, débris antiques, mobs hostiles < boss.
- Exploration : biomes et structures découverts rapportent de l'XP une seule fois.
- Anti-farm : chaque type d'action a une « chaleur » (demi-vie `xpHeatHalfLifeMs`) ; au-delà de `xpFreeActions` actions rapprochées l'XP décroît. Les blocs posés par un joueur ne rapportent rien.
- Courbe : `xpBase + xpLinear*n + xpQuad*n²` par niveau, niveau max `maxLevel`.
- Prime à chaque niveau : `levelRewardBase + levelRewardPerLevel*n`, x`levelMilestonePct`% tous les `levelMilestoneEvery` niveaux. `rewardTreasuryPct` % est pris sur le trésor de la banque s'il le peut, le reste est créé. Frein anti-inflation : primes réduites si la masse monétaire dépasse la référence, réduites de moitié si la banque est sous tension, suspendues en crise.

## 2. Terminal bancaire (bloc `emero:bank_terminal`)
Recette : fer/or/émeraude/coffre. Mot de passe personnel (PBKDF2, sel par joueur), verrouillage après `bankMaxAttempts` échecs, session expirant après `bankSessionSec`.

| Fonction | Touche K | Terminal |
|---|---|---|
| Marché (achat/vente), cours, courbes | oui | oui |
| Virements | plafonnés (`mobileTransferCap`/24 h) | sans plafond |
| Dépôt / retrait d'émeraudes | non | oui |
| Prêts, remboursements | non | oui |
| Achat/revente/abandon de chunks, arriérés de taxes | non | oui |
| Faillite volontaire, changement de mot de passe | non | oui |

## 3. Propriété privée (onglet Propriété)
- Prix d'un chunk = `landBase` × indice des prix × (1 + demande) × (1 + 5 % par chunk déjà possédé). La demande monte à l'achat, baisse à la vente et décroît seule.
- Règles par chunk, séparément pour inconnus et amis : Poser, Casser, Utiliser, Coffres, Entités ; explosions ; liste d'amis ; portée « ce chunk » ou « tous ».
- Taxes périodiques (`taxIntervalMs`) : `taxRateBps` de la valeur de marché, majorées selon la taille du domaine. Versées au trésor de la banque.
- Impayés : après `taxSeizeAfter` périodes manquées, le dernier chunk acheté est saisi.
- Les opérateurs (`landAdminBypass`) ignorent les protections.

## 4. Banque et marché séparés
Onglet Marché : boutique + courbes d'objets. Onglet Banque : cours de l'émeraude (suit l'indice des prix, écart achat/vente `currencySpreadBps`), compte, virements, prêts, faillite. L'émeraude n'est plus un objet du marché.
Le trésor de la banque démarre à 0 ; il est alimenté par la taxe de vente (`saleFeeBps`), les taxes foncières, les achats de terrains, les pénalités.

## 5. Faillite économique
- Banque : *stable* → *sous tension* (couverture des prêts < `tensionCoveragePct` %) → *crise* (couverture < `crisisCoveragePct` % ou prêts en défaut > `crisisDefaultPct` %), avec hystérésis. Tension : taux +`tensionRateAddBps`, primes /2. Crise : prêts et achats de terrain gelés, retraits limités à `crisisWithdrawLimit` émeraudes, primes suspendues.
- Joueur : faillite volontaire, ou automatique après `taxBankruptcyAfter` périodes de taxes manquées / prêt en retard de plus de `bankruptcyLateMs`. Dettes effacées, chunks saisis si nécessaire, interdit bancaire `bankruptcyDurationMs`.

## Commandes
`/emero [balance|pay|prices|shop|bank|land|level|history|help]`
`/emero admin [treasury|prices|loans|taxes|state|policy|set|audit|backup|issue <joueur|shop|bank> …|xp <joueur> <pts>|resetpass <joueur>|villagers]`

## Mise à jour d'un monde existant
Format de sauvegarde v4, lit les v3. Les soldes sont conservés ; l'émeraude sort du marché ; la banque repart à 0. Nouvelles clés de config ajoutées automatiquement (`configVersion` 3). Touche K par défaut : K (code GLFW 75).

## Avertissement de compilation
Le cœur (`emero.*`) est compilé et testé (`tests/T.java`, « TOUS OK »). La couche Minecraft (`fr.emero.mod.*`), les ressources et `build.gradle` n'ont PAS pu être compilés dans l'environnement de développement (pas d'accès à Maven/Gradle). API les plus risquées : paquets de titre (XpHud), masquage du champ mot de passe (EditBox, par réflexion avec repli en clair), `Holder.getRegisteredName`, `CropBlock.isMaxAge`, `NetherWartBlock.AGE`, `isCanceled()`. Pistons, feu, fluides et distributeurs ne sont pas encore filtrés par la protection des chunks.
