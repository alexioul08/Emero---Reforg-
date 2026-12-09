package fr.emero.mod;

import emero.Cosmetics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Menu rapide des emotes (touche G) : un clic joue l'emote, « Arrêter » l'interrompt. */
final class EmoteScreen extends Screen {
   EmoteScreen() {
      super(Component.literal("Emotes"));
   }

   private static void play(String id) {
      ClientPacketDistributor.sendToServer(new Net.Request(String.join("\u001f", "rf_emote", id, "0", "0", "", "index", "0", "", "")), new CustomPacketPayload[0]);
   }

   @Override
   protected void init() {
      int w = 190, h = 24;
      int x = this.width / 2 - w / 2;
      int y = this.height / 2 - 52;
      for (Cosmetics.Item it : Cosmetics.inSlot(Cosmetics.Slot.EMOTE)) {
         String id = it.id();
         this.addRenderableWidget(Button.builder(Component.literal(it.name() + "  · niv. " + it.level()), b -> {
            play(id);
            this.onClose();
         }).pos(x, y).size(w, h).build());
         y += h + 4;
      }
      this.addRenderableWidget(Button.builder(Component.literal("Arrêter l'emote"), b -> {
         play("stop");
         this.onClose();
      }).pos(x, y + 6).size(w, h).build());
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
      PinHud.hideNow();
      Fx.round(g, this.width / 2 - 110, this.height / 2 - 84, 220, 190, 10, 0xD0101820);
      g.text(this.font, "Emotes — cliquez pour jouer", this.width / 2 - this.font.width("Emotes — cliquez pour jouer") / 2, this.height / 2 - 74, 0xFF7CF5C2);
      super.extractRenderState(g, mx, my, pt);
   }
}
