package fr.emero.mod;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.api.distmarker.Dist;
import net.minecraft.client.Minecraft;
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
   static final KeyMapping EMOTE = new KeyMapping("key.emero.emote", 71, Category.MISC);
   static final KeyMapping LOCKER = new KeyMapping("key.emero.locker", 86, Category.MISC);
   static final KeyMapping ECONOMY = new KeyMapping("key.emero.economy", 78, Category.MISC);

   public EmeroClient(IEventBus modBus) {
      modBus.addListener(this::registerKeys);
      modBus.addListener(this::registerLayers);
      modBus.addListener(this::registerModelLayers);
      modBus.addListener(this::addPlayerLayers);
      NeoForge.EVENT_BUS.addListener(this::onTick);
      NeoForge.EVENT_BUS.addListener(this::onScreenInit);
   }

   private void registerLayers(RegisterGuiLayersEvent e) {
      e.registerAboveAll(Identifier.fromNamespaceAndPath("emero", "xp_hud"), EmeroHud::render);
      e.registerAboveAll(Identifier.fromNamespaceAndPath("emero", "pin_hud"), PinHud::render);
   }

   private void registerModelLayers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions e) {
      for (String id : CosmeticModels.IDS) {
         e.registerLayerDefinition(CosmeticModels.loc(id), () -> CosmeticModels.definition(id));
      }
   }

   /** Accroche la couche des cosmétiques 3D au rendu des joueurs (addLayer est protégé : accès par réflexion, sans risque de plantage). */
   @SuppressWarnings({"unchecked", "rawtypes"})
   private void addPlayerLayers(net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers e) {
      try {
         java.lang.reflect.Method add = net.minecraft.client.renderer.entity.LivingEntityRenderer.class
            .getDeclaredMethod("addLayer", net.minecraft.client.renderer.entity.layers.RenderLayer.class);
         add.setAccessible(true);
         for (net.minecraft.world.entity.player.PlayerModelType type : e.getSkins()) {
            net.minecraft.client.renderer.entity.player.AvatarRenderer r = e.getPlayerRenderer(type);
            if (r == null) continue;
            swapModel(r);
            add.invoke(r, new CosmeticLayer(r, e.getEntityModels()));
         }
      } catch (ReflectiveOperationException | RuntimeException ex) {
         com.mojang.logging.LogUtils.getLogger().error("[Émero] Cosmétiques 3D désactivés : couche non accrochée", ex);
      }
   }

   /** Remplace le modèle du joueur par une version qui sait jouer les emotes (même squelette, même texture). */
   @SuppressWarnings("rawtypes")
   private static void swapModel(net.minecraft.client.renderer.entity.player.AvatarRenderer r) {
      try {
         java.lang.reflect.Field mf = net.minecraft.client.renderer.entity.LivingEntityRenderer.class.getDeclaredField("model");
         mf.setAccessible(true);
         net.minecraft.client.model.player.PlayerModel old = (net.minecraft.client.model.player.PlayerModel) mf.get(r);
         java.lang.reflect.Field sf = net.minecraft.client.model.player.PlayerModel.class.getDeclaredField("slim");
         sf.setAccessible(true);
         mf.set(r, new EmotePlayerModel(old.root(), sf.getBoolean(old)));
      } catch (ReflectiveOperationException | RuntimeException ex) {
         com.mojang.logging.LogUtils.getLogger().error("[Émero] Emotes animées désactivées : modèle du joueur non remplacé", ex);
      }
   }

   private void registerKeys(RegisterKeyMappingsEvent e) {
      e.register(OPEN);
      e.register(QUESTS);
      e.register(PASS);
      e.register(LOCKER);
      e.register(EMOTE);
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
      while (EMOTE.consumeClick()) {
         if (Minecraft.getInstance().player != null) Minecraft.getInstance().gui.setScreen(new EmoteScreen());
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
