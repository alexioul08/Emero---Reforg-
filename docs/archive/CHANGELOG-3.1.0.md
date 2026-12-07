# Émero 3.1.0

## Entreprises de joueurs
- Création de sociétés avec frais d'enregistrement et nom unique.
- Trésorerie indépendante protégée par l'invariant monétaire du moteur.
- Apports et retraits du fondateur, avec prévalidation des soldes et des plafonds arithmétiques.
- Vente de ressources au marché pour le compte d'une entreprise par son fondateur ou ses salariés.
- Capital de 10 000 parts, ouverture du capital par le fondateur et investissements directs dans la trésorerie sociale. Le fondateur conserve au moins 10 % du capital.
- Embauche, modification des salaires, licenciement et paie périodique. Les salaires impayés deviennent des arriérés persistants, payés automatiquement lorsque la trésorerie est réalimentée.
- Distribution de dividendes au prorata des parts détenues.
- Statistiques cumulées de chiffre d'affaires, salaires et dividendes.
- Sauvegarde/restauration des sociétés, actionnaires, contrats, arriérés et trésoreries.

## Assurance
- Trois niveaux de couverture : Standard, Plus et Premium.
- Chaque niveau dispose de sa propre prime et de son taux de remboursement en cas de saisie d'un terrain.
- Migration automatique des anciennes souscriptions vers la formule Standard.

## Configuration
- Ajout des paramètres `companiesOn`, `companyCreateFee`, `companyPayrollEveryMs`, `companyMaxPerOwner`, `companyMaxEmployees`, `companyMinSalary` et `companyMinSharePrice`.
- Ajout des paramètres des formules Plus et Premium.
- Migration de configuration vers la version 8. Le format de sauvegarde du monde reste compatible : les nouvelles données utilisent des enregistrements versionnés dans l'extension Extras existante.

## Commandes
- `/emero entreprise liste|creer|info|depot|retrait|embaucher|salaire|licencier|parts|investir|dividendes|vendre`
- `/emero assurance souscrire [standard|plus|premium]|statut|resilier`

## Validation
- Moteur économique indépendant : 56 tests automatisés réussis.
- Compilation NeoForge et test en jeu à confirmer par le workflow CI puis par un lancement réel sur un serveur Minecraft 26.3.
