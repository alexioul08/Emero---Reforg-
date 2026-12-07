package emero;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Métiers : chaque action rapporte de l'XP de métier (en plus de l'XP global). Le niveau de métier débloque l'achat
 * de certains objets au marché (table de prérequis modifiable par les administrateurs).
 */
public final class Jobs {
   private Jobs() {
   }

   public static final String MINER = "miner";
   public static final String LUMBER = "lumber";
   public static final String FARMER = "farmer";
   public static final String HUNTER = "hunter";
   public static final String CRAFTER = "crafter";
   public static final String EXPLORER = "explorer";
   /** Identifiant -> nom affiché (ordre d'affichage). */
   public static final Map<String, String> NAMES = new LinkedHashMap<>();

   static {
      NAMES.put(MINER, "Mineur");
      NAMES.put(LUMBER, "Bûcheron");
      NAMES.put(FARMER, "Fermier");
      NAMES.put(HUNTER, "Chasseur");
      NAMES.put(CRAFTER, "Artisan");
      NAMES.put(EXPLORER, "Explorateur");
   }

   /** Métier associé à un type d'action (clé d'XP), ou null. */
   public static String jobOf(String key) {
      if (key.startsWith("mine:log")) {
         return LUMBER;
      } else if (key.startsWith("mine:")) {
         return MINER;
      } else if (key.startsWith("farm") || key.startsWith("breed") || key.startsWith("fish")) {
         return FARMER;
      } else if (key.startsWith("kill:")) {
         return HUNTER;
      } else if (key.startsWith("craft:") || key.startsWith("smelt:")) {
         return CRAFTER;
      } else if (key.startsWith("first:") || key.startsWith("adv:") || key.startsWith("trade")) {
         return EXPLORER;
      } else {
         return null;
      }
   }

   public static String name(String job) {
      return NAMES.getOrDefault(job, job);
   }

   public static long needed(Config c, int n) {
      return c.jobBase + c.jobLinear * n + c.jobQuad * (long)n * n;
   }

   public static long cumulative(Config c, int n) {
      long s = 0L;

      for (int i = 1; i <= n; i++) {
         s += needed(c, i);
      }

      return s;
   }

   public static int levelFor(Config c, long xpCenti) {
      long pts = xpCenti / 100L;
      int lvl = 0;
      long s = 0L;

      while (lvl < c.jobMaxLevel) {
         long nx = s + needed(c, lvl + 1);
         if (pts < nx) {
            break;
         }

         s = nx;
         lvl++;
      }

      return lvl;
   }

   public static long reward(Config c, int n) {
      return c.jobRewardBase + c.jobRewardPerLevel * n;
   }

   public static int level(Economy e, UUID p, String job) {
      synchronized (e) {
         return e.profile(p).jobLevel.getOrDefault(job, 0);
      }
   }

   /** {niveau, xp (points), début du niveau, niveau suivant, max, prime suivante} */
   public static long[] info(Economy e, UUID p, String job) {
      synchronized (e) {
         Config c = e.cfg;
         Profile pr = e.profile(p);
         int lvl = pr.jobLevel.getOrDefault(job, 0);
         long xp = pr.jobXp.getOrDefault(job, 0L) / 100L;
         long start = cumulative(c, lvl);
         long next = lvl >= c.jobMaxLevel ? start : cumulative(c, lvl + 1);
         long rw = lvl >= c.jobMaxLevel ? 0L : reward(c, lvl + 1) * Xp.rewardFactorBps(e) / 10000L;
         return new long[]{lvl, xp, start, next, c.jobMaxLevel, rw};
      }
   }

   /** Ajoute de l'XP de métier (centi-points) ; verse les primes de niveau. Renvoie {niveauxGagnés, prime}. */
   static long[] add(Economy e, UUID p, String job, long centi, long now) {
      Config c = e.cfg;
      Profile pr = e.profile(p);
      int lvl = pr.jobLevel.getOrDefault(job, 0);
      if (lvl >= c.jobMaxLevel || centi <= 0L) {
         return new long[]{0L, 0L};
      }

      long xp = pr.jobXp.getOrDefault(job, 0L) + centi;
      pr.jobXp.put(job, xp);
      int nl = levelFor(c, xp);
      long gained = 0L;
      long total = 0L;

      while (lvl < nl) {
         lvl++;
         gained++;
         total += Xp.payBonus(e, p, reward(c, lvl), "métier " + name(job) + " niveau " + lvl, now);
      }

      pr.jobLevel.put(job, lvl);
      return new long[]{gained, total};
   }

   /** Administration : ajoute des points d'XP de métier. Renvoie {niveauxGagnés, prime}. */
   public static long[] grant(Economy e, UUID p, String job, long points, long now) {
      synchronized (e) {
         if (!NAMES.containsKey(job)) {
            throw new EmeroException("Métier inconnu : " + job + " (" + String.join(", ", NAMES.keySet()) + ")");
         }

         return add(e, p, job, points * 100L, now);
      }
   }

   // ------------------------------------------------------------------ prérequis d'achat

   /** Prérequis par défaut : objet -> "metier:niveau". */
   public static void defaults(Economy e) {
      req(e, "minecraft:lapis_lazuli", MINER, 3);
      req(e, "minecraft:quartz", MINER, 4);
      req(e, "minecraft:iron_ingot", MINER, 3);
      req(e, "minecraft:gold_ingot", MINER, 6);
      req(e, "minecraft:diamond", MINER, 10);
      req(e, "minecraft:netherite_scrap", MINER, 25);
      req(e, "minecraft:glass", CRAFTER, 3);
      req(e, "minecraft:bricks", CRAFTER, 5);
      req(e, "minecraft:ender_pearl", HUNTER, 8);
      req(e, "minecraft:blaze_rod", HUNTER, 12);
      req(e, "minecraft:cooked_beef", FARMER, 2);
   }

   private static void req(Economy e, String item, String job, int level) {
      e.itemReq.putIfAbsent(item, job + ":" + level);
   }

   /** {métier, niveau} requis pour acheter l'objet, ou null. */
   public static String[] requirement(Economy e, String item) {
      synchronized (e) {
         String v = e.itemReq.get(item);
         if (v == null || e.cfg.jobRequirements != 1L) {
            return null;
         }

         int i = v.indexOf(58);
         return i < 0 ? null : new String[]{v.substring(0, i), v.substring(i + 1)};
      }
   }

   public static void check(Economy e, UUID p, String item) {
      String[] r = requirement(e, item);
      if (r == null) {
         return;
      }

      int need = (int)Snapl(r[1]);
      int have = level(e, p, r[0]);
      if (have < need) {
         throw new EmeroException("Réservé aux " + name(r[0]).toLowerCase() + "s de niveau " + need + " (vous : " + have + ").");
      }
   }

   public static long Snapl(String s) {
      try {
         return Long.parseLong(s.trim());
      } catch (NumberFormatException ex) {
         return 0L;
      }
   }
}
