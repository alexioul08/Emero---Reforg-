package fr.emero.mod;

import net.minecraft.world.level.Level;

final class Keys {
   private Keys() {
   }

   /** Identifiant de dimension, ex. "minecraft:overworld" (extrait de ResourceKey#toString pour rester indépendant des renommages d'API). */
   static String dim(Level level) {
      String s = String.valueOf(level.dimension());
      int i = s.lastIndexOf(" / ");
      int j = s.lastIndexOf(']');
      return i >= 0 && j > i ? s.substring(i + 3, j) : s;
   }

   static String dimLabel(String dim) {
      return switch (dim) {
         case "minecraft:overworld" -> "Overworld";
         case "minecraft:the_nether" -> "Nether";
         case "minecraft:the_end" -> "End";
         default -> dim;
      };
   }
}
