package fr.emero.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * HUD d'expérience en jeu (client) : panneau de niveau animé, gains flottants par métier, bannières de montée de niveau
 * avec particules. Alimenté par le paquet {@link Net.Hud} envoyé à chaque gain d'XP.
 */
final class EmeroHud {
   private static final long SHOW_MS = 7000L;
   private static final int GOLD = 0xFFFFD166;
   private static final int ACC = 0xFF3DDC84;
   private static final int ACC_HOT = 0xFF6BF0A6;
   private static final int PANEL = 0xE60E1116;
   private static final int BORDER = 0xFF2A323E;

   private static final class Pop {
      String text;
      int color;
      long born;
      double amount;
      String key;
   }

   private static final class Banner {
      String title;
      String sub;
      String extra;
      int color;
      long born;
      boolean big;
   }

   private static final List<Pop> POPS = new ArrayList<>();
   private static final List<Banner> BANNERS = new ArrayList<>();
   private static long lastGain;
   private static long lastFrame;
   private static long rolloverAt;
   private static double disp;
   private static double target;
   private static long level;
   private static long xp;
   private static long next;
   private static long max = 100L;
   private static String jobName = "";
   private static String jobId = "";
   private static long jobLevel;
   private static double jobDisp;
   private static double jobTarget;
   /** Dernière montée de niveau (pour les effets dans l'écran Émero). */
   static long levelUpAt;

   private EmeroHud() {
   }

   static int jobColor(String job) {
      return switch (job) {
         case "miner" -> 0xFF9AA5B1;
         case "lumber" -> 0xFFC08A52;
         case "farmer" -> 0xFF7BD66B;
         case "hunter" -> 0xFFFF6B6B;
         case "crafter" -> 0xFFFFA94D;
         case "explorer" -> 0xFF6BA8FF;
         default -> ACC;
      };
   }

   private static long n(String[] f, int i) {
      return i < f.length ? Snap.n(f[i]) : 0L;
   }

   private static double frac(long v, long a, long b) {
      return b <= a ? 1.0 : Math.max(0.0, Math.min(1.0, (double)(v - a) / (double)(b - a)));
   }

   /** Champs : G, centi, job, jobName, jobCenti, level, xp, start, next, max, lvlGained, reward, jobLevel, jobLvlGained, jobReward, jobXp, jobStart, jobNext, jobMax, unlocks. */
   static void receive(String[] f) {
      long now = System.currentTimeMillis();
      long centi = n(f, 1);
      String job = f.length > 2 ? f[2] : "";
      long lvl = n(f, 5);
      long gained = n(f, 10);
      long reward = n(f, 11);
      long jgain = n(f, 13);
      long jreward = n(f, 14);
      String unlocks = f.length > 19 ? f[19] : "";
      synchronized (POPS) {
         if (gained > 0L) {
            disp = 1.0;
            rolloverAt = now + 550L;
            levelUpAt = now;
            Banner b = new Banner();
            b.title = "NOUVEAU NIVEAU " + lvl;
            String rank = emero.Levels.title((int)lvl);
            b.sub = rank.toUpperCase(java.util.Locale.ROOT) + (reward > 0L ? "  ·  PRIME +" + emero.Money.number(reward) : "  ·  PRIME SUSPENDUE");
            b.extra = "Progression franchie : niveau " + Math.max(1L, lvl - gained) + " → " + lvl;
            b.color = GOLD;
            b.born = now;
            b.big = true;
            BANNERS.add(b);
            while (BANNERS.size() > 3) BANNERS.remove(0);
         }

         level = lvl;
         xp = n(f, 6);
         next = n(f, 8);
         max = n(f, 9);
         target = lvl >= max ? 1.0 : frac(xp, n(f, 7), next);
         if (!job.isEmpty()) {
            jobId = job;
            jobName = f.length > 3 ? f[3] : job;
            jobLevel = n(f, 12);
            jobTarget = n(f, 18) <= jobLevel ? 1.0 : frac(n(f, 15), n(f, 16), n(f, 17));
            if (jgain > 0L) {
               jobDisp = 0.0;
               Banner b = new Banner();
               b.title = jobName.toUpperCase() + "  ·  NIVEAU " + jobLevel;
               b.sub = jreward > 0L ? "Prime  +" + emero.Money.number(jreward) : "Nouveau palier";
               b.extra = unlocks.isEmpty() ? "" : "Débloqué : " + unlocks;
               b.color = jobColor(job);
               b.born = now;
               BANNERS.add(b);
               while (BANNERS.size() > 3) BANNERS.remove(0);
            }
         }

         if (centi > 0L) {
            addPop("xp", "+%.1f XP", centi / 100.0, ACC_HOT, now);
         }

         if (!job.isEmpty() && n(f, 4) > 0L) {
            addPop("job:" + job, "+%.1f " + jobName, n(f, 4) / 100.0, jobColor(job), now);
         }

         lastGain = now;
      }
   }

   private static void addPop(String key, String fmt, double amount, int color, long now) {
      for (Pop p : POPS) {
         if (p.key.equals(key) && now - p.born < 900L) {
            p.amount += amount;
            p.text = String.format(fmt, p.amount);
            p.born = now - 150L;
            return;
         }
      }

      Pop p = new Pop();
      p.key = key;
      p.amount = amount;
      p.text = String.format(fmt, amount);
      p.color = color;
      p.born = now;
      POPS.add(p);
      if (POPS.size() > 6) {
         POPS.remove(0);
      }
   }

   private static double easeOut(double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      return 1.0 - Math.pow(1.0 - t, 3.0);
   }

   private static double easeBack(double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      double c = 1.70158;
      return 1.0 + (c + 1.0) * Math.pow(t - 1.0, 3.0) + c * Math.pow(t - 1.0, 2.0);
   }

   /** Couleur ARGB avec opacité (en évitant les alphas quasi nuls que le rendu de texte traite comme opaques). */
   static int alpha(int argb, double a) {
      int al = (int)Math.round(Math.max(0.0, Math.min(1.0, a)) * ((argb >>> 24) & 0xFF));
      return al < 6 ? 0 : al << 24 | argb & 0xFFFFFF;
   }

   private static void text(GuiGraphicsExtractor g, Font f, String s, int x, int y, int c) {
      if ((c >>> 24) != 0) {
         g.text(f, s, x, y, c);
      }
   }

   static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return;
      }

      long now = System.currentTimeMillis();
      double dts = lastFrame == 0L ? 0.016 : Math.min(0.1, (now - lastFrame) / 1000.0);
      lastFrame = now;
      int W = mc.getWindow().getGuiScaledWidth();
      int H = mc.getWindow().getGuiScaledHeight();
      Font font = mc.font;
      synchronized (POPS) {
         if (rolloverAt != 0L && now >= rolloverAt) {
            rolloverAt = 0L;
            disp = 0.0;
         }

         if (rolloverAt == 0L) {
            disp += (target - disp) * Math.min(1.0, dts * 5.0);
         }

         jobDisp += (jobTarget - jobDisp) * Math.min(1.0, dts * 5.0);
         panel(g, font, now, W);
         pops(g, font, now, W);
         banner(g, font, now, W, H);
      }
      ReforgedToasts.render(g, font, now, W, H);
   }

   private static void panel(GuiGraphicsExtractor g, Font font, long now, int W) {
      long age = now - lastGain;
      if (lastGain == 0L || age > SHOW_MS + 520L) return;
      boolean anim = ClientPrefs.animations();
      double slideIn = anim ? easeBack(age / 420.0) : 1.0;
      double slideOut = age > SHOW_MS ? easeOut((age - SHOW_MS) / 520.0) : 0.0;
      double vis = Math.max(0.0, slideIn) * (1.0 - slideOut);
      int w = 176;
      int h = 40;
      int x = W - 10 - (int)Math.round((w + 10) * vis);
      int y = 10;
      boolean fresh = now - levelUpAt < 1800L;
      double pulse = anim ? 0.5 + 0.5 * Math.sin(now / 170.0) : 0.5;
      if (anim) Fx.glow(g, x, y, w, h, fresh ? GOLD : ACC, vis * (fresh ? 0.5 + 0.5 * pulse : 0.18), 3);
      Fx.round(g, x - 1, y - 1, w + 2, h + 2, 11, alpha(fresh ? GOLD : 0xFF2C4A44, vis * 0.9));
      Fx.round(g, x, y, w, h, 10, alpha(0xFF0B1218, vis * 0.94));
      Fx.gradV(g, x + 3, y + 3, w - 6, h / 2 - 2, alpha(0xFF1A3340, vis * 0.5), alpha(0xFF0B1218, 0.0));
      // Médaille ronde du niveau.
      int bs = 28;
      int bx0 = x + 6, by0 = y + 6;
      Fx.round(g, bx0, by0, bs, bs, 14, alpha(fresh ? Fx.mix(GOLD, 0xFFFFFFFF, pulse * 0.4) : GOLD, vis));
      Fx.round(g, bx0 + 2, by0 + 2, bs - 4, bs - 4, 12, alpha(0xFF1A1508, vis));
      String lv = String.valueOf(level);
      text(g, font, lv, bx0 + bs / 2 - font.width(lv) / 2, by0 + 10, alpha(GOLD, vis));
      int bx = x + 42;
      int bw = w - 52;
      String title = level >= max ? "NIVEAU MAX" : "NIVEAU " + level;
      text(g, font, title, bx, y + 6, alpha(0xFFF0F7FA, vis));
      if (!jobId.isEmpty()) {
         String jt = jobName + " " + jobLevel;
         text(g, font, jt, bx + bw - font.width(jt), y + 6, alpha(jobColor(jobId), vis));
      }
      Fx.round(g, bx, y + 18, bw, 6, 3, alpha(0xFF05090D, vis));
      int fw = (int)Math.round(Math.max(0.0, Math.min(1.0, disp)) * (bw - 2));
      if (fw > 1) {
         Fx.round(g, bx + 1, y + 19, fw, 4, 2, alpha(ACC, vis));
         g.fill(bx + 3, y + 19, bx + fw - 1, y + 20, alpha(0x55FFFFFF, vis));
         if (anim) {
            int sx = (int)((now / 9) % (fw + 28)) - 14;
            int s0 = Math.max(0, sx), s1 = Math.min(fw - 2, sx + 12);
            if (s1 > s0) g.fill(bx + 2 + s0, y + 19, bx + 2 + s1, y + 23, alpha(0x66FFFFFF, vis));
         }
      }
      text(g, font, level >= max ? "EXPÉRIENCE COMPLÈTE" : xp + " / " + next + " XP", bx, y + 28, alpha(MUTED_TEXT(), vis));
   }

   private static int MUTED_TEXT() { return 0xFF9BA5B2; }

   private static void pops(GuiGraphicsExtractor g, Font font, long now, int W) {
      POPS.removeIf(p -> now - p.born > 1900L);
      int i = 0;

      for (Pop p : POPS) {
         double t = (now - p.born) / 1900.0;
         double a = t < 0.7 ? 1.0 : 1.0 - (t - 0.7) / 0.3;
         int y = 66 + i * 11 - (int)(easeOut(Math.min(1.0, t * 3.0)) * 6.0) - (int)(t * 8.0);
         int x = W - 12 - font.width(p.text) - (int)((1.0 - easeOut(Math.min(1.0, t * 5.0))) * 24.0);
         text(g, font, p.text, x, y, alpha(p.color | 0xFF000000, a));
         i++;
      }
   }

   private static void banner(GuiGraphicsExtractor g, Font font, long now, int W, int H) {
      if (BANNERS.isEmpty()) return;
      Banner b = BANNERS.get(0);
      long life = b.big ? 4700L : 3600L;
      if (b.born > now) return;
      long age = now - b.born;
      if (age > life) {
         BANNERS.remove(0);
         if (!BANNERS.isEmpty()) BANNERS.get(0).born = now;
         return;
      }
      boolean anim = ClientPrefs.animations();
      double in = anim ? easeBack(age / 420.0) : 1.0;
      double out = age > life - 550L ? (age - (life - 550L)) / 550.0 : 0.0;
      double a = Math.max(0.0, Math.min(1.0, in * (1.0 - out)));
      int cx = W / 2;
      int panelW = Math.min(b.big ? 448 : 330, W - 28);
      int bh = b.big ? 78 : 56;
      int y = H / 4 - bh / 2 - (int)((1.0 - Math.min(1.0, in)) * 20.0);
      int left = cx - panelW / 2;
      int right = cx + panelW / 2;
      // Plaque principale, bordures lumineuses et accent vertical.
      Fx.round(g, left - 3, y - 3, right - left + 6, bh + 6, 16, alpha(0xCC05070A, a));
      Fx.round(g, left - 1, y - 1, right - left + 2, bh + 2, 14, alpha(b.color | 0xFF000000, a * 0.85));
      Fx.round(g, left, y, right - left, bh, 13, alpha(0xF00D1118, a));
      int bc = b.color | 0xFF000000;
      Fx.gradH(g, left + 8, y + 3, right - left - 16, bh - 6, Fx.a(Fx.mix(0xFF0D1118, bc, 0.30), a), Fx.a(0xFF0D1118, a * 0.6));
      if (anim) {
         Fx.glow(g, left, y, right - left, bh, bc, a * (0.5 + 0.4 * Fx.pulse(now, 650.0, 0.0)), 6);
         Fx.sheen(g, left, y, right - left, bh, age, 1400.0, a);
         Fx.motes(g, left, y - 10, right - left, bh + 20, now, 18, Fx.lighten(bc, 0.4), 77);
         if (b.big && age < 1400L) {
            double k = age / 1400.0;
            double vk = 1.0 - k;
            for (int i = 0; i < 8; i++) {
               int al = (int)(vk * (0.45 - i * 0.05) * 255);
               if (al > 0) {
                  int c2 = (al << 24) | (bc & 0xFFFFFF);
                  g.fill(0, i, W, i + 1, c2);
                  g.fill(0, H - i - 1, W, H - i, c2);
                  g.fill(i, 0, i + 1, H, c2);
                  g.fill(W - i - 1, 0, W - i, H, c2);
               }
            }
            Fx.ring(g, cx, y + bh / 2, Fx.easeOut(k) * 150, bc, vk, 2);
            Fx.ring(g, cx, y + bh / 2, Fx.easeOut(k) * 100, 0xFFFFFFFF, vk * 0.7, 1);
         }
      }
      // Médaillon / emblème.
      if (b.big) {
         double pulse = anim ? 0.5 + 0.5 * Math.sin(now / 130.0) : 0.5;
         int med = left + 14;
         g.fill(med, y + 17, med + 44, y + 61, alpha(GOLD, a * (0.72 + pulse * 0.28)));
         g.fill(med + 2, y + 19, med + 42, y + 59, alpha(0xFF17130B, a));
         text(g, font, "★", med + 22 - font.width("★") / 2, y + 34, alpha(GOLD, a));
      }
      int textCx = b.big ? left + 58 + (panelW - 72) / 2 : cx;
      int titleW = font.width(b.title);
      int ty = y + (b.big ? 15 : 11);
      int shown = anim ? Math.min(b.title.length(), (int)(age / (b.big ? 30L : 42L)) + 1) : b.title.length();
      String title = b.title.substring(0, shown);
      boolean flash = anim && age < 420L && (age / 100L) % 2 == 0;
      int titleCol = flash ? 0xFFFFFFFF : (b.color | 0xFF000000);
      text(g, font, title, textCx - titleW / 2, ty, alpha(titleCol, a));
      if (age > 270L && !b.sub.isEmpty()) {
         String sub = b.sub;
         int subCol = b.big ? 0xFFE8ECF1 : 0xFFD8E1EA;
         text(g, font, sub, textCx - font.width(sub) / 2, ty + 18, alpha(subCol, a));
      }
      if (age > 650L && !b.extra.isEmpty()) {
         String ex = b.extra.length() > 62 ? b.extra.substring(0, 61) + "…" : b.extra;
         text(g, font, ex, textCx - font.width(ex) / 2, ty + 34, alpha(ACC_HOT, a));
      }
      // Trait animé de célébration sous le titre.
      if (b.big) {
         int lineW = (int)((panelW - 90) * (anim ? easeOut(age / 700.0) : 1.0));
         int lineX = cx - lineW / 2;
         g.fill(lineX, y + bh - 7, lineX + lineW, y + bh - 6, alpha(b.color | 0xFF000000, a * 0.9));
      }
      // Particules déterministes : scintillement constant, déplacement fluide et reproductible.
      Random r = new Random(b.born);
      int count = anim ? (b.big ? 54 : 22) : 0;
      for (int i = 0; i < count; i++) {
         double seedX = r.nextDouble();
         double speed = 16.0 + r.nextDouble() * (b.big ? 64.0 : 44.0);
         double delay = r.nextDouble() * 520.0;
         double phase = r.nextDouble() * Math.PI * 2.0;
         int sz = r.nextInt(b.big ? 3 : 2) + 1;
         double tt = Math.max(0.0, age - delay) / 1000.0;
         if (tt <= 0.0 || tt > 1.8) continue;
         double px = left + 8 + seedX * (panelW - 16) + Math.sin(phase + tt * 2.2) * 5.0;
         double py = y + bh + 5 - speed * tt + Math.sin(phase + tt * 3.0) * 3.0;
         int col = i % 3 == 0 ? 0xFFFFFFFF : (i % 3 == 1 ? GOLD : b.color | 0xFF000000);
         int c = alpha(col, (1.0 - tt / 1.8) * a);
         if ((c >>> 24) != 0) g.fill((int)px, (int)py, (int)px + sz, (int)py + sz, c);
      }
   }

}
