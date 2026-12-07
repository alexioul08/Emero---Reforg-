package fr.emero.mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Notifications discrètes en haut à gauche : quête terminée, gain d'Émeris, niveau de saison.
 * Alimentées par le serveur (lignes « N » de l'instantané Reforgé), affichées même hors du hub.
 */
final class ReforgedToasts {
   private static final long LIFE = 4200L;
   private static final int MAX = 4;
   private static final List<Toast> TOASTS = new ArrayList<>();

   private static final class Toast {
      String type;
      String title;
      String sub;
      long born;
   }

   private ReforgedToasts() {
   }

   static void push(String type, String title, String sub) {
      synchronized (TOASTS) {
         Toast t = new Toast();
         t.type = type;
         t.title = title;
         t.sub = sub;
         t.born = System.currentTimeMillis();
         TOASTS.add(t);
         while (TOASTS.size() > MAX) TOASTS.remove(0);
      }
   }

   private static int color(String type) {
      return switch (type) {
         case "QUEST" -> 0xFF35E6A1;
         case "EMERALDS" -> 0xFFFFD166;
         case "LEVEL" -> 0xFF5CCBFF;
         default -> 0xFFC6A1FF;
      };
   }

   private static String icon(String type) {
      return switch (type) {
         case "QUEST" -> "✔";
         case "EMERALDS" -> "Ɇ";
         case "LEVEL" -> "▲";
         default -> "★";
      };
   }

   static void render(GuiGraphicsExtractor g, Font font, long now, int W, int H) {
      boolean anim = ClientPrefs.animations();
      synchronized (TOASTS) {
         int y = 12;
         for (Iterator<Toast> it = TOASTS.iterator(); it.hasNext(); ) {
            Toast t = it.next();
            long age = now - t.born;
            if (age > LIFE) {
               it.remove();
               continue;
            }
            double in = anim ? Fx.easeBack(age / 480.0) : 1.0;
            double out = age > LIFE - 500 ? (age - (LIFE - 500)) / 500.0 : 0.0;
            double a = Math.max(0.0, Math.min(1.0, Math.min(1.0, in) * (1.0 - out)));
            int w = Math.min(220, Math.max(160, Math.max(font.width(t.title), font.width(t.sub)) + 46));
            int h = 34;
            int x = 8 - (int)((1.0 - Math.min(1.2, in)) * (w + 8));
            int c = color(t.type);
            if (anim) Fx.glow(g, x, y, w, h, c, a * (0.5 + 0.4 * Fx.pulse(now, 700.0, 0.0)), 4);
            Fx.round(g, x - 1, y - 1, w + 2, h + 2, 9, Fx.a(Fx.mix(0xFF2A3A47, c, 0.55), a));
            Fx.round(g, x, y, w, h, 8, Fx.a(0xFF0A1019, a * 0.96));
            Fx.gradH(g, x + 4, y + 2, w - 8, h - 4, Fx.a(Fx.mix(0xFF0E1A26, c, 0.30), a), Fx.a(0xFF0A1019, a * 0.5));
                        Fx.gradV(g, x + 1, y + 6, 3, h - 12, Fx.a(Fx.lighten(c, 0.35), a), Fx.a(Fx.darken(c, 0.2), a));
            if (anim) Fx.sheen(g, x + 3, y + 2, w - 6, h - 4, now - t.born + 400L, 1500.0, a);
            Fx.round(g, x + 8, y + 8, 18, 18, 9, Fx.a(Fx.darken(c, 0.6), a));
            g.text(font, icon(t.type), x + 14, y + 13, Fx.a(Fx.lighten(c, 0.2), a));
            g.text(font, fit(font, t.title, w - 40), x + 30, y + 8, Fx.a(0xFFFFFFFF, a));
            g.text(font, fit(font, t.sub, w - 40), x + 30, y + 20, Fx.a(0xFFB4C7D3, a));
            if (anim && age < 900L) {
               for (int k = 0; k < 6; k++) {
                  double ang = k * Math.PI / 3.0 + age / 120.0;
                  double r = 4 + age / 900.0 * 22.0;
                  Fx.sparkle(g, (int)(x + 16 + Math.cos(ang) * r), (int)(y + 17 + Math.sin(ang) * r * 0.7), 1, c, a * (1.0 - age / 900.0));
               }
            }
            int bw = (int)((w - 3) * (1.0 - age / (double)LIFE));
            g.fill(x + 4, y + h - 2, x + 4 + Math.max(0, bw), y + h - 1, Fx.a(c, a * 0.9));
            y += h + 5;
         }
      }
   }

   private static String fit(Font f, String s, int maxW) {
      if (s == null) return "";
      if (f.width(s) <= maxW) return s;
      while (s.length() > 1 && f.width(s + "…") > maxW) s = s.substring(0, s.length() - 1);
      return s + "…";
   }

   private static double easeOut(double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      return 1.0 - Math.pow(1.0 - t, 3.0);
   }
}
