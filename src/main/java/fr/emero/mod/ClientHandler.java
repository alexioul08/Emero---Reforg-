package fr.emero.mod;

import net.neoforged.neoforge.network.handling.IPayloadContext;

final class ClientHandler {
   private ClientHandler() {
   }

   static void onHud(Net.Hud hud, IPayloadContext ctx) {
      EmeroHud.receive(hud.data().split("\t", -1));
   }

   static void onReforge(Net.Reforge state, IPayloadContext ctx) {
      ReforgedScreen.receive(state.open(), state.data());
   }

   static void onCosmetics(Net.Cosmetics c, IPayloadContext ctx) {
      CosmeticStore.receive(c.data());
   }

   static void onEmote(Net.Emote em, IPayloadContext ctx) {
      net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      if (mc.level == null) return;
      try {
         CosmeticStore.playEmote(java.util.UUID.fromString(em.player()), em.id(), mc.level.getGameTime());
      } catch (IllegalArgumentException ignored) {
         // identifiant invalide
      }
   }

   static void onState(Net.State state, IPayloadContext ctx) {
      EmeroScreen.receive(state.open(), state.data());
   }
}
