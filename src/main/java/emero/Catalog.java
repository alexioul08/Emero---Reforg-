package emero;

public final class Catalog {
   /** Identifiant de l'émeraude : c'est la monnaie, elle n'est plus vendue/achetée au marché (1.1.0). */
   public static final String EMERALD = "minecraft:emerald";

   public static void defaults(Economy e) {
      Jobs.defaults(e);
      a(e, "minecraft:diamond", "Diamant", "Précieux", 400L, 32L, 3L);
      a(e, "minecraft:iron_ingot", "Lingot de fer", "Métaux", 20L, 256L, 5L);
      a(e, "minecraft:gold_ingot", "Lingot d'or", "Métaux", 40L, 128L, 3L);
      a(e, "minecraft:copper_ingot", "Lingot de cuivre", "Métaux", 8L, 256L, 2L);
      a(e, "minecraft:coal", "Charbon", "Minerais", 10L, 256L, 3L);
      a(e, "minecraft:redstone", "Redstone", "Minerais", 8L, 256L, 2L);
      a(e, "minecraft:lapis_lazuli", "Lapis-lazuli", "Minerais", 10L, 128L, 1L);
      a(e, "minecraft:quartz", "Quartz du Nether", "Minerais", 12L, 128L, 1L);
      a(e, "minecraft:oak_log", "Bûche de chêne", "Bois", 4L, 512L, 4L);
      a(e, "minecraft:spruce_log", "Bûche d'épicéa", "Bois", 4L, 512L, 0L);
      a(e, "minecraft:cobblestone", "Pierre taillée", "Pierres", 1L, 1024L, 3L);
      a(e, "minecraft:stone", "Pierre", "Pierres", 2L, 512L, 0L);
      a(e, "minecraft:sand", "Sable", "Construction", 2L, 512L, 1L);
      a(e, "minecraft:glass", "Verre", "Construction", 4L, 256L, 0L);
      a(e, "minecraft:bricks", "Briques", "Construction", 6L, 256L, 0L);
      a(e, "minecraft:wheat", "Blé", "Cultures", 3L, 512L, 3L);
      a(e, "minecraft:carrot", "Carotte", "Cultures", 3L, 512L, 1L);
      a(e, "minecraft:potato", "Pomme de terre", "Cultures", 3L, 512L, 1L);
      a(e, "minecraft:bread", "Pain", "Nourriture", 10L, 128L, 2L);
      a(e, "minecraft:cooked_beef", "Steak", "Nourriture", 12L, 128L, 2L);
      a(e, "minecraft:ender_pearl", "Perle de l'Ender", "Rare", 150L, 32L, 0L);
      a(e, "minecraft:netherite_scrap", "Débris de netherite", "Rare", 1500L, 8L, 0L);
      a(e, "minecraft:blaze_rod", "Bâton de blaze", "Rare", 60L, 64L, 0L);
      a(e, "minecraft:experience_bottle", "Fiole d'expérience", "Utile", 80L, 32L, 0L);
   }

   private static void a(Economy e, String id, String n, String c, long base, long target, long w) {
      e.items.put(id, new Item(id, n, c, base, target, w));
   }
}
