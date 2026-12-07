# Émero Reforgé 1.0.0

Mod NeoForge pour **Minecraft 26.3 / NeoForge 26.3.0.119 / Java 25** (identifiant technique `emero`, inchangé : les sauvegardes existantes restent lisibles).

Économie persistante côté serveur (comptes, banque, marché, entreprises, terrains, métiers) et **Reforgé** : quêtes, Pass saisonnier gratuit de 50 paliers, casier de cosmétiques, objets vanilla et reliques évolutives.

## Utilisation
- Touches dédiées, **toutes modifiables** dans Options > Contrôles : **K** hub, **J** quêtes, **B** Pass, **V** casier, **N** banque et économie. La rangée de boutons au-dessus de l'inventaire (Émero, Quêtes, Pass, Casier) donne le même accès. Aucun terminal ni commande n'est nécessaire (le terminal reste requis pour les opérations bancaires sensibles).
- Commandes : `/emero hub [quetes|saison|casier|progression]`.
- Les animations se désactivent dans le hub (« Animations : non »).

## Pass saisonnier
50 paliers par saison : 20 cosmétiques propres à Émero, 9 objets vanilla (pain, fer, carottes dorées, diamants, fioles d'expérience, pommes dorées, débris de netherite, totem), titres, emblèmes et Émeris. Les récompenses non récupérées restent récupérables après la saison.

## Casier
8 emplacements : Aura, Cape, Cadre de nom, Chapeau, Sac à dos, Armure (4 pièces), Emote, Thème. On équipe ce qu'on possède ; le serveur valide. Le **thème** équipé recolore l'interface. Deux **reliques évolutives** (Pioche et Lame d'Émero) changent de stade avec le niveau général.

## État de réalisation (honnêteté)
Voir `CHANGELOG-1.0.0.md` : données, serveur, réseau, interface et persistance sont écrits et le noyau est testé ; le rendu en jeu des cosmétiques portés (capes, chapeaux, sacs, armures, auras, emotes) n'est **pas** encore implémenté.

Les anciens documents sont dans `docs/archive/`.
