package emero;

import java.util.UUID;

/**
 * Système de niveaux. L'XP d'une action est pondéré par sa difficulté (table dans le module Minecraft)
 * puis atténué par une "chaleur" propre à chaque type d'action : répéter la même action en rafale
 * rapporte de moins en moins (anti-farm), la chaleur retombant avec le temps.
 *
 * Les primes de niveau sont versées par le trésor de la banque s'il en a les moyens (rewardTreasuryPct),
 * le reste est créé. Un frein anti-inflation réduit les primes quand la masse monétaire dépasse la
 * référence, et elles sont réduites/suspendues quand la banque est sous tension/en crise.
 */
public final class Xp {
   private Xp() {
   }

   public static final class Gain {
      public long centi;
      public int levelsGained;
      public int level;
      public long reward;
      public long fromTreasury;
      public boolean maxed;
      public String job;
      public long jobCenti;
      public int jobLevel;
      public int jobLevelsGained;
      public long jobReward;
      public double multiplier = 1.0;
   }

   /** Facteur appliqué aux primes, en bps (10000 = prime normale). */
   public static long rewardFactorBps(Economy e) {
      Config c = e.cfg;
      if (e.bankState >= 2) {
         return 0L;
      }

      long s = Economy.mulDiv(e.circulating(), 10000L, Math.max(1L, c.baselineSupply));
      long f = 10000L;
      if (s > 10000L) {
         long span = 30000L;
         f = 10000L - Math.min(span, s - 10000L) * (10000L - c.rewardMinBps) / span;
      }

      if (e.bankState == 1) {
         f = f / 2L;
      }

      return Math.max(0L, f);
   }

   public static Gain award(Economy e, UUID p, String key, double baseXp, long now) {
      synchronized (e) {
         Config c = e.cfg;
         Profile pr = e.profile(p);
         Gain g = new Gain();
         g.level = pr.level;
         double[] h = pr.heat.computeIfAbsent(key, k -> new double[]{0.0, now});
         double dt = Math.max(0L, now - (long)h[1]);
         h[0] = h[0] * Math.pow(0.5, dt / Math.max(1.0, c.xpHeatHalfLifeMs)) + 1.0;
         h[1] = now;
         double over = Math.max(0.0, h[0] - c.xpFreeActions);
         g.multiplier = 1.0 / (1.0 + over / Math.max(1.0, c.xpSoftActions));
         long centi = Math.round(baseXp * 100.0 * g.multiplier * c.xpGainPct / 100.0);
         String job = Jobs.jobOf(key);
         if (job != null) {
            g.job = job;
            g.jobCenti = Economy.mulDiv(centi, c.jobXpPct, 100L);
            long[] r = Jobs.add(e, p, job, g.jobCenti, now);
            g.jobLevelsGained = (int)r[0];
            g.jobReward = r[1];
            g.jobLevel = pr.jobLevel.getOrDefault(job, 0);
         }

         if (pr.level >= c.maxLevel) {
            g.maxed = true;
            return g;
         }

         g.centi = centi;
         if (g.centi <= 0L) {
            return g;
         }

         long nextXp = Math.addExact(pr.xpCenti, g.centi);
         pr.xpCenti = nextXp;
         int nl = Levels.levelFor(c, pr.xpCenti);

         while (pr.level < nl) {
            pr.level++;
            g.levelsGained++;
            long[] r = payReward(e, p, pr.level, now);
            g.reward += r[0];
            g.fromTreasury += r[1];
         }

         g.level = pr.level;
         return g;
      }
   }

   /** Prime annexe (métiers) : même financement et mêmes freins que les primes de niveau. Renvoie le montant versé. */
   static long payBonus(Economy e, UUID p, long gross, String note, long now) {
      synchronized (e) {
         long amt = Economy.mulDiv(gross, rewardFactorBps(e), 10000L);
         if (amt <= 0L) return 0L;
         long treasuryShare = Economy.mulDiv(amt, Economy.clamp(e.cfg.rewardTreasuryPct, 0L, 100L), 100L);
         long fromTreasury = Math.min(e.bankFunds, treasuryShare);
         long nextBank = Math.subtractExact(e.bankFunds, fromTreasury);
         long nextIssued = Math.addExact(e.issued, Math.subtractExact(amt, fromTreasury));
         long nextBalance = Math.addExact(e.balance(p), amt);
         e.ensure(p, now);
         e.bankFunds = nextBank;
         e.issued = nextIssued;
         e.accounts.put(p, nextBalance);
         e.rec(now, "LEVEL_REWARD", p, null, amt, note);
         return amt;
      }
   }

   /** Ajoute de l'XP sans chaleur (commande d'administration). */
   public static Gain grant(Economy e, UUID p, long xpPoints, long now) {
      synchronized (e) {
         Config c = e.cfg;
         Profile pr = e.profile(p);
         Gain g = new Gain();
         g.centi = Math.multiplyExact(xpPoints, 100L);
         pr.xpCenti = Math.max(0L, Math.addExact(pr.xpCenti, g.centi));
         int nl = Levels.levelFor(c, pr.xpCenti);

         while (pr.level < nl) {
            pr.level++;
            g.levelsGained++;
            long[] r = payReward(e, p, pr.level, now);
            g.reward += r[0];
         }

         g.level = pr.level;
         return g;
      }
   }

   private static long[] payReward(Economy e, UUID p, int level, long now) {
      Config c = e.cfg;
      long gross = Levels.reward(c, level);
      long amt = Economy.mulDiv(gross, rewardFactorBps(e), 10000L);
      if (amt <= 0L) {
         e.notice(p, "Niveau " + level + " atteint. Prime suspendue (économie sous tension).");
         return new long[]{0L, 0L};
      }

      long treasuryShare = Economy.mulDiv(amt, Economy.clamp(c.rewardTreasuryPct, 0L, 100L), 100L);
      long ft = Math.min(e.bankFunds, treasuryShare);
      long minted = Math.subtractExact(amt, ft);
      long nextBank = Math.subtractExact(e.bankFunds, ft);
      long nextIssued = Math.addExact(e.issued, minted);
      long nextBalance = Math.addExact(e.balance(p), amt);
      e.ensure(p, now);
      e.bankFunds = nextBank;
      e.issued = nextIssued;
      e.accounts.put(p, nextBalance);
      e.rec(now, "LEVEL_REWARD", p, null, amt, "niveau " + level + (ft > 0L ? " (dont " + ft + " du trésor)" : ""));
      return new long[]{amt, ft};
   }

   /**
    * Réinitialisation (administration). scope : "global" (XP et niveau), "jobs" (métiers) ou "tout" (les deux, plus les
    * découvertes d'exploration pour pouvoir les regagner). L'argent déjà versé n'est pas repris.
    */
   public static void reset(Economy e, UUID p, String scope) {
      synchronized (e) {
         Profile pr = e.profile(p);
         boolean g = scope.equals("global") || scope.equals("tout");
         boolean j = scope.equals("jobs") || scope.equals("tout");
         if (!g && !j) {
            throw new EmeroException("Portée inconnue : " + scope + " (global, jobs, tout).");
         }

         if (g) {
            pr.xpCenti = 0L;
            pr.level = 0;
         }

         if (j) {
            pr.jobXp.clear();
            pr.jobLevel.clear();
         }

         if (g && j) {
            pr.discovered.clear();
         }

         pr.heat.clear();
      }
   }

   /** {niveau, xpActuel(points), xpDébutNiveau, xpNiveauSuivant, niveauMax, primeSuivante(estimée)} */
   public static long[] info(Economy e, UUID p) {
      synchronized (e) {
         Config c = e.cfg;
         Profile pr = e.profile(p);
         int lvl = pr.level;
         long start = Levels.cumulative(c, lvl);
         long next = lvl >= c.maxLevel ? start : Levels.cumulative(c, lvl + 1);
         long reward = lvl >= c.maxLevel ? 0L : Levels.reward(c, lvl + 1) * rewardFactorBps(e) / 10000L;
         return new long[]{lvl, pr.xpCenti / 100L, start, next, c.maxLevel, reward};
      }
   }
}
