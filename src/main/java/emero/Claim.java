package emero;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Un chunk acheté par un joueur, avec ses règles d'accès. */
public final class Claim {
   /** Poser des blocs (et utiliser seaux, briquet…). */
   public static final int BUILD = 1;
   /** Casser des blocs. */
   public static final int BREAK = 2;
   /** Utiliser portes, boutons, leviers, trappes, lits… */
   public static final int INTERACT = 4;
   /** Ouvrir coffres, tonneaux, fours, entonnoirs, shulkers… */
   public static final int CONTAINERS = 8;
   /** Interagir avec animaux, villageois, cadres, supports d'armure… */
   public static final int ENTITIES = 16;
   public static final int ALL = BUILD | BREAK | INTERACT | CONTAINERS | ENTITIES;
   public static final String[] NAMES = {"Construire", "Détruire", "Interagir", "Coffres", "Entités"};

   public record Key(String dim, int x, int z) {
      public String encode() {
         return dim + "|" + x + "|" + z;
      }

      public static Key decode(String s) {
         String[] p = s.split("\\|");
         if (p.length != 3) {
            throw new IllegalArgumentException("clé de chunk invalide");
         }

         return new Key(p[0], Integer.parseInt(p[1]), Integer.parseInt(p[2]));
      }
   }

   public final Key key;
   public UUID owner;
   public long boughtMs;
   public long paid;
   /** Droits des inconnus. Par défaut : rien. */
   public int publicFlags;
   /** Droits des amis. Par défaut : tout. */
   public int trustedFlags = ALL;
   /** Les explosions peuvent-elles détruire les blocs du chunk ? Par défaut non. */
   public boolean explosions;
   public final Set<UUID> trusted = new LinkedHashSet<>();

   public Claim(Key key, UUID owner, long now, long paid) {
      this.key = Objects.requireNonNull(key);
      this.owner = owner;
      this.boughtMs = now;
      this.paid = paid;
   }

   /** Locataire actuel (fonction expérimentale) : accès complet. */
   public UUID tenant;

   public boolean allows(UUID who, int flag) {
      if (who.equals(this.owner) || who.equals(this.tenant)) {
         return true;
      }

      int f = this.trusted.contains(who) ? this.trustedFlags : this.publicFlags;
      return (f & flag) != 0;
   }
}
