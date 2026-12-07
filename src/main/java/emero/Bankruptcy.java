package emero;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Faillites.
 *
 * Joueur : déclenchée automatiquement si (un prêt est en retard depuis plus de bankruptcyLateMs OU
 * taxBankruptcyAfter périodes de taxes consécutives sont impayées) ET que le patrimoine net est négatif.
 * Elle peut aussi être demandée volontairement (terminal) tant que le patrimoine net est négatif.
 * Liquidation : solde -> arriérés/prêts, puis saisie des chunks, puis effacement du reste.
 * Le joueur est ensuite "interdit bancaire" (ni prêt, ni terrain) pendant bankruptcyDurationMs.
 *
 * Banque : état 0 stable / 1 sous tension / 2 crise, selon la liquidité (réserves d'émeraudes face aux
 * prêts en cours) et le taux de prêts en défaut. Effets : primes réduites/suspendues, prêts plus chers
 * puis suspendus, retraits plafonnés, immobilier gelé, cours de l'émeraude relevé.
 */
public final class Bankruptcy {
   private Bankruptcy() {
   }

   public static long netWorth(Economy e, UUID p) {
      synchronized (e) {
         return e.balance(p) - e.playerOwed(p) - e.profile(p).taxArrears;
      }
   }

   /** Liquidité en % : valeur des émeraudes en réserve rapportée aux prêts en cours (100 sans prêt). */
   public static long coveragePct(Economy e) {
      synchronized (e) {
         long loans = e.outstandingPrincipal();
         if (loans <= 0L) {
            return 100L;
         }

         return Math.min(100L, Economy.mulDiv(Economy.mulDiv(e.emeralds, e.emeraldMid(), 1L), 100L, loans));
      }
   }

   public static long defaultPct(Economy e) {
      synchronized (e) {
         long total = e.outstandingPrincipal();
         if (total <= 0L) {
            return 0L;
         }

         long late = 0L;

         for (Loan l : e.lateLoans()) {
            late += l.principalRemaining;
         }

         return late * 100L / total;
      }
   }

   public static void updateState(Economy e) {
      Config c = e.cfg;
      long cov = coveragePct(e);
      long def = defaultPct(e);
      int target = 0;
      if (e.bankOverride >= 0) {
         if (e.bankOverride != e.bankState) {
            e.rec(System.currentTimeMillis(), "BANK_STATE", null, null, e.bankOverride, "état de la banque imposé : " + e.bankOverride);
            e.bankState = e.bankOverride;
         }

         return;
      }

      if (cov < c.crisisCoveragePct || def >= c.crisisDefaultPct) {
         target = 2;
      } else if (cov < c.tensionCoveragePct) {
         target = 1;
      }

      if (target < e.bankState) {
         // hystérésis : on ne sort d'un état qu'avec une marge
         boolean leave2 = cov >= c.crisisCoveragePct + 3L && def < c.crisisDefaultPct - 5L;
         boolean leave1 = cov >= c.tensionCoveragePct + 3L;
         if (e.bankState == 2 && !leave2) {
            target = 2;
         } else if (e.bankState == 1 && !leave1) {
            target = 1;
         } else if (e.bankState == 2 && target == 0 && !leave1) {
            target = 1;
         }
      }

      if (target != e.bankState) {
         e.rec(System.currentTimeMillis(), "BANK_STATE", null, null, target, "état de la banque : " + target);
         e.bankState = target;
      }
   }

   public static void process(Economy e, long now) {
      synchronized (e) {
         updateState(e);
         List<UUID> ids = new ArrayList<>(e.profiles.keySet());

         for (UUID p : ids) {
            Profile pr = e.profile(p);
            if (pr.bankruptUntil != 0L && pr.bankruptUntil <= now) {
               pr.bankruptUntil = 0L;
               e.notice(p, "Vous êtes réhabilité : prêts et achats de terrain de nouveau possibles.");
            }

            if (!pr.bankrupt(now) && triggered(e, p, now) && netWorth(e, p) < 0L) {
               declare(e, p, now, false);
            }
         }
      }
   }

   private static boolean triggered(Economy e, UUID p, long now) {
      Profile pr = e.profile(p);
      if (pr.missedPeriods >= e.cfg.taxBankruptcyAfter) {
         return true;
      }

      for (Loan l : e.loans.values()) {
         if (l.owner.equals(p) && l.status == Loan.Status.LATE && l.lateSince > 0L && now - l.lateSince >= e.cfg.bankruptcyLateMs) {
            return true;
         }
      }

      return false;
   }

   public static void declare(Economy e, UUID p, long now, boolean voluntary) {
      declare(e, p, now, voluntary, false);
   }

   /**
    * Hyperinflation : tant que la banque est en faillite (état 2), les prix montent d'heure en heure ; sous tension
    * elle dérive légèrement ; une fois la banque rétablie l'inflation retombe avec une demi-vie.
    */
   static void inflate(Economy e, long now) {
      synchronized (e) {
         Config c = e.cfg;
         if (e.lastInflMs == 0L) {
            e.lastInflMs = now;
            return;
         }

         long dt = Math.max(0L, Math.min(now - e.lastInflMs, 6L * 3600000L));
         e.lastInflMs = now;
         double hours = dt / 3600000.0;
         if (e.bankState >= 2) {
            e.inflationBps = Math.min(c.inflMaxBps, e.inflationBps + Math.round(c.inflCrisisPerHourBps * hours));
         } else if (e.bankState == 1 && e.inflationBps < c.inflTensionCapBps) {
            e.inflationBps = Math.min(c.inflTensionCapBps, e.inflationBps + Math.round(c.inflTensionPerHourBps * hours));
         } else if (e.inflationBps > 0L) {
            e.inflationBps = (long)(e.inflationBps * Math.pow(0.5, dt / (double)Math.max(1L, c.inflHalfLifeMs)));
         }
      }
   }

   /** Fin anticipée d'une faillite (administrateur). Renvoie vrai si le joueur était en faillite. */
   public static boolean pardon(Economy e, UUID p, long now) {
      synchronized (e) {
         Profile pr = e.profile(p);
         boolean was = pr.bankrupt(now);
         pr.bankruptUntil = 0L;
         if (was) {
            e.rec(now, "BANK_PARDON", p, null, 0L, "faillite levée par un administrateur");
            e.notice(p, "Un administrateur a levé votre interdit bancaire.");
         }

         return was;
      }
   }

   /** force : faillite imposée par un administrateur (sans exiger un patrimoine négatif). */
   public static void declare(Economy e, UUID p, long now, boolean voluntary, boolean force) {
      synchronized (e) {
         Profile pr = e.profile(p);
         if (pr.bankrupt(now)) {
            throw new EmeroException(force ? "Ce joueur est déjà en faillite." : "Vous êtes déjà en faillite.");
         }

         if (!force && netWorth(e, p) >= 0L) {
            throw new EmeroException("Vous êtes solvable : remboursez vos dettes au lieu de déclarer faillite.");
         }

         long debtBefore = e.playerOwed(p) + pr.taxArrears;
         // 1) le solde rembourse d'abord les arriérés puis les prêts
         long a = Math.min(e.balance(p), pr.taxArrears);
         if (a > 0L) {
            e.debit(p, a);
            e.bankFunds += a;
            pr.taxArrears -= a;
            e.rec(now, "TAX", p, null, a, "liquidation");
         }

         for (Loan l : new ArrayList<>(e.loans.values())) {
            if (l.owner.equals(p) && l.status != Loan.Status.PAID) {
               long x = Math.min(e.balance(p), l.owed());
               if (x > 0L) {
                  e.pay(l, x, now, "REPAY");
               }
            }
         }

         // 2) saisie des terrains tant qu'il reste des dettes
         while ((pr.taxArrears > 0L || e.playerOwed(p) > 0L) && Land.owned(e, p) > 0) {
            long v = Land.seizeValue(e);
            Claim last = null;

            for (Claim cl : e.claims.values()) {
               if (cl.owner.equals(p) && (last == null || cl.boughtMs >= last.boughtMs)) {
                  last = cl;
               }
            }

            e.claims.remove(last.key);
            e.rec(now, "LAND_SEIZE", p, null, v, "chunk " + last.key.x() + ", " + last.key.z() + " (faillite)");
            long rest = v;
            long t = Math.min(rest, pr.taxArrears);
            pr.taxArrears -= t;
            rest -= t;

            for (Loan l : e.loans.values()) {
               if (rest > 0L && l.owner.equals(p) && l.status != Loan.Status.PAID) {
                  long y = Math.min(rest, l.owed());
                  e.settle(l, y);
                  rest -= y;
               }
            }
         }

         // 3) effacement du solde restant
         long wo = pr.taxArrears;

         for (Loan l : e.loans.values()) {
            if (l.owner.equals(p) && l.status != Loan.Status.PAID) {
               wo += l.owed();
               l.principalRemaining = 0L;
               l.interestRemaining = 0L;
               l.status = Loan.Status.PAID;
               l.lateSince = 0L;
            }
         }

         pr.taxArrears = 0L;
         pr.missedPeriods = 0;
         e.writtenOff += wo;
         if (wo > 0L) {
            e.rec(now, "WRITE_OFF", p, null, wo, "dettes effacées");
         }

         pr.bankruptUntil = now + e.cfg.bankruptcyDurationMs;
         pr.bankruptCount++;
         e.rec(now, "BANKRUPT", p, null, debtBefore, force ? "faillite imposée par un administrateur" : (voluntary ? "faillite volontaire" : "faillite automatique"));
         e.notice(p, "Faillite prononcée (" + (force ? "par un administrateur" : (voluntary ? "volontaire" : "automatique")) + ") : dettes effacées, interdit bancaire pendant "
            + e.cfg.bankruptcyDurationMs / 3600000L + " h.");
      }
   }
}
