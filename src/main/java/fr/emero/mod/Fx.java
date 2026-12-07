package fr.emero.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Boîte à outils d'effets visuels (dégradés, lueurs, brillances, particules, confettis, anneaux).
 * Tout est dessiné avec {@code GuiGraphicsExtractor.fill} uniquement. Chaque appelant décide, via
 * {@link ClientPrefs#animations()}, s'il appelle les effets animés.
 */
final class Fx {
   private Fx() { }

   // ───────────────────────── Couleurs et courbes ─────────────────────────
   /** Multiplie l'opacité d'une couleur ARGB par f (0..1). */
   static int a(int c, double f) {
      int al = (int)Math.round(((c >>> 24) & 0xFF) * Math.max(0.0, Math.min(1.0, f)));
      return (al << 24) | (c & 0xFFFFFF);
   }

   static int mix(int c1, int c2, double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      int al = (int)Math.round(((c1 >>> 24) & 0xFF) * (1 - t) + ((c2 >>> 24) & 0xFF) * t);
      int r = (int)Math.round(((c1 >> 16) & 0xFF) * (1 - t) + ((c2 >> 16) & 0xFF) * t);
      int g = (int)Math.round(((c1 >> 8) & 0xFF) * (1 - t) + ((c2 >> 8) & 0xFF) * t);
      int b = (int)Math.round((c1 & 0xFF) * (1 - t) + (c2 & 0xFF) * t);
      return (al << 24) | (r << 16) | (g << 8) | b;
   }

   static int lighten(int c, double t) {
      return mix(c, 0xFFFFFFFF, t);
   }

   static int darken(int c, double t) {
      return mix(c, 0xFF000000, t);
   }

   /** Arc-en-ciel doux (teinte 0..1) pour les effets de victoire. */
   static int hue(double h) {
      h = h - Math.floor(h);
      double r = Math.max(0, Math.min(1, Math.abs(h * 6 - 3) - 1));
      double g = Math.max(0, Math.min(1, 2 - Math.abs(h * 6 - 2)));
      double b = Math.max(0, Math.min(1, 2 - Math.abs(h * 6 - 4)));
      int ir = (int)(90 + 165 * r), ig = (int)(90 + 165 * g), ib = (int)(90 + 165 * b);
      return 0xFF000000 | (ir << 16) | (ig << 8) | ib;
   }

   static double clamp(double t) {
      return Math.max(0.0, Math.min(1.0, t));
   }

   static double easeOut(double t) {
      t = clamp(t);
      return 1.0 - Math.pow(1.0 - t, 3.0);
   }

   static double easeBack(double t) {
      t = clamp(t);
      double c = 1.7;
      return 1.0 + (c + 1.0) * Math.pow(t - 1.0, 3.0) + c * Math.pow(t - 1.0, 2.0);
   }

   /** Rebond élastique (dépasse 1 puis se stabilise). */
   static double elastic(double t) {
      t = clamp(t);
      if (t == 0.0 || t == 1.0) return t;
      return Math.pow(2.0, -9.0 * t) * Math.sin((t * 10.0 - 0.75) * (2.0 * Math.PI / 3.0)) + 1.0;
   }

   /** Entrée échelonnée : progression 0..1 de l'élément i, démarrant {@code i*gap} ms après {@code start}. */
   static double stagger(long now, long start, int i, int gap, int dur) {
      return easeOut((now - start - (long) i * gap) / (double) dur);
   }

   /** Onde douce 0..1 de période en ms. */
   static double pulse(long now, double periodMs, double phase) {
      return 0.5 + 0.5 * Math.sin(now / periodMs * 2.0 * Math.PI + phase);
   }

   private static int hash(int n) {
      n = (n << 13) ^ n;
      return n * (n * n * 15731 + 789221) + 1376312589;
   }

   private static double rnd(int seed) {
      return (hash(seed) & 0x7FFFFFFF) / (double) 0x7FFFFFFF;
   }

   // ───────────────────────── Dégradés et formes ─────────────────────────
   static void gradV(GuiGraphicsExtractor g, int x, int y, int w, int h, int top, int bottom) {
      if (w <= 0 || h <= 0) return;
      int steps = Math.min(h, 40);
      for (int i = 0; i < steps; i++) {
         int y1 = y + h * i / steps, y2 = y + h * (i + 1) / steps;
         if (y2 > y1) g.fill(x, y1, x + w, y2, mix(top, bottom, steps == 1 ? 0 : i / (double)(steps - 1)));
      }
   }

   static void gradH(GuiGraphicsExtractor g, int x, int y, int w, int h, int left, int right) {
      if (w <= 0 || h <= 0) return;
      int steps = Math.min(w, 48);
      for (int i = 0; i < steps; i++) {
         int x1 = x + w * i / steps, x2 = x + w * (i + 1) / steps;
         if (x2 > x1) g.fill(x1, y, x2, y + h, mix(left, right, steps == 1 ? 0 : i / (double)(steps - 1)));
      }
   }

   /** Rectangle aux coins coupés. */
   static void rr(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) {
      g.fill(x + 1, y, x + w - 1, y + h, c);
      g.fill(x, y + 1, x + w, y + h - 1, c);
   }

   /** Rectangle arrondi (rayon r en pixels, coins en escalier). */
   static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int c) {
      r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
      for (int i = 0; i < r; i++) {
         double dy = r - i - 0.5;
         int inset = (int)Math.round(r - Math.sqrt(Math.max(0.0, r * (double) r - dy * dy)));
         g.fill(x + inset, y + i, x + w - inset, y + i + 1, c);
         g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, c);
      }
      if (h - 2 * r > 0) g.fill(x, y + r, x + w, y + h - r, c);
   }

   static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) {
      g.fill(x + 1, y, x + w - 1, y + 1, c);
      g.fill(x + 1, y + h - 1, x + w - 1, y + h, c);
      g.fill(x, y + 1, x + 1, y + h - 1, c);
      g.fill(x + w - 1, y + 1, x + w, y + h - 1, c);
   }

   /** Halo : contours concentriques à opacité décroissante autour d'un rectangle. */
   static void glow(GuiGraphicsExtractor g, int x, int y, int w, int h, int color, double strength, int radius) {
      if (strength <= 0.01) return;
      for (int i = 1; i <= radius; i++) {
         double f = strength * Math.pow(1.0 - (i - 1) / (double) radius, 2.0) * 0.5;
         outline(g, x - i, y - i, w + 2 * i, h + 2 * i, a(color, f));
      }
   }

   /** Bande de lumière qui traverse le rectangle (largeur ~ 18 px), période en ms. */
   static void sheen(GuiGraphicsExtractor g, int x, int y, int w, int h, long now, double periodMs, double strength) {
      if (w < 8 || h < 2) return;
      double p = (now % (long) periodMs) / periodMs;
      int bw = 18;
      int sx = x - bw + (int)((w + bw) * p);
      for (int i = 0; i < bw; i++) {
         int cx0 = sx + i;
         if (cx0 < x || cx0 >= x + w) continue;
         double k = 1.0 - Math.abs(i - bw / 2.0) / (bw / 2.0);
         g.fill(cx0, y, cx0 + 1, y + h, a(0xFFFFFFFF, k * 0.30 * strength));
      }
   }

   /** Rayures diagonales défilantes (à réserver à de petites surfaces : bannières, en-têtes). */
   static void stripes(GuiGraphicsExtractor g, int x, int y, int w, int h, int color, double alpha, long now) {
      int off = (int)((now / 45) % 16);
      for (int row = 0; row < h; row++) {
         int start = ((row + off) % 16) - 16;
         for (int sx = start; sx < w; sx += 16) {
            int x1 = Math.max(0, sx), x2 = Math.min(w, sx + 5);
            if (x2 > x1) g.fill(x + x1, y + row, x + x2, y + row + 1, a(color, alpha));
         }
      }
   }

   static void sparkle(GuiGraphicsExtractor g, int x, int y, int size, int color, double alpha) {
      g.fill(x - size, y, x + size + 1, y + 1, a(color, alpha));
      g.fill(x, y - size, x + 1, y + size + 1, a(color, alpha));
      g.fill(x - 1, y - 1, x + 2, y + 2, a(0xFFFFFFFF, alpha));
   }

   /** Anneau (approximé par des points) de rayon r. */
   static void ring(GuiGraphicsExtractor g, int cx, int cy, double r, int color, double alpha, int thick) {
      if (alpha <= 0.01 || r < 1) return;
      int n = (int)Math.max(16, Math.min(96, r * 1.6));
      for (int i = 0; i < n; i++) {
         double ang = i * 2.0 * Math.PI / n;
         int px = (int)Math.round(cx + Math.cos(ang) * r), py = (int)Math.round(cy + Math.sin(ang) * r * 0.78);
         g.fill(px, py, px + thick, py + thick, a(color, alpha));
      }
   }

   /** Rayons de lumière tournants autour d'un point (victoire). */
   static void rays(GuiGraphicsExtractor g, int cx, int cy, double inner, double outer, int color, double alpha, long now, int count) {
      for (int i = 0; i < count; i++) {
         double ang = i * 2.0 * Math.PI / count + now / 2600.0;
         double len = outer * (0.7 + 0.3 * Math.sin(now / 380.0 + i * 1.7));
         int steps = (int)Math.max(4, (len - inner) / 3);
         for (int s = 0; s < steps; s++) {
            double rr = inner + (len - inner) * s / steps;
            double k = 1.0 - s / (double) steps;
            int px = (int)Math.round(cx + Math.cos(ang) * rr), py = (int)Math.round(cy + Math.sin(ang) * rr * 0.78);
            g.fill(px, py, px + 2, py + 2, a(color, alpha * k * 0.8));
         }
      }
   }

   /** Poussières lumineuses qui montent doucement (positions déterministes, scintillement). */
   static void motes(GuiGraphicsExtractor g, int x, int y, int w, int h, long now, int count, int color, int seed) {
      for (int i = 0; i < count; i++) {
         double sp = 0.012 + rnd(seed + i * 7) * 0.02;
         double t = (now * sp / 60.0 + rnd(seed + i * 13) * 100.0);
         double fy = 1.0 - (t - Math.floor(t));
         int px = x + (int)(rnd(seed + i * 31) * w + Math.sin(now / 900.0 + i) * 4);
         int py = y + (int)(fy * h);
         double tw = 0.35 + 0.65 * (0.5 + 0.5 * Math.sin(now / 340.0 + i * 2.1));
         double edge = Math.min(1.0, Math.min(fy, 1.0 - fy) * 5.0);
         int sz = rnd(seed + i * 5) > 0.82 ? 2 : 1;
         g.fill(px, py, px + sz, py + sz, a(color, 0.55 * tw * edge));
      }
   }

   // ───────────────────────── Particules ─────────────────────────
   /** Système de particules (confettis, étincelles) plafonné pour rester léger. */
   static final class Field {
      private static final int MAX = 300;
      private static final int[] PARTY = {0xFF35E6A1, 0xFF5CCBFF, 0xFFFFD166, 0xFFC6A1FF, 0xFFFF8FB8, 0xFFFFB45E};
      private final List<P> ps = new ArrayList<>();
      private long last;
      private int seq;

      private static final class P {
         double x, y, vx, vy, life, max, g;
         int color, size;
         boolean spark;
      }

      boolean active() {
         return !ps.isEmpty();
      }

      void clear() {
         ps.clear();
      }

      /** Explosion de confettis depuis un point. */
      void burst(double cx, double cy, int n, int[] colors, double power) {
         int[] cols = colors == null || colors.length == 0 ? PARTY : colors;
         for (int i = 0; i < n && ps.size() < MAX; i++) {
            P p = new P();
            double ang = rnd(++seq * 3) * Math.PI * 2.0;
            double sp = (0.4 + rnd(++seq * 5) * 0.9) * power;
            p.x = cx;
            p.y = cy;
            p.vx = Math.cos(ang) * sp * 60.0;
            p.vy = Math.sin(ang) * sp * 60.0 - 30.0 * power;
            p.g = 110.0;
            p.max = p.life = 0.9 + rnd(++seq * 7) * 1.1;
            p.color = cols[(int)(rnd(++seq * 11) * cols.length) % cols.length];
            p.size = rnd(++seq * 13) > 0.7 ? 3 : 2;
            p.spark = rnd(++seq * 17) > 0.65;
            ps.add(p);
         }
      }

      /** Pluie de confettis qui tombent d'une ligne (ex. haut de la fenêtre). */
      void rain(double x, double w, double y, int n, int[] colors) {
         int[] cols = colors == null || colors.length == 0 ? PARTY : colors;
         for (int i = 0; i < n && ps.size() < MAX; i++) {
            P p = new P();
            p.x = x + rnd(++seq * 3) * w;
            p.y = y;
            p.vx = (rnd(++seq * 5) - 0.5) * 40.0;
            p.vy = 20.0 + rnd(++seq * 7) * 50.0;
            p.g = 40.0;
            p.max = p.life = 1.6 + rnd(++seq * 11) * 1.4;
            p.color = cols[(int)(rnd(++seq * 13) * cols.length) % cols.length];
            p.size = 2;
            ps.add(p);
         }
      }

      void render(GuiGraphicsExtractor g, long now) {
         if (ps.isEmpty()) {
            last = now;
            return;
         }
         double dt = last == 0 ? 0.016 : Math.min(0.05, (now - last) / 1000.0);
         last = now;
         for (int i = ps.size() - 1; i >= 0; i--) {
            P p = ps.get(i);
            p.life -= dt;
            if (p.life <= 0) {
               ps.remove(i);
               continue;
            }
            p.vy += p.g * dt;
            p.vx *= 0.992;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            double k = Math.min(1.0, p.life / (p.max * 0.45));
            int x = (int)p.x, y = (int)p.y;
            if (p.spark) {
               g.fill(x, y, x + 1, y + 1, a(0xFFFFFFFF, k));
               g.fill(x - 1, y, x, y + 1, a(p.color, k * 0.8));
               g.fill(x + 1, y, x + 2, y + 1, a(p.color, k * 0.8));
               g.fill(x, y - 1, x + 1, y, a(p.color, k * 0.8));
               g.fill(x, y + 1, x + 1, y + 2, a(p.color, k * 0.8));
            } else {
               int flip = ((int)(p.life * 9.0) & 1) == 0 ? p.size : Math.max(1, p.size - 1);
               g.fill(x, y, x + p.size, y + flip, a(p.color, k));
            }
         }
      }
   }
}
