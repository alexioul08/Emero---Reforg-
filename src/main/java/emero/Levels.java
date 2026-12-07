package emero;

import java.math.BigInteger;

/** Courbe de progression : XP requis, niveau d'un total d'XP, prime de niveau. */
public final class Levels {
   private Levels() {
   }

   /** XP nécessaire pour passer du niveau n-1 au niveau n (n >= 1). */
   public static long needed(Config c, int n) {
      if (n <= 0) {
         return 0L;
      }

      BigInteger level = BigInteger.valueOf(n);
      BigInteger base = BigInteger.valueOf(c.xpBase)
         .add(BigInteger.valueOf(c.xpLinear).multiply(level))
         .add(BigInteger.valueOf(c.xpQuad).multiply(level).multiply(level));
      // Progression en saisons : l'entrée est accessible, le milieu demande de la maîtrise,
      // et les derniers rangs deviennent de véritables objectifs de long terme.
      long factorBps = n <= 10 ? 8500L
         : n <= 25 ? 10000L
         : n <= 50 ? 12000L
         : n <= 75 ? 14500L
         : 17000L;
      BigInteger required = base.multiply(BigInteger.valueOf(factorBps)).divide(BigInteger.valueOf(10000L));
      if (required.compareTo(BigInteger.ONE) < 0) return 1L;
      return required.min(BigInteger.valueOf(Long.MAX_VALUE)).longValue();
   }

   /** Titre affiché dans le HUD et l'interface, indépendant de la prime économique. */
   public static String title(int level) {
      if (level >= 100) return "Mythique";
      if (level >= 90) return "Immortel";
      if (level >= 80) return "Légende";
      if (level >= 70) return "Héros";
      if (level >= 60) return "Grand maître";
      if (level >= 50) return "Maître";
      if (level >= 40) return "Expert";
      if (level >= 30) return "Spécialiste";
      if (level >= 20) return "Vétéran";
      if (level >= 10) return "Aventurier";
      if (level >= 5) return "Initié";
      return "Recrue";
   }

   /** Prochain palier de titre (0 si le joueur a atteint le niveau maximum). */
   public static int nextTitleLevel(int level, int maxLevel) {
      int[] milestones = {5, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100};
      for (int milestone : milestones) {
         if (milestone > level && milestone <= maxLevel) return milestone;
      }
      return 0;
   }

   /** XP cumulé (en points) requis pour atteindre le niveau n. */
   public static long cumulative(Config c, int n) {
      BigInteger total = BigInteger.ZERO;
      for (int i = 1; i <= n; i++) {
         total = total.add(BigInteger.valueOf(needed(c, i)));
      }
      return total.min(BigInteger.valueOf(Long.MAX_VALUE)).longValue();
   }

   /** Niveau atteint pour un total d'XP exprimé en centi-points. */
   public static int levelFor(Config c, long xpCenti) {
      long pts = xpCenti / 100L;
      int lvl = 0;
      long s = 0L;

      while (lvl < c.maxLevel) {
         long nx;
         try {
            nx = Math.addExact(s, needed(c, lvl + 1));
         } catch (ArithmeticException overflow) {
            nx = Long.MAX_VALUE;
         }
         if (pts < nx) {
            break;
         }

         s = nx;
         lvl++;
      }

      return lvl;
   }

   /** Prime brute (avant frein anti-inflation) pour avoir atteint le niveau n. */
   public static long reward(Config c, int n) {
      BigInteger reward = BigInteger.valueOf(c.levelRewardBase)
         .add(BigInteger.valueOf(c.levelRewardPerLevel).multiply(BigInteger.valueOf(n)));
      if (c.levelMilestoneEvery > 0L && n % c.levelMilestoneEvery == 0L) {
         reward = reward.multiply(BigInteger.valueOf(c.levelMilestonePct)).divide(BigInteger.valueOf(100L));
      }
      if (reward.signum() <= 0) return 0L;
      return reward.min(BigInteger.valueOf(Long.MAX_VALUE)).longValue();
   }
}
