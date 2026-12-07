package emero;

/**
 * Configuration d'Émero. Tous les champs publics non statiques sont lus/écrits
 * par ConfigIO (long, int ou String uniquement). Les "booléens" sont des entiers 0/1.
 */
public class Config {
   // ---- Monnaie ----
   public String currencySingular = "Émero";
   public String currencyPlural = "Émeri";
   public String symbol = "Ɇ";
   /** Valeur nominale d'une émeraude (le cours réel flotte autour de cette valeur). */
   public long parity = 100L;
   /** Budget initial de la boutique. 0 : l'économie démarre vide (1.1.0). */
   public long shopBudget = 0L;
   public long baselineSupply = 20000L;
   public long priceIntervalTicks = 1200L;
   public long autosaveTicks = 6000L;
   public int configVersion = 8;

   // ---- Villageois ----
   public String villagerMode = "BLOCK_EMERALD_RESULT";
   public String blockedVillagerResults = "minecraft:emerald";

   // ---- Marché ----
   public long spreadBps = 1000L;
   public long maxStepBps = 500L;
   public long tradeStepBps = 200L;
   public long flowKeepPct = 50L;
   public long historyIntervalMs = 600000L;
   public long supplySensBps = 2000L;
   public long maxSupplyAdjBps = 2000L;
   public long historyRetentionMs = 2592000000L;
   /** Taxe sur les ventes des joueurs à la boutique (versée au trésor de la banque). */
   public long saleFeeBps = 300L;
   /** Part du trésor que la banque peut avancer à la boutique quand sa caisse est vide. */
   public long shopRefinancePct = 50L;

   // ---- Cours de l'émeraude (monnaie indexée) ----
   /** Poids de l'indice des prix dans le cours de l'émeraude (10000 = plein effet). */
   public long emeraldIndexWeightBps = 10000L;
   /** Écart de change appliqué de part et d'autre du cours moyen (100 = 1 %). */
   public long emeraldSpreadBps = 100L;
   /** Variation maximale du cours autour de la parité (2500 = ±25 %). */
   public long emeraldMaxSwingBps = 2500L;
   /** Variation maximale du cours à chaque actualisation (250 = 2,5 %). */
   public long emeraldMaxStepBps = 250L;
   /** 1 : seuls les émeraudes issues du minage peuvent être déposées. */
   public long minedEmeraldsOnly = 1L;

   // ---- Prêts ----
   public long reserveRatioPct = 20L;
   public long globalLoanCap = 200000L;
   public long playerLoanCap = 50000L;
   public long loanRateBps = 1000L;
   public int maxInstallments = 10;
   public long installmentIntervalMs = 86400000L;
   public long graceMs = 86400000L;
   public long penaltyBps = 500L;
   public long maxPenaltyBps = 2000L;

   // ---- Accès : touche K (mobile) et terminal bancaire ----
   /** Plafond de virements sur 24 h depuis la touche K (illimité au terminal). */
   public long mobileTransferCap = 2000L;
   public long bankSessionSec = 300L;
   public long bankMaxAttempts = 3L;
   public long bankLockSec = 300L;
   public int passMinLen = 4;

   // ---- Niveaux / XP ----
   public long xpBase = 80L;
   public long xpLinear = 40L;
   public long xpQuad = 2L;
   public int maxLevel = 100;
   /** Multiplicateur global des gains d'XP, en pourcent. */
   public long xpGainPct = 100L;
   public long levelRewardBase = 60L;
   public long levelRewardPerLevel = 12L;
   public long levelMilestoneEvery = 10L;
   public long levelMilestonePct = 300L;
   /** Part de la prime financée par le trésor de la banque s'il a les fonds (le reste est émis). */
   public long rewardTreasuryPct = 30L;
   /** Plancher du frein anti-inflation sur les primes (bps de la prime normale). */
   public long rewardMinBps = 2500L;
   public long xpHeatHalfLifeMs = 600000L;
   public long xpFreeActions = 20L;
   public long xpSoftActions = 40L;

   // ---- Propriété privée ----
   public long landBase = 2000L;
   public long landSizeStepBps = 500L;
   public long landSizeMaxBps = 20000L;
   public long landDemandStepBps = 100L;
   public long landDemandMaxBps = 5000L;
   public long landDemandHalfLifeMs = 86400000L;
   public long landSellBackPct = 60L;
   public long landMaxPerPlayer = 64L;
   /** 1 : les opérateurs ignorent les protections de chunk. */
   public long landAdminBypass = 1L;
   /** Rayon (en chunks) autour du joueur dans lequel il peut acheter depuis un terminal. */
   public long landBuyRadius = 4L;

   // ---- Taxes foncières ----
   public long taxIntervalMs = 86400000L;
   public long taxRateBps = 100L;
   public long taxSizeStepBps = 500L;
   public long taxSizeMaxBps = 20000L;
   /** Nombre de périodes impayées consécutives avant saisie d'un chunk. */
   public long taxSeizeAfter = 3L;
   public long seizeValuePct = 70L;

   // ---- Faillite ----
   public long taxBankruptcyAfter = 6L;
   public long bankruptcyLateMs = 604800000L;
   public long bankruptcyDurationMs = 604800000L;
   public long tensionCoveragePct = 15L;
   public long crisisCoveragePct = 5L;
   public long crisisDefaultPct = 30L;
   public long tensionRateAddBps = 500L;
   public long crisisWithdrawLimit = 10L;

   // ---- Métiers (1.2.0) ----
   /** XP de métier = XP d'action x ce pourcentage. */
   public long jobXpPct = 100L;
   public long jobBase = 40L;
   public long jobLinear = 25L;
   public long jobQuad = 1L;
   public int jobMaxLevel = 50;
   public long jobRewardBase = 20L;
   public long jobRewardPerLevel = 6L;
   /** 1 : les niveaux de métier requis bloquent l'achat de certains objets. */
   public long jobRequirements = 1L;
   /** Niveau global minimal pour acheter son premier chunk, puis +landLevelPerChunk par chunk au-delà du 4e. */
   public long landMinLevel = 2L;
   public long landLevelPerChunk = 1L;

   // ---- Hyperinflation (faillite de la banque) ----
   // ---- Fonctions expérimentales (0 = désactivé) ----
   public long expEventsOn = 0L;
   public long expEventEveryMs = 1800000L;
   public long expEventForMs = 600000L;
   public long expSavingsOn = 0L;
   public long expSavingsBps = 50L;
   public long expSavingsEveryMs = 3600000L;
   public long expSavingsCap = 100000L;

   // ---- 2.2 (0 = désactivé) ----
   public long expSalaryOn = 0L;
   public long expSalaryPerLevel = 20L;
   public long expSalaryEveryMs = 3600000L;
   public long expStocksOn = 0L;
   public long expRankOn = 0L;
   public long expRankEveryMs = 604800000L;
   public long expRankPrize = 5000L;
   public long expWealthOn = 0L;
   public long expWealthThreshold = 1000000L;
   public long expWealthBps = 50L;
   public long expWealthEveryMs = 86400000L;
   public long expInsureOn = 0L;
   public long expInsureCost = 500L;
   public long expInsureEveryMs = 86400000L;
   public long expInsurePayoutPct = 50L;
   public long expAuctionOn = 0L;
   public long expAuctionFeeBps = 500L;
   public long expAuctionMaxMs = 86400000L;
   public long expOrdersOn = 0L;
   public long expOrderEveryMs = 1800000L;
   public long expRentOn = 0L;
   public long expRentEveryMs = 86400000L;
   public long expChequeOn = 0L;

   // ---- Entreprises (3.1.0) ----
   /** 1 : active les sociétés de joueurs, leurs parts, salariés et dividendes. */
   public long companiesOn = 1L;
   /** Frais de création d'une entreprise, versés au trésor bancaire. */
   public long companyCreateFee = 5000L;
   /** Période entre deux échéances de salaire. */
   public long companyPayrollEveryMs = 86400000L;
   public long companyMaxPerOwner = 2L;
   public long companyMaxEmployees = 10L;
   public long companyMinSalary = 100L;
   /** Prix minimal d'une part, en centi-Émeri. */
   public long companyMinSharePrice = 100L;

   // ---- Assurance à formules (3.1.0) ----
   public long expInsurePlusCost = 1000L;
   public long expInsurePlusPayoutPct = 75L;
   public long expInsurePremiumCost = 2000L;
   public long expInsurePremiumPayoutPct = 100L;

   public boolean expEvents() {
      return this.expEventsOn != 0L;
   }

   public boolean expSavingsOn() {
      return this.expSavingsOn != 0L;
   }

   /** Hausse des prix (bps) par heure tant que la banque est en faillite. */
   public long inflCrisisPerHourBps = 2500L;
   public long inflTensionPerHourBps = 200L;
   public long inflTensionCapBps = 3000L;
   /** Plafond de l'inflation : 100000 bps = prix x11. */
   public long inflMaxBps = 100000L;
   /** Demi-vie du retour à la normale une fois la banque rétablie. */
   public long inflHalfLifeMs = 21600000L;
}
