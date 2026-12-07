package emero;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Propriété privée : achat/vente de chunks, règles d'accès, taxes foncières. */
public final class Land {
   private Land() {
   }

   // ------------------------------------------------------------------ prix

   /** Prix de marché d'un chunk (avant coefficient de taille) : suit l'indice des prix et la demande. */
   public static long marketLand(Economy e) {
      synchronized (e) {
         Config c = e.cfg;
         long idx = Math.max(1000L, e.priceIndex());
         long v = c.landBase * idx / 10000L;
         v = v * (10000L + Economy.clamp(e.landDemandBps, 0L, c.landDemandMaxBps)) / 10000L;
         return Math.max(1L, v);
      }
   }

   public static int owned(Economy e, UUID p) {
      synchronized (e) {
         int n = 0;

         for (Claim c : e.claims.values()) {
            if (c.owner.equals(p)) {
               n++;
            }
         }

         return n;
      }
   }

   /** Niveau global requis pour acheter le prochain chunk de p. */
   public static long requiredLevel(Economy e, UUID p) {
      synchronized (e) {
         Config c = e.cfg;
         return c.landMinLevel + Math.max(0L, owned(e, p) - 3L) * c.landLevelPerChunk;
      }
   }

   /** Prix du prochain chunk de p : chaque chunk déjà possédé renchérit le suivant. */
   public static long purchasePrice(Economy e, UUID p) {
      synchronized (e) {
         Config c = e.cfg;
         long coef = 10000L + Math.min((long)owned(e, p) * c.landSizeStepBps, c.landSizeMaxBps);
         return Math.max(1L, marketLand(e) * coef / 10000L);
      }
   }

   /** Taxe par période pour un chunk quand le joueur en possède n au total : les grands domaines paient plus. */
   public static long taxPerChunk(Economy e, int n) {
      synchronized (e) {
         Config c = e.cfg;
         long base = marketLand(e) * c.taxRateBps / 10000L;
         long coef = 10000L + Math.min(Math.max(0L, n - 1L) * c.taxSizeStepBps, c.taxSizeMaxBps);
         return Math.max(1L, base * coef / 10000L);
      }
   }

   public static long taxDue(Economy e, UUID p) {
      synchronized (e) {
         int n = owned(e, p);
         return n == 0 ? 0L : n * taxPerChunk(e, n);
      }
   }

   public static long sellBackValue(Economy e) {
      return marketLand(e) * e.cfg.landSellBackPct / 100L;
   }

   public static long seizeValue(Economy e) {
      return marketLand(e) * e.cfg.seizeValuePct / 100L;
   }

   static void decayDemand(Economy e, long now) {
      if (e.lastDemandMs == 0L) {
         e.lastDemandMs = now;
         return;
      }

      long dt = Math.max(0L, now - e.lastDemandMs);
      e.lastDemandMs = now;
      if (e.landDemandBps > 0L) {
         e.landDemandBps = (long)(e.landDemandBps * Math.pow(0.5, dt / (double)Math.max(1L, e.cfg.landDemandHalfLifeMs)));
      }
   }

   private static void bump(Economy e, int dir) {
      e.landDemandBps = Economy.clamp(e.landDemandBps + dir * e.cfg.landDemandStepBps, 0L, e.cfg.landDemandMaxBps);
   }

   // ------------------------------------------------------------------ consultation

   public static Claim at(Economy e, String dim, int cx, int cz) {
      synchronized (e) {
         return e.claims.get(new Claim.Key(dim, cx, cz));
      }
   }

   /** Vrai si who peut faire l'action flag à cet endroit (chunk libre = autorisé). */
   public static boolean allowed(Economy e, UUID who, String dim, int cx, int cz, int flag) {
      synchronized (e) {
         Claim c = e.claims.get(new Claim.Key(dim, cx, cz));
         return c == null || c.allows(who, flag);
      }
   }

   public static List<Claim> claimsOf(Economy e, UUID p) {
      synchronized (e) {
         List<Claim> r = new ArrayList<>();

         for (Claim c : e.claims.values()) {
            if (c.owner.equals(p)) {
               r.add(c);
            }
         }

         return r;
      }
   }

   // ------------------------------------------------------------------ transactions

   public static Claim buy(Economy e, String req, UUID p, String dim, int cx, int cz, long now) {
      synchronized (e) {
         Config c = e.cfg;
         Claim.Key k = new Claim.Key(dim, cx, cz);
         Claim ex = e.claims.get(k);
         if (ex != null) {
            throw new EmeroException(ex.owner.equals(p) ? "Ce chunk est déjà à vous." : "Ce chunk appartient à " + e.nameOf(ex.owner) + ".");
         }

         if (e.profile(p).bankrupt(now)) {
            throw new EmeroException("Vous êtes en faillite : achat de terrain interdit.");
         }

         if (e.bankState >= 2) {
            throw new EmeroException("Marché immobilier gelé : la banque est en crise.");
         }

         long need = requiredLevel(e, p);
         if (e.profile(p).level < need) {
            throw new EmeroException("Niveau " + need + " requis pour acheter un chunk de plus (vous : " + e.profile(p).level + ").");
         }

         if (owned(e, p) >= c.landMaxPerPlayer) {
            throw new EmeroException("Limite de " + c.landMaxPerPlayer + " chunks atteinte.");
         }

         long price = purchasePrice(e, p);
         if (e.balance(p) < price) {
            throw new EmeroException("Solde insuffisant : ce chunk coûte " + Money.format(price, c.symbol) + ".");
         }

         e.claimReq(req);
         e.debit(p, price);
         e.bankFunds += price;
         Claim cl = new Claim(k, p, now, price);
         e.claims.put(k, cl);
         bump(e, 1);
         e.rec(now, "LAND_BUY", p, null, price, "chunk " + cx + ", " + cz);
         return cl;
      }
   }

   private static Claim own(Economy e, UUID p, String dim, int cx, int cz) {
      Claim cl = e.claims.get(new Claim.Key(dim, cx, cz));
      if (cl == null || !cl.owner.equals(p)) {
         throw new EmeroException("Ce chunk ne vous appartient pas.");
      }

      return cl;
   }

   /** Revente à la banque, au prix de marché moins la décote, dans la limite du trésor. */
   public static long sell(Economy e, String req, UUID p, String dim, int cx, int cz, long now) {
      synchronized (e) {
         Claim cl = own(e, p, dim, cx, cz);
         long v = sellBackValue(e);
         if (e.bankFunds < v) {
            throw new EmeroException("Le trésor de la banque ne peut pas racheter ce chunk (" + Money.format(v, e.cfg.symbol) + " nécessaires). Vous pouvez l'abandonner.");
         }

         e.claimReq(req);
         e.claims.remove(cl.key);
         e.bankFunds -= v;
         e.credit(p, v, now);
         bump(e, -1);
         e.rec(now, "LAND_SELL", p, null, v, "chunk " + cx + ", " + cz);
         return v;
      }
   }

   public static void abandon(Economy e, String req, UUID p, String dim, int cx, int cz, long now) {
      synchronized (e) {
         Claim cl = own(e, p, dim, cx, cz);
         e.claimReq(req);
         e.claims.remove(cl.key);
         bump(e, -1);
         e.rec(now, "LAND_ABANDON", p, null, 0L, "chunk " + cx + ", " + cz);
      }
   }

   // ------------------------------------------------------------------ règles

   /** who : 0 inconnus, 1 amis. all : applique à tous les chunks du joueur. */
   public static int setRules(Economy e, UUID p, String dim, int cx, int cz, int who, int mask, boolean all) {
      synchronized (e) {
         mask &= Claim.ALL;
         List<Claim> targets = new ArrayList<>();
         if (all) {
            targets.addAll(claimsOf(e, p));
         } else {
            targets.add(own(e, p, dim, cx, cz));
         }

         for (Claim cl : targets) {
            if (who == 0) {
               cl.publicFlags = mask;
            } else {
               cl.trustedFlags = mask;
            }
         }

         return targets.size();
      }
   }

   public static void setExplosions(Economy e, UUID p, String dim, int cx, int cz, boolean on, boolean all) {
      synchronized (e) {
         if (all) {
            for (Claim cl : claimsOf(e, p)) {
               cl.explosions = on;
            }
         } else {
            own(e, p, dim, cx, cz).explosions = on;
         }
      }
   }

   public static void trust(Economy e, UUID p, UUID friend, String dim, int cx, int cz, boolean add, boolean all) {
      synchronized (e) {
         if (friend.equals(p)) {
            throw new EmeroException("Vous êtes déjà propriétaire.");
         }

         List<Claim> targets = new ArrayList<>();
         if (all) {
            targets.addAll(claimsOf(e, p));
         } else {
            targets.add(own(e, p, dim, cx, cz));
         }

         for (Claim cl : targets) {
            if (add) {
               cl.trusted.add(friend);
            } else {
               cl.trusted.remove(friend);
            }
         }
      }
   }

   // ------------------------------------------------------------------ taxes foncières

   public static void processTaxes(Economy e, long now) {
      synchronized (e) {
         Config c = e.cfg;
         if (e.lastTaxMs == 0L) {
            e.lastTaxMs = now;
            return;
         }

         long iv = Math.max(1000L, c.taxIntervalMs);
         long periods = (now - e.lastTaxMs) / iv;
         if (periods <= 0L) {
            return;
         }

         if (periods > 30L) {
            periods = 30L;
            e.lastTaxMs = now;
         } else {
            e.lastTaxMs += periods * iv;
         }

         for (long k = 0; k < periods; k++) {
            Set<UUID> owners = new LinkedHashSet<>();

            for (Claim cl : e.claims.values()) {
               owners.add(cl.owner);
            }

            for (UUID p : owners) {
               chargeOwner(e, p, now);
            }
         }
      }
   }

   private static void chargeOwner(Economy e, UUID p, long now) {
      Config c = e.cfg;
      Profile pr = e.profile(p);
      int n = owned(e, p);
      long due = n * taxPerChunk(e, n);
      long total = pr.taxArrears + due;
      long paid = Math.min(e.balance(p), total);
      if (paid > 0L) {
         e.debit(p, paid);
         e.bankFunds += paid;
         e.rec(now, "TAX", p, null, paid, n + " chunk(s)");
      }

      pr.taxArrears = total - paid;
      if (pr.taxArrears > 0L) {
         pr.missedPeriods++;
         e.notice(
            p,
            "Taxes foncières impayées : " + Money.format(pr.taxArrears, c.symbol) + " (" + pr.missedPeriods + "/" + c.taxSeizeAfter + " avant saisie d'un chunk)."
         );
         if (pr.missedPeriods >= c.taxSeizeAfter) {
            seizeOne(e, p, now);
         }
      } else {
         pr.missedPeriods = 0;
      }
   }

   /** Saisit le chunk acheté le plus récemment et en impute la valeur sur les arriérés. */
   public static boolean seizeOne(Economy e, UUID p, long now) {
      Claim last = null;

      for (Claim cl : e.claims.values()) {
         if (cl.owner.equals(p) && (last == null || cl.boughtMs >= last.boughtMs)) {
            last = cl;
         }
      }

      if (last == null) {
         return false;
      }

      Profile pr = e.profile(p);
      long v = seizeValue(e);
      e.claims.remove(last.key);
      bump(e, -1);
      long used = Math.min(v, pr.taxArrears);
      pr.taxArrears -= used;
      if (pr.taxArrears == 0L) {
         pr.missedPeriods = 0;
      }

      e.extras.onSeize(e, p, last, now);
      e.rec(now, "LAND_SEIZE", p, null, v, "chunk " + last.key.x() + ", " + last.key.z() + " saisi");
      e.notice(p, "Chunk " + last.key.x() + ", " + last.key.z() + " saisi pour impayés (valeur " + Money.format(v, e.cfg.symbol) + ").");
      return true;
   }

   /** Paie les arriérés de taxes (depuis un terminal). */
   public static long payArrears(Economy e, String req, UUID p, long now) {
      synchronized (e) {
         Profile pr = e.profile(p);
         if (pr.taxArrears <= 0L) {
            throw new EmeroException("Aucune taxe en retard.");
         }

         long pay = Math.min(pr.taxArrears, e.balance(p));
         if (pay <= 0L) {
            throw new EmeroException("Solde insuffisant.");
         }

         e.claimReq(req);
         e.debit(p, pay);
         e.bankFunds += pay;
         pr.taxArrears -= pay;
         if (pr.taxArrears == 0L) {
            pr.missedPeriods = 0;
         }

         e.rec(now, "TAX", p, null, pay, "arriérés");
         return pay;
      }
   }
}
