package fr.emero.mod;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.neoforged.fml.loading.FMLPaths;

/** Préférences purement visuelles du client (fichier config/emero-client.properties). */
final class ClientPrefs {
   private static boolean loaded;
   private static boolean animations = true;

   private ClientPrefs() {
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("emero-client.properties");
   }

   private static synchronized void load() {
      if (loaded) return;
      loaded = true;
      Path f = file();
      if (!Files.exists(f)) return;
      try (InputStream in = Files.newInputStream(f)) {
         Properties p = new Properties();
         p.load(in);
         animations = !"false".equalsIgnoreCase(p.getProperty("animations", "true").trim());
      } catch (IOException | RuntimeException e) {
         animations = true;
      }
   }

   /** Vrai si les animations (particules, glissements, scintillements) sont activées. */
   static boolean animations() {
      load();
      return animations;
   }

   static synchronized void setAnimations(boolean on) {
      load();
      animations = on;
      Properties p = new Properties();
      p.setProperty("animations", Boolean.toString(on));
      try (OutputStream out = Files.newOutputStream(file())) {
         p.store(out, "Émero - préférences client");
      } catch (IOException e) {
         EmeroMod.LOGGER.warn("Préférences Émero non enregistrées : {}", e.getMessage());
      }
   }
}
