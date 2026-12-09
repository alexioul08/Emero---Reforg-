package fr.emero.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Suivi à l'écran des quêtes épinglées (3 au maximum), avec barre de progression. */
final class PinHud {
   private record Pin(String id, String title, long progress, long required, boolean done) {
   }

   private static volatile List<Pin> pins = List.of();
   private static volatile long hideUntil;

   /** Appelé à chaque image par nos écrans plein cadre : le suivi se masque pendant qu'ils sont ouverts. */
   static void hideNow() {
      hideUntil = System.currentTimeMillis() + 400L;
   }

   private PinHud() {
   }

   static void receive(String raw) {
      List<Pin> l = new ArrayList<>();
      for (String line : raw.split("\n")) {
         String[] f = line.split("\t", -1);
         if (f.length < 5) continue;
         try {
            l.add(new Pin(f[0], f[1], Long.parseLong(f[2]), Math.max(1L, Long.parseLong(f[3])), f[4].equals("COMPLETED")));
         } catch (NumberFormatException ignored) {
            // ligne invalide : ignorée
         }
      }
      pins = l;
   }

   static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
      Minecraft mc = Minecraft.getInstance();
      List<Pin> l = pins;
      if (mc.player == null || l.isEmpty() || System.currentTimeMillis() < hideUntil) return;
      Font font = mc.font;
      long now = System.currentTimeMillis();
      int x = 8, y = 54, w = 132;
      Fx.round(g, x, y, w, 14, 7, 0xB00B1218);
      g.text(font, "Quêtes épinglées", x + 8, y + 3, 0xFF7CF5C2);
      y += 18;
      for (Pin p : l) {
         int h = 26;
         int accent = p.done() ? 0xFFFFD166 : 0xFF35E6A1;
         Fx.round(g, x, y, w, h, 7, 0xB00B1218);
         String t = p.title();
         if (font.width(t) > w - 16) {
            while (t.length() > 3 && font.width(t + "…") > w - 16) t = t.substring(0, t.length() - 1);
            t = t + "…";
         }
         g.text(font, t, x + 8, y + 4, 0xFFF0F7FA);
         int bx = x + 8, by = y + 16, bw = w - 16;
         Fx.round(g, bx, by, bw, 5, 2, 0xFF1B2D40);
         double f = p.done() ? 1.0 : Math.min(1.0, (double) p.progress() / p.required());
         int fw = (int) Math.round(bw * f);
         if (fw > 3) {
            int col = p.done() ? Fx.mix(accent, 0xFFFFFFFF, 0.25 + 0.25 * Fx.pulse(now, 900, 0)) : accent;
            Fx.round(g, bx, by, fw, 5, 2, col);
         }
         y += h + 4;
      }
   }
}
