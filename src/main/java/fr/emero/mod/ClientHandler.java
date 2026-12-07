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

   static void onState(Net.State state, IPayloadContext ctx) {
      EmeroScreen.receive(state.open(), state.data());
   }
}
