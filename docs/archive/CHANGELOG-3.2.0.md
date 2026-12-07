# Émero 3.2.0 — refonte de l’interface

## Direction visuelle Nexus (itération de refonte)
- Palette nocturne bleu pétrole / ardoise, surfaces plus contrastées et accents lumineux par espace.
- Châssis de fenêtre retravaillé : bandeau de marque, indicateur de connexion animé, portefeuille mis en évidence et navigation latérale élargie.
- Cartes de statistiques et raccourcis d’accueil redessinés avec hiérarchie visuelle renforcée.
- Terminal bancaire remplacé par un modèle 3D composé (socle, corps, écran en façade et pavé de saisie).
- Écran du terminal animé par une texture à quatre images.


## Identité visuelle
- Refonte du cadre de fenêtre : bandeau supérieur, navigation latérale, titres de section, cartes, séparateurs et barre de statut.
- Palette commune sombre avec couleurs d’accent propres aux sept onglets : émeraude, cuivre, bleu, turquoise, vert, violet et rouge.
- Boutons primaires, secondaires, destructifs, sélecteurs et sous-onglets harmonisés avec le thème de la page active.
- Fenêtre plus large et plus haute, avec une disposition qui exploite mieux l’espace du client.

## Banque et assurance
- Ajout du sous-onglet Assurance dans Banque.
- Comparaison visuelle des trois formules, avec prime périodique, taux de remboursement et état actif.
- Souscription, changement de formule et résiliation depuis l’interface.

## Entreprises
- Nouvel onglet Entreprises avec trois espaces : Vue générale, Investir et Équipe.
- Vue générale : liste des sociétés, rôle du joueur, trésorerie et statistiques, dépôt/retrait, offre de parts, dividendes et vente d’objets au profit de l’entreprise.
- Investir : liste des offres publiques, prix de la part, disponibilité, estimation du coût et achat de parts.
- Équipe : sélection d’une entreprise, embauche, consultation des salaires et arriérés, modification de salaire et licenciement ; la liste du personnel défile au-delà de sept membres.
- Les détails de rémunération sont privés : le fondateur et l’administration reçoivent l’équipe complète ; un salarié ne reçoit que son propre contrat.
- Extension du snapshot réseau pour transmettre au client les paramètres d’assurance, les sociétés et les contrats salariés.
- Actions `insure` et `company` raccordées aux services serveur existants ; les contrôles d’accès et validations restent côté serveur.

## Mouvement et retours visuels
- Révélation générale à l’ouverture de l’interface.
- Balayage d’accent lors des changements d’onglet et marqueurs de survol accordés à la couleur de la page.
- Toasts d’action intégrés à la barre d’état.
- HUD d’expérience : panneau animé, barre XP avec reflet, gains flottants, bannière de montée de niveau avec rang/prime, bannières de métier et particules.

## Validation
- Moteur économique autonome : **56 tests réussis, 0 échec**, compilés et exécutés localement avec `javac` 21.
- Analyse syntaxique de tous les fichiers Java de l'adaptateur `fr.emero.mod` effectuée avec `javac` ; aucune erreur de syntaxe Java détectée. Une erreur de parenthèse dans l'arbre de commandes Entreprise a été corrigée.
- La compilation complète NeoForge, qui requiert JDK 25 et les dépendances Minecraft/NeoForge, et le test réel en jeu restent à effectuer.

### Correctifs Nexus — refonte de lisibilité
- Réorganisation de l'en-tête, de la navigation latérale et de la zone de contenu pour éviter les chevauchements.
- Suppression du rendu de boutons Minecraft sous les composants Nexus : les widgets conservent leurs zones de clic, tandis que le rendu est entièrement personnalisé.
- Réduction des cadres, du quadrillage et des accents décoratifs ; cartes d'accueil simplifiées et informations mieux hiérarchisées.
- Suppression du doublage artificiel de certains textes.
- Terminal bancaire : modèle rendu comme un volume cubique opaque et textures de faces entièrement opaques afin d'empêcher les lignes de vue à travers le bloc.
- Correction de la propriété d'orientation du terminal (`EnumProperty<Direction>`) et de la visibilité de `getStateForPlacement`.
- Correction du nom du JAR affiché par `build.bat` (3.2.0).


### Correctif de mise en page Nexus
- Les libellés de navigation sont désormais redessinés au-dessus des zones de clic afin que l'onglet sélectionné reste visible.
- Espacement vertical de la navigation adapté à la hauteur de l'écran ; métadonnées de version masquées sur les fenêtres trop basses pour éviter les chevauchements.
- Raccourcis du tableau de bord resserrés verticalement pour limiter les débordements.
