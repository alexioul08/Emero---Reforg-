package fr.emero.mod;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent.Pre;
import net.neoforged.neoforge.client.event.ScreenEvent.Init.Post;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

@Mod(
   value = "emero",
   dist = {Dist.CLIENT}
)
public class EmeroClient {
   /** Touches dédiées, toutes modifiables dans Options > Contrôles (K, J, B, V, N par défaut). */
   static final KeyMapping OPEN = new KeyMapping("key.emero.open", 75, Category.MISC);
   static final KeyMapping QUESTS = new KeyMapping("key.emero.quests", 74, Category.MISC);
   static final KeyMapping PASS = new KeyMapping("key.emero.pass", 66, Category.MISC);
   static final KeyMapping LOCKER = new KeyMapping("key.emero.locker", 86, Category.MISC);
   static final KeyMapping ECONOMY = new KeyMapping("key.emero.economy", 78, Category.MISC);

   public EmeroClient(IEventBus modBus) {
      modBus.addListener(this::registerKeys);
      modBus.addListener(this::registerLayers);
      NeoForge.EVENT_BUS.addListener(this::onTick);
      NeoForge.EVENT_BUS.addListener(this::onScreenInit);
   }

   private void registerLayers(RegisterGuiLayersEvent e) {
      e.registerAboveAll(Identifier.fromNamespaceAndPath("emero", "xp_hud"), EmeroHud::render);
   }

   private void registerKeys(RegisterKeyMappingsEvent e) {
      e.register(OPEN);
      e.register(QUESTS);
      e.register(PASS);
      e.register(LOCKER);
      e.register(ECONOMY);
   }

   private void onTick(Pre e) {
      while (OPEN.consumeClick()) {
         requestHub(0);
      }
      while (QUESTS.consumeClick()) {
         requestHub(1);
      }
      while (PASS.consumeClick()) {
         requestHub(2);
      }
      while (LOCKER.consumeClick()) {
         requestHub(6);
      }
      while (ECONOMY.consumeClick()) {
         requestOpen(2);
      }
   }

   private void onScreenInit(Post e) {
      if (e.getScreen() instanceof InventoryScreen inv) {
         // Rangée de raccourcis au-dessus de l'inventaire : chaque espace est à un clic.
         String[] names = {"Émero", "Quêtes", "Pass", "Casier"};
         int[] tabs = {0, 1, 2, 6};
         int w = 43;
         int x0 = inv.getLeftPos() + inv.getImageWidth() - names.length * (w + 2) + 2;
         int y = Math.max(2, inv.getTopPos() - 22);
         for (int i = 0; i < names.length; i++) {
            int tab = tabs[i];
            e.addListener(Button.builder(Component.literal(names[i]), b -> requestHub(tab)).pos(x0 + i * (w + 2), y).size(w, 18).build());
         }
      }
   }

   /** Ouvre le hub Reforgé (0 accueil, 1 quêtes, 2 pass, 3 profil, 4 économie, 5 administration, 6 casier). */
   static void requestHub(int tab) {
      ClientPacketDistributor.sendToServer(new Net.Request(String.join("\u001f", "rf_open", tab + "", "0", "0", "", "index", "0", "", "")), new CustomPacketPayload[0]);
   }

   static void requestOpen(int tab) {
      ClientPacketDistributor.sendToServer(new Net.Request(String.join("\u001f", "open", tab + "", "0", "0", "", "index", "0", "", "")), new CustomPacketPayload[0]);
   }
}
