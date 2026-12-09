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
         java.util.UUID u = java.util.UUID.fromString(em.player());
         if (em.id().isEmpty()) {
            CosmeticStore.stopEmote(u);
            return;
         }
         for (net.minecraft.world.entity.player.Player pl : mc.level.players()) {
            if (pl.getUUID().equals(u)) {
               CosmeticStore.playEmote(u, em.id(), pl.tickCount);
               return;
            }
         }
      } catch (IllegalArgumentException ignored) {
         // identifiant invalide
      }
   }

   static void onPins(Net.Pins p, IPayloadContext ctx) {
      PinHud.receive(p.data());
   }

   static void onState(Net.State state, IPayloadContext ctx) {
      EmeroScreen.receive(state.open(), state.data());
   }
}
