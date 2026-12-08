package fr.emero.mod;

import emero.Cosmetics;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Côté client : ce que porte chaque joueur (reçu du serveur). Aucune classe graphique ici. */
final class CosmeticStore {
   private static volatile Map<UUID, Map<Cosmetics.Slot, String>> data = Map.of();

   private CosmeticStore() {
   }

   static void receive(String raw) {
      Map<UUID, Map<Cosmetics.Slot, String>> m = new HashMap<>();
      for (String line : raw.split("\n")) {
         String[] f = line.split("\t", -1);
         if (f.length < 3) continue;
         try {
            m.computeIfAbsent(UUID.fromString(f[0]), k -> new EnumMap<>(Cosmetics.Slot.class)).put(Cosmetics.Slot.valueOf(f[1]), f[2]);
         } catch (IllegalArgumentException ignored) {
            // ligne invalide : ignorée
         }
      }
      data = m;
   }

   static String get(UUID player, Cosmetics.Slot slot) {
      Map<Cosmetics.Slot, String> m = data.get(player);
      return m == null ? null : m.get(slot);
   }

   /** Une emote en cours : identifiant, âge (en ticks) du joueur au départ, durée. */
   record Play(String id, float start, int dur) {
   }

   private static final Map<UUID, Play> EMOTES = new java.util.concurrent.ConcurrentHashMap<>();

   static int duration(String id) {
      return switch (id) {
         case "cos:emote-wave" -> 70;
         case "cos:emote-cheer" -> 80;
         default -> 200;
      };
   }

   static void playEmote(UUID player, String id, float startAge) {
      EMOTES.put(player, new Play(id, startAge, duration(id)));
   }

   static void stopEmote(UUID player) {
      EMOTES.remove(player);
   }

   static Play emote(UUID player) {
      return EMOTES.get(player);
   }

   static void clear() {
      EMOTES.clear();
      data = Map.of();
   }
}
