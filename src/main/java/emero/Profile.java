package emero;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Données persistantes d'un joueur propres à la 1.1.0 (niveau, mot de passe, taxes, faillite…). */
public final class Profile {
   /** XP total multiplié par 100 (précision de 0,01 XP). */
   public long xpCenti;
   public int level;

   // Mot de passe bancaire (jamais en clair)
   public String passSalt = "";
   public String passHash = "";
   public int failedAttempts;
   public long lockedUntil;

   // Plafonds
   public long mobileWindowStart;
   public long mobileSpent;
   public long wdWindowStart;
   public long wdCount;

   // Taxes et faillite
   public long taxArrears;
   public int missedPeriods;
   public long bankruptUntil;
   public int bankruptCount;
   public long lastSeen;

   /** Émeraudes réellement obtenues en minant du minerai et encore éligibles au dépôt. */
   public long minedEmeraldsAvailable;
   /** Compteur historique des émeraudes issues du minage (information/statistiques). */
   public long minedEmeraldsTotal;

   /** XP de métier (centi-points) et niveaux, par identifiant de métier. */
   public final Map<String, Long> jobXp = new java.util.LinkedHashMap<>();
   public final Map<String, Integer> jobLevel = new java.util.LinkedHashMap<>();

   // Exploration : biomes/dimensions déjà découverts
   public final Set<String> discovered = new LinkedHashSet<>();

   /** "Chaleur" par type d'action (anti-farm). Non persistée : double[]{valeur, horodatage}. */
   public final transient Map<String, double[]> heat = new HashMap<>();

   public boolean hasPassword() {
      return !passHash.isEmpty();
   }

   public boolean bankrupt(long now) {
      return bankruptUntil > now;
   }
}
