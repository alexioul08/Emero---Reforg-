package fr.emero.mod;

import java.io.BufferedReader;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public final class ConfigIO {
   private ConfigIO() {
   }

   public static emero.Config load(Path dir) {
      emero.Config c = new emero.Config();
      Path f = dir.resolve("emero.properties");
      int fileVer = 0;

      try {
         if (Files.exists(f)) {
            Properties p = new Properties();

            try (BufferedReader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
               p.load(r);
            }

            boolean old = p.getProperty("configVersion") == null;
            try {
               fileVer = Integer.parseInt(p.getProperty("configVersion", "0").trim());
            } catch (NumberFormatException var99) {
            }

            for (Field fl : fields()) {
               String v = p.getProperty(fl.getName());
               if ((!old || !fl.getName().equals("priceIntervalTicks") && !fl.getName().equals("baselineSupply")) && v != null) {
                  try {
                     assign(c, fl, v.trim());
                  } catch (Exception var10) {
                  }
               }
            }
         }

         if (fileVer < 3) {
            c.shopBudget = 0L;
            c.configVersion = 3;
         }

         if (fileVer < 4) {
            c.configVersion = 4;
         }

         if (fileVer < 5) {
            c.currencySingular = "Émero";
            c.currencyPlural = "Émeri";
            if (c.mobileTransferCap == 500L) {
               c.mobileTransferCap = 2000L;
            }
            c.configVersion = 5;
         }

         if (fileVer < 6) {
            // Les paramètres de cours indexé sont initialisés à leurs valeurs sûres par défaut.
            c.configVersion = 6;
         }

         if (fileVer < 7) {
            // Normalisation du nom de la monnaie ; les compteurs de minage sont stockés dans le monde.
            if ("Émeros".equals(c.currencyPlural)) c.currencyPlural = "Émeri";
            c.configVersion = 7;
         }

         if (fileVer < 8) {
            // Ajout des entreprises de joueurs et des formules d'assurance ; les nouveaux champs gardent leurs valeurs par défaut.
            c.configVersion = 8;
         }

         save(c, dir);
         return c;
      } catch (IOException var12) {
         throw new RuntimeException("Config Émero illisible : " + var12.getMessage(), var12);
      }
   }

   public static void save(emero.Config c, Path dir) throws IOException {
      Files.createDirectories(dir);
      StringBuilder sb = new StringBuilder("# Configuration d'Émero. Entiers uniquement. Redémarrez ou utilisez /emero admin config <clé> <valeur>.\n");

      try {
         for (Field fl : fields()) {
            sb.append(fl.getName()).append('=').append(fl.get(c)).append('\n');
         }
      } catch (IllegalAccessException var5) {
         throw new IOException(var5);
      }

      Files.writeString(dir.resolve("emero.properties"), sb.toString(), StandardCharsets.UTF_8);
   }

   public static void set(emero.Config c, String key, String value) {
      for (Field fl : fields()) {
         if (fl.getName().equals(key)) {
            try {
               assign(c, fl, value);
               return;
            } catch (Exception var6) {
               throw new IllegalArgumentException("Valeur invalide pour " + key);
            }
         }
      }

      throw new IllegalArgumentException("Clé inconnue : " + key);
   }

   public static List<String> keys() {
      List<String> k = new ArrayList<>();

      for (Field f : fields()) {
         k.add(f.getName());
      }

      return k;
   }

   private static List<Field> fields() {
      List<Field> r = new ArrayList<>();

      for (Field f : emero.Config.class.getFields()) {
         if (!Modifier.isStatic(f.getModifiers())) {
            r.add(f);
         }
      }

      return r;
   }

   private static void assign(emero.Config c, Field f, String v) throws Exception {
      Class<?> t = f.getType();
      if (t == long.class) {
         long n = Long.parseLong(v);
         if (n < 0L) {
            throw new IllegalArgumentException();
         }

         f.setLong(c, n);
      } else if (t == int.class) {
         int n = Integer.parseInt(v);
         if (n < 0) {
            throw new IllegalArgumentException();
         }

         f.setInt(c, n);
      } else {
         f.set(c, v);
      }

      if (c.parity < 1L || c.baselineSupply < 1L || c.reserveRatioPct < 1L || c.reserveRatioPct > 100L || c.maxInstallments < 1) {
         throw new IllegalArgumentException("incohérent");
      }
   }

   public static void loadCatalog(emero.Economy e, Path dir) throws IOException {
      Path f = dir.resolve("emero-items.txt");
      if (!Files.exists(f)) {
         Files.createDirectories(dir);
         Files.writeString(
            f,
            "# Objets supplémentaires (autres mods inclus) : id exact;nom;catégorie;prix de base;stock cible;poids du panier\n# Exemple : othermod:ruby;Rubis;Précieux;250;32;0\n# Un id déjà présent est remplacé. Les objets non listés n'ont aucune valeur.\n",
            StandardCharsets.UTF_8
         );
      }

      if (e.items.isEmpty()) {
         emero.Catalog.defaults(e);
      }

      e.items.remove(emero.Catalog.EMERALD);

      for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
         line = line.trim();
         if (!line.isEmpty() && !line.startsWith("#")) {
            String[] p = line.split(";");
            if (p.length >= 6) {
               try {
                  long base = Long.parseLong(p[3].trim());
                  long target = Long.parseLong(p[4].trim());
                  long w = Long.parseLong(p[5].trim());
                  if (base >= 1L && target >= 1L && !p[0].trim().equals(emero.Catalog.EMERALD)) {
                     emero.Item old = e.items.get(p[0].trim());
                     emero.Item it = new emero.Item(p[0].trim(), p[1].trim(), p[2].trim(), base, target, w);
                     if (old != null) {
                        it.stock = old.stock;
                        it.setMid(Math.max(it.min, Math.min(it.max, old.mid)));
                        it.hist.addAll(old.hist);
                     }

                     e.items.put(it.id, it);
                  }
               } catch (NumberFormatException var14) {
               }
            }
         }
      }
   }
}
