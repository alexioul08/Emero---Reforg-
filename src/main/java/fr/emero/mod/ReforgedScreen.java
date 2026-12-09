package fr.emero.mod;

import emero.Cosmetics;
import emero.Levels;
import emero.Locker;
import emero.Money;
import emero.Reforged;
import emero.ReforgedView;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * Hub Émero – Reforgé : Accueil, Quêtes, Saisons (Pass à 50 paliers), Progression, accès à l'Économie
 * et Administration. L'écran n'affiche que des données envoyées par le serveur ({@link ReforgedView}) ;
 * chaque bouton envoie une demande que le serveur revalide intégralement.
 *
 * Dessin : uniquement fill / text / fakeItem et widgets Button (alpha 0) / EditBox, comme EmeroScreen.
 */
public class ReforgedScreen extends Screen {
   private static ReforgedScreen current;

   private static final String[] NAV = {"Accueil", "Quêtes", "Pass", "Profil", "Économie", "Admin", "Casier"};
   private static final String[] TITLES = {"Accueil", "Quêtes", "Pass de saison", "Profil", "Économie", "Administration", "Casier de cosmétiques"};
   private static final String[] QCATS = {"Quotidiennes", "Hebdomadaires", "Spéciales", "Scénarisées", "Communautaires"};
   private static final Reforged.Category[] QCAT_ENUM = {Reforged.Category.DAILY, Reforged.Category.WEEKLY, Reforged.Category.SPECIAL, Reforged.Category.STORY, Reforged.Category.COMMUNITY};
   private static final String[] ASUB = {"Saison", "Quêtes", "Pass", "Joueurs", "Journal"};

   // Palette : bleu nuit, accents émeraude / cyan / or.
   private static final int WIN = 0xFF0A0F18;
   private static final int SIDE = 0xFF08111B;
   private static final int HEADER = 0xFF0E1826;
   private static final int CARD = 0xFF121E2C;
   private static final int CARD_HOT = 0xFF1B2D40;
   private static final int BORDER = 0xFF26394D;
   private static final int ACC = 0xFF35E6A1;
   private static final int CYAN = 0xFF5CCBFF;
   private static final int GOLD = 0xFFFFD166;
   private static final int PURPLE = 0xFFC6A1FF;
   private static final int ORANGE = 0xFFFFB45E;
   private static final int RED = 0xFFFF6B6B;
   private static final int TEXT = 0xFFF0F7FA;
   private static final int MUTED = 0xFFB8CCD8;
   private static final int DIM = 0xFF8AA3B3;

   private ReforgedView.Model m;
   private boolean live = true;
   private int tab;
   private int qcat;
   private int qScroll;
   private int selTier = -1;
   private double trackPos;
   private int trackTarget;
   private int asub;
   private long skew;
   private int W, H, px, py, cx, cy, cw, ch;
   private long openedAt = System.currentTimeMillis();
   private long transitionAt = openedAt;
   private long lastFrame;
   private long lastRefresh = openedAt;
   private long levelPulseAt;
   private long gainAt;
   private long gainAmount;
   private double balanceShown = -1;
   private String toast = "";
   private long toastUntil;
   private String confirm = "";
   private long confirmUntil;
   private String[] reveal;
   private long revealAt;
   private String revealIcon = "minecraft:chest";
   private int revealColor = GOLD;
   private final Fx.Field fx = new Fx.Field();
   /** 0 aucun, 1 ouverture, 2 quête/palier, 3 grande célébration : traité au prochain rendu (la mise en page est alors connue). */
   private int pendingBurst = 1;
   private long levelFlashAt;
   private long celebrateAt = -100000L;
   private int lmx, lmy;
   private final Map<String, Double> disp = new HashMap<>();
   private final Map<String, ItemStack> icons = new HashMap<>();
   private final List<Btn> btns = new ArrayList<>();
   private final List<EditBox> boxes = new ArrayList<>();
   private final List<Hit> hits = new ArrayList<>();

   // Champs d'administration conservés entre deux reconstructions.
   private String aSeasonName = "", aDays = "56", aPlayer = "", aXp = "100", aQuestId = "", aQuestTitle = "", aTarget = "*";
   private String aRequired = "10", aEmeralds = "0,50", aQuestXp = "40", aHours = "0", aTierLevel = "1", aTierName = "", aTierAmount = "1", aDelete = "";
   private int aCat = 2, aAct, aDiff = 1, aType;

   private record Hit(int x, int y, int w, int h, String label) { }

   ReforgedScreen(ReforgedView.Model model, int tab) {
      super(Component.literal("Émero Reforgé"));
      this.m = model;
      this.tab = tab >= 0 && tab <= 6 && (tab != 5 || model.admin) ? tab : 0;
      this.skew = model.serverNow - System.currentTimeMillis();
      this.trackTarget = Math.max(0, model.seasonLevel - 2);
      this.trackPos = this.trackTarget;
      this.selTier = Math.max(1, Math.min(model.levels, model.seasonLevel + (model.seasonLevel < model.levels ? 1 : 0)));
      current = this;
      this.setToast(model.message);
      this.applyCelebrate(model);
   }

   // ───────────────────────── Réception ─────────────────────────
   static void receive(boolean open, String data) {
      ReforgedView.Model nm = ReforgedView.parse(data);
      for (String[] n : nm.notes) ReforgedToasts.push(n[0], n[1], n[2]);
      if (open) {
         Minecraft.getInstance().gui.setScreen(new ReforgedScreen(nm, nm.openTab));
      } else if (current != null && current.live) {
         current.update(nm);
      }
   }

   private void update(ReforgedView.Model nm) {
      long now = System.currentTimeMillis();
      if (nm.seasonLevel > this.m.seasonLevel && nm.seasonId.equals(this.m.seasonId)) {
         this.levelPulseAt = now;
         this.levelFlashAt = now;
         this.pendingBurst = 3;
      }
      if (nm.balance > this.m.balance) {
         if (this.pendingBurst < 2) this.pendingBurst = 2;
         this.gainAt = now;
         this.gainAmount = nm.balance - this.m.balance;
      }
      this.m = nm;
      this.skew = nm.serverNow - now;
      this.setToast(nm.message);
      this.applyCelebrate(nm);
      if (this.tab == 5 && !nm.admin) this.tab = 0;
      boolean typing = false;
      for (EditBox b : this.boxes) if (b.isFocused()) typing = true;
      if (!typing) this.rebuild();
   }

   private void applyCelebrate(ReforgedView.Model nm) {
      if (nm.celebrate.startsWith("tier:") && !nm.celebrate.equals("tier:all")) {
         try {
            int lvl = Integer.parseInt(nm.celebrate.substring(5));
            for (ReforgedView.TierRow t : nm.tiers) {
               if (t.level() == lvl) {
                  this.reveal = new String[]{t.name(), typeLabel(t.type()), t.type().name(), String.valueOf(lvl), t.amount() > 0 ? "+" + Money.number(t.amount()) + " Ɇ" : ""};
                  this.revealAt = System.currentTimeMillis();
                  this.revealIcon = tierIcon(t);
                  this.revealColor = tierColor(t);
                }
            }
         } catch (NumberFormatException ignored) {
            // animation ignorée
         }
         this.pendingBurst = 3;
      } else if (nm.celebrate.equals("quest") || nm.celebrate.equals("level")) {
         this.pendingBurst = nm.celebrate.equals("level") ? 3 : 2;
      } else if (nm.celebrate.equals("tier:all")) {
         this.pendingBurst = 3;
         this.revealIcon = "minecraft:chest";
         this.revealColor = GOLD;
         this.reveal = new String[]{"Récompenses récupérées", "Pass saisonnier", "COSMETIC", "", nm.celebrateEmeralds > 0 ? "+" + Money.number(nm.celebrateEmeralds) + " Ɇ" : ""};
         this.revealAt = System.currentTimeMillis();
      }
   }

   private void setToast(String s) {
      if (s != null && !s.isEmpty()) {
         this.toast = s;
         this.toastUntil = System.currentTimeMillis() + 6000L;
      }
   }

   public void onClose() {
      this.live = false;
      current = null;
      super.onClose();
   }

   public void removed() {
      this.live = false;
      current = null;
   }

   protected void init() {
      this.rebuild();
   }

   // ───────────────────────── Réseau ─────────────────────────
   private void send(String action, String s, long a, long b) {
      ClientPacketDistributor.sendToServer(
         new Net.Request(String.join("\u001f", action, s, a + "", b + "", UUID.randomUUID().toString(), "index", "0", "", "")),
         new CustomPacketPayload[0]
      );
   }

   private void go(int t) {
      this.tab = t;
      this.transitionAt = System.currentTimeMillis();
      this.qScroll = 0;
      this.lScroll = 0;
      this.rebuild();
   }

   private long serverNow() {
      return System.currentTimeMillis() + this.skew;
   }

   private boolean anim() {
      return ClientPrefs.animations();
   }

   // ───────────────────────── Construction des widgets ─────────────────────────
   private void rebuild() {
      this.clearWidgets();
      this.btns.clear();
      this.boxes.clear();
      this.hits.clear();
      this.W = Math.min(this.width - 16, 940);
      this.H = Math.min(this.height - 16, 620);
      if (this.W < 420) this.W = Math.max(300, this.width - 8);
      if (this.H < 340) this.H = Math.max(220, this.height - 8);
      this.px = (this.width - this.W) / 2;
      this.py = (this.height - this.H) / 2;
      this.cx = this.px + 8 + this.sbW() + 12;
      this.cy = this.py + 82;
      this.cw = this.W - (this.cx - this.px) - 14;
      this.ch = this.H - 82 - 30;

      if (this.reveal != null) {
         // Ajouté en premier : les widgets ajoutés plus tôt reçoivent le clic en priorité.
         this.btn("", 6, this.px, this.py, this.W, this.H, () -> { this.reveal = null; this.rebuild(); });
      }

      for (int k = 0; k < this.chipCount(); k++) {
         int t = CHIPS[k];
         int[] r = this.sbRect(k);
         this.btn("", 4, r[0], r[1], r[2], r[3], () -> this.go(t)).selected(() -> this.tab == t);
      }
      this.btn(() -> ClientPrefs.animations() ? "Animations : oui" : "Animations : non", 1, this.px + this.W - 134, this.py + this.H - 25, 120, 16, () -> {
         ClientPrefs.setAnimations(!ClientPrefs.animations());
         this.rebuild();
      });

      switch (this.tab) {
         case 1 -> this.questWidgets();
         case 2 -> this.seasonWidgets();
         case 3 -> this.progressWidgets();
         case 6 -> this.casierWidgets();
         case 4 -> this.economyWidgets();
         case 5 -> this.adminWidgets();
         default -> this.homeWidgets();
      }
   }

   private Btn btn(Supplier<String> label, int style, int x, int y, int w, int h, Runnable r) {
      Btn b = new Btn();
      b.label = label;
      b.style = style;
      b.x = x;
      b.y = y;
      b.bw = w;
      b.bh = h;
      b.w = Button.builder(Component.literal(""), x0 -> r.run()).pos(x, y).size(w, h).build();
      b.w.setAlpha(0.0F); // zone de clic uniquement : le rendu est dessiné ici
      this.addRenderableWidget(b.w);
      this.btns.add(b);
      return b;
   }

   private Btn btn(String label, int style, int x, int y, int w, int h, Runnable r) {
      return this.btn(() -> label, style, x, y, w, h, r);
   }

   private EditBox box(int x, int y, int w, String init, String hint, int max, Consumer<String> onChange) {
      EditBox e = new EditBox(this.font, x, y, w, 18, Component.literal(hint));
      e.setMaxLength(max);
      e.setValue(init);
      e.setResponder(onChange);
      this.addRenderableWidget(e);
      this.boxes.add(e);
      return e;
   }

   private ItemStack icon(String id) {
      return this.icons.computeIfAbsent(id, k -> {
         try {
            Identifier i = Identifier.parse(k);
            return BuiltInRegistries.ITEM.containsKey(i) ? new ItemStack((ItemLike)BuiltInRegistries.ITEM.getValue(i)) : new ItemStack(Items.BARRIER);
         } catch (RuntimeException e) {
            return new ItemStack(Items.BARRIER);
         }
      });
   }

   // ───────────────────────── ACCUEIL ─────────────────────────
   /** Position dans le menu : Économie est regroupée sous Profil, Admin vient juste après. */
   private static int navPos(int i) {
      return i == 6 ? 3 : i == 3 || i == 4 ? 4 : i;
   }

   /** Accueil simplifié : 4 cartes (Pass, quêtes du jour, solde, niveau) menant chacune à son écran. */
   private static final int[] HOME = {2, 3, 1, 0};
   private static final int[] HOME_TARGET = {3, 4, 2, 1};

   private int homeCols() {
      return 2;
   }

   // ───────────────────────── MENU PRINCIPAL EN TUILES ─────────────────────────
   private static final int[] CHIPS = {0, 1, 2, 6, 3, 4, 5};
   private static final String[] CHIP_ICON = {"minecraft:nether_star", "minecraft:writable_book", "minecraft:experience_bottle", "minecraft:player_head",
      "minecraft:emerald", "minecraft:command_block", "minecraft:armor_stand"};
   private static final String[] TILE_SUB = {"", "Missions du jour et de la semaine", "50 paliers gratuits", "Équipez votre personnage", "Niveaux et métiers", "Banque, marché, terrains", "Outils"};
   private static final int[] TILE_TAB = {1, 2, 6, 3, 4, 5};

   private int chipCount() {
      return this.m.admin ? CHIPS.length : CHIPS.length - 1;
   }

   /** Largeur de la barre latérale : complète (icône + nom) ou réduite à l'icône sur petite fenêtre. */
   private int sbW() {
      return this.W >= 560 ? 124 : 36;
   }

   /** Géométrie du k-ième onglet de la barre latérale : {x, y, w, h}. */
   private int[] sbRect(int k) {
      int n = this.chipCount();
      int top = this.py + 50;
      int avail = this.H - 50 - 36;
      int h = Math.max(20, Math.min(34, (avail - (n - 1) * 4) / n));
      return new int[]{this.px + 8, top + k * (h + 4), this.sbW(), h};
   }

   private int tileCount() {
      return this.m.admin ? 6 : 5;
   }

   /** Géométrie d'une tuile : {x, y, w, h}. 3 par ligne, la seconde ligne se répartit sur toute la largeur. */
   private int[] tileRect(int i) {
      int n = this.tileCount();
      int top = this.cy + 56;
      int availH = this.ch - 56;
      int gap = 10;
      int th = Math.max(70, (availH - gap) / 2);
      int row = i < 3 ? 0 : 1;
      int inRow = row == 0 ? Math.min(3, n) : n - 3;
      int idx = row == 0 ? i : i - 3;
      int tw = (this.cw - gap * (inRow - 1)) / inRow;
      return new int[]{this.cx + idx * (tw + gap), top + row * (th + gap), tw, th};
   }

   private void homeWidgets() {
      for (int i = 0; i < this.tileCount(); i++) {
         int[] r = this.tileRect(i);
         int target = TILE_TAB[i];
         this.btn("", 4, r[0], r[1], r[2], r[3], () -> this.go(target));
      }
      if (this.m.unclaimedTiers > 0) {
         this.btn("Tout récupérer (" + this.m.unclaimedTiers + ")", 0, this.cx + this.cw - 150, this.cy + 10, 140, 22, () -> this.send("rf_tierall", "", 0, 0));
      }
   }

   private String tileInfo(int i, long now) {
      return switch (TILE_TAB[i]) {
         case 1 -> this.m.unclaimedQuests > 0 ? this.m.unclaimedQuests + " à récupérer !" : TILE_SUB[1];
         case 2 -> "Niveau " + this.m.seasonLevel + " / " + this.m.levels + (this.m.unclaimedTiers > 0 ? " · " + this.m.unclaimedTiers + " prêt(s)" : "");
         case 6 -> this.m.owned.size() + " objet(s) débloqué(s)";
         case 3 -> "Niveau général " + this.m.generalLevel;
         case 4 -> this.balanceText(now);
         default -> TILE_SUB[TILE_TAB[i]];
      };
   }

   private void home(GuiGraphicsExtractor g, long now) {
      boolean anim = this.anim();
      // Bandeau d'accueil : titre, progression de saison, récupération rapide.
      this.card(g, this.cx, this.cy, this.cw, 46);
      Fx.gradH(g, this.cx + 1, this.cy + 1, this.cw - 2, 44, Fx.a(CYAN, 0.18), Fx.a(PURPLE, 0.10));
      if (anim) Fx.sheen(g, this.cx + 1, this.cy + 1, this.cw - 2, 44, now, 4600.0, 0.7);
      this.t(g, this.m.titleName.isEmpty() ? "Bienvenue, aventurier !" : "« " + this.m.titleName + " »", this.cx + 12, this.cy + 9, GOLD);
      this.t(g, this.fit(this.m.seasonName + " · niveau " + this.m.seasonLevel + " / " + this.m.levels + " · " + this.remaining(this.m.seasonEnd - this.serverNow()), this.cw - 190), this.cx + 12, this.cy + 22, MUTED);
      this.bar(g, this.cx + 12, this.cy + 34, Math.max(60, this.cw - 190), 6, this.smooth("hero", this.m.seasonFraction()), CYAN);

      for (int i = 0; i < this.tileCount(); i++) {
         int[] r = this.tileRect(i);
         int tab = TILE_TAB[i];
         int col = navColor(tab);
         boolean hot = this.lmx >= r[0] && this.lmx < r[0] + r[2] && this.lmy >= r[1] && this.lmy < r[1] + r[3];
         double st = anim ? Fx.stagger(now, this.openedAt, i, 90, 460) : 1.0;
         double pop = anim ? Fx.easeBack(st) : 1.0;
         int lift = hot && anim ? 4 : 0;
         int x = r[0], y = r[1] - lift + (int)((1.0 - Math.min(1.0, pop)) * 30), w = r[2], h = r[3];
         int badge = tab == 1 ? this.m.unclaimedQuests : tab == 2 ? this.m.unclaimedTiers : 0;
         if (anim && (hot || badge > 0)) Fx.glow(g, x, y, w, h, col, hot ? 0.95 : 0.35 + 0.35 * Fx.pulse(now, 900.0, i), hot ? 6 : 3);
         Fx.round(g, x, y, w, h, 9, hot ? Fx.lighten(col, 0.5) : Fx.mix(0xFF2C3E52, col, 0.7));
         Fx.round(g, x + 1, y + 1, w - 2, h - 2, 8, Fx.mix(0xFF0E1522, col, 0.40));
         Fx.gradV(g, x + 3, y + 3, w - 6, h - 6, Fx.mix(0xFF101A2A, col, hot ? 0.62 : 0.5), Fx.mix(0xFF0A101C, col, hot ? 0.28 : 0.14));
         Fx.gradH(g, x + 8, y + h - 5, w - 16, 3, Fx.a(col, 0.9), Fx.a(Fx.lighten(col, 0.5), 0.9));
         if (anim) {
            Fx.sheen(g, x + 3, y + 3, w - 6, h - 6, now + i * 400L, hot ? 900.0 : 4200.0, hot ? 1.2 : 0.7);
            Fx.motes(g, x + 4, y + 4, w - 8, h - 8, now, 7, Fx.lighten(col, 0.6), 31 * (i + 1));
         }
         int ix = x + w / 2, iy = y + Math.max(14, h / 2 - 22);
         if (anim) Fx.ring(g, ix, iy + 8, 17 + 3 * Fx.pulse(now, 1400.0, i), Fx.lighten(col, 0.4), 0.55, 1);
         Fx.round(g, ix - 15, iy - 7, 30, 30, 15, Fx.darken(col, 0.55));
         Fx.outline(g, ix - 15, iy - 7, 30, 30, Fx.a(Fx.lighten(col, 0.3), 0.8));
         g.fakeItem(this.icon(CHIP_ICON[tab == 1 ? 1 : tab == 2 ? 2 : tab == 6 ? 3 : tab == 3 ? 4 : tab == 5 ? 5 : 0]), ix - 8, iy + (anim ? (int)Math.round(Math.sin(now / 420.0 + i) * 1.5) : 0));
         if (tab == 4) g.fakeItem(this.icon("minecraft:emerald"), ix - 8, iy);
         this.tc(g, NAV[tab].toUpperCase(Locale.ROOT), x, w, y + h - 40, TEXT);
         this.tc(g, this.fit(this.tileInfo(i, now), w - 12), x, w, y + h - 27, badge > 0 ? GOLD : Fx.lighten(col, 0.65));
         if (badge > 0) {
            int bx = x + w - 24, by = y + 8;
            if (anim) Fx.glow(g, bx, by, 16, 14, GOLD, 0.4 + 0.6 * Fx.pulse(now, 700.0, 0.0), 3);
            Fx.round(g, bx, by, 16, 14, 7, GOLD);
            this.tc(g, String.valueOf(Math.min(99, badge)), bx, 16, by + 3, 0xFF1A1405);
         }
         if (st < 1.0) g.fill(x, y, x + w, y + h, Fx.a(0xFF0A111C, (1.0 - st) * 0.9));
      }
   }

   private static int BLUE_() {
      return CYAN;
   }

   private String balanceText(long now) {
      if (this.balanceShown < 0 || !this.anim()) this.balanceShown = this.m.balance;
      else this.balanceShown += (this.m.balance - this.balanceShown) * 0.12;
      if (Math.abs(this.m.balance - this.balanceShown) < 1) this.balanceShown = this.m.balance;
      String s = Money.number(Math.round(this.balanceShown)) + " Ɇ";
      if (now - this.gainAt < 2200L && this.gainAmount > 0) s += "  +" + Money.number(this.gainAmount);
      return s;
   }

   private static String txLabel(String type) {
      return switch (type) {
         case "TRANSFER" -> "Virement";
         case "DEPOSIT" -> "Dépôt";
         case "WITHDRAW" -> "Retrait";
         case "BUY" -> "Achat";
         case "SELL" -> "Vente";
         case "LOAN" -> "Prêt reçu";
         case "REPAY" -> "Remboursement";
         case "ADMIN_ISSUE" -> "Récompense";
         case "LEVEL_REWARD" -> "Prime de niveau";
         case "TAX" -> "Taxe foncière";
         default -> type.charAt(0) + type.substring(1).toLowerCase(Locale.ROOT).replace('_', ' ');
      };
   }

   // ───────────────────────── QUÊTES ─────────────────────────
   /** Vue joueur simplifiée : 3 groupes au lieu de 5 catégories. */
   private static final String[] QG = {"Aujourd'hui", "Cette semaine", "Autres"};

   private List<ReforgedView.QuestRow> groupQuests(int k) {
      List<ReforgedView.QuestRow> out = new ArrayList<>();
      for (ReforgedView.QuestRow q : this.m.quests) {
         int g = q.category() == Reforged.Category.DAILY ? 0 : q.category() == Reforged.Category.WEEKLY ? 1 : 2;
         if (g == k) out.add(q);
      }
      return out;
   }

   private final List<Object[]> qrows = new ArrayList<>(); // {row, x, y, w, h}

   private List<ReforgedView.QuestRow> sortedQuests() {
      List<ReforgedView.QuestRow> list = this.groupQuests(Math.min(this.qcat, QG.length - 1));
      list.sort(Comparator.comparingInt((ReforgedView.QuestRow q) -> switch (q.state()) {
         case "COMPLETED" -> 0;
         case "ACTIVE" -> 1;
         case "LOCKED" -> 2;
         case "CLAIMED" -> 3;
         default -> 4;
      }).thenComparing(ReforgedView.QuestRow::title));
      return list;
   }

   private int questRowsFit() {
      return Math.max(1, (this.ch - 26) / 62);
   }

   private void questWidgets() {
      int tw = this.cw / QG.length;
      for (int i = 0; i < QG.length; i++) {
         int k = i;
         this.btn("", 3, this.cx + i * tw, this.cy, tw - 3, 20, () -> { this.qcat = k; this.qScroll = 0; this.rebuild(); }).selected(() -> this.qcat == k);
      }
      this.qrows.clear();
      List<ReforgedView.QuestRow> list = this.sortedQuests();
      int fit = this.questRowsFit();
      this.qScroll = Math.max(0, Math.min(this.qScroll, Math.max(0, list.size() - fit)));
      int y = this.cy + 26;
      for (int i = this.qScroll; i < Math.min(list.size(), this.qScroll + fit); i++) {
         ReforgedView.QuestRow q = list.get(i);
         this.qrows.add(new Object[]{q, this.cx, y, this.cw, 56});
         if (!q.state().equals("CLAIMED") && !q.state().equals("LOCKED") && !q.state().equals("EXPIRED")) {
            String pid = q.id();
            this.btn("", 4, this.cx + this.cw - 56, y + 2, 46, 14, () -> this.send("rf_pin", pid, 0, 0));
         }
         if (q.state().equals("COMPLETED")) {
            String id = q.id();
            this.btn("Récupérer", 0, this.cx + this.cw - 92, y + 17, 82, 22, () -> this.send("rf_claim", id, 0, 0));
         }
         y += 62;
      }
   }

   private void quests(GuiGraphicsExtractor g, int mx, int my, long now) {
      for (int i = 0; i < QG.length; i++) {
         int n = 0;
         for (ReforgedView.QuestRow q : this.groupQuests(i)) if (q.state().equals("COMPLETED")) n++;
         if (n > 0) {
            int tw = this.cw / QG.length;
            int bx = this.cx + (i + 1) * tw - 18;
            this.rr(g, bx, this.cy + 3, 13, 13, GOLD);
            this.tc(g, String.valueOf(n), bx, 13, this.cy + 6, 0xFF1A1405);
         }
      }
      List<ReforgedView.QuestRow> list = this.sortedQuests();
      if (list.isEmpty()) {
         this.t(g, "Aucune quête dans cette catégorie pour le moment.", this.cx + 6, this.cy + 40, MUTED);
         if (this.qcat == 0 || this.qcat == 1) this.t(g, "De nouvelles quêtes arrivent à chaque rotation.", this.cx + 6, this.cy + 53, DIM);
         return;
      }
      int qi = 0;
      for (Object[] row : this.qrows) {
         ReforgedView.QuestRow q = (ReforgedView.QuestRow)row[0];
         int x = (Integer)row[1], y = (Integer)row[2], w = (Integer)row[3], h = (Integer)row[4];
         boolean done = q.state().equals("COMPLETED"), claimed = q.state().equals("CLAIMED");
         boolean dead = q.state().equals("LOCKED") || q.state().equals("EXPIRED");
         int accent = claimed ? DIM : done ? GOLD : dead ? DIM : diffColor(q.difficulty());
         this.card(g, x, y, w, h);
         Fx.gradH(g, x + 1, y + 1, Math.min(w / 2, 150), h - 2, Fx.a(accent, claimed ? 0.08 : 0.30), Fx.a(accent, 0.0));
         g.fill(x, y + 3, x + 4, y + h - 3, accent);
         Fx.round(g, x + 9, y + 7, 24, 24, 6, Fx.darken(accent, 0.6));
         Fx.outline(g, x + 9, y + 7, 24, 24, Fx.a(accent, 0.9));
         if (done && this.anim()) Fx.sparkle(g, x + w - 14 - (int)(Fx.pulse(now, 900.0, 0.0) * 6), y + 8, 2, GOLD, Fx.pulse(now, 700.0, 1.0));
         if (done && this.anim()) {
            double p = 0.5 + 0.5 * Math.sin(now / 320.0);
            g.fill(x, y, x + w, y + 1, EmeroHud.alpha(GOLD, 0.25 + 0.35 * p));
            g.fill(x, y + h - 1, x + w, y + h, EmeroHud.alpha(GOLD, 0.25 + 0.35 * p));
         }
         this.ico(g, this.icon(activityIcon(q.activity())), x + 13, y + 11);
         if (!claimed && !dead) {
            boolean pinned = this.m.pins.contains(q.id());
            boolean hotPin = mx >= x + w - 56 && mx < x + w - 10 && my >= y + 2 && my < y + 16;
            Fx.round(g, x + w - 56, y + 2, 46, 14, 6, pinned ? CYAN : Fx.mix(0xFF1E2C3E, CYAN, hotPin ? 0.6 : 0.2));
            Fx.round(g, x + w - 55, y + 3, 44, 12, 5, pinned ? Fx.darken(CYAN, 0.55) : 0xFF0F1826);
            this.tc(g, pinned ? "Suivie" : "Suivre", x + w - 56, 46, y + 5, pinned ? 0xFFFFFFFF : MUTED);
         }
         int tx = x + 40;
         int rightW = done ? 100 : 60;
         this.t(g, this.fit(q.title(), w - 34 - rightW - 90), tx, y + 6, claimed ? MUTED : TEXT);
         String chip = diffLabel(q.difficulty());
         int cxp = tx + this.font.width(this.fit(q.title(), w - 34 - rightW - 90)) + 8;
         this.t(g, chip, cxp, y + 6, diffColor(q.difficulty()));
         this.t(g, this.fit(q.state().equals("LOCKED") ? "Verrouillée : terminez et récupérez l'étape précédente." : q.description(), w - 34 - rightW - 8), tx, y + 18, dead ? DIM : MUTED);
         int bw = w - 34 - rightW - 70;
         this.bar(g, tx, y + 32, bw, 6, this.smooth("q" + q.id(), claimed ? 1.0 : q.fraction()), done || claimed ? ACC : CYAN);
         this.t(g, claimed ? "Terminée" : q.progress() + " / " + q.required(), tx + bw + 6, y + 30, claimed ? ACC : MUTED);
         String rew = "+" + Money.number(q.emeralds()) + " Ɇ   +" + q.xp() + " XP saison";
         this.t(g, rew, tx, y + 42, claimed ? DIM : GOLD);
         String when = q.state().equals("EXPIRED") ? "Expirée" : q.expiresAt() > 0 && !claimed ? this.remaining(q.expiresAt() - this.serverNow()) + " restants" : "";
         if (!when.isEmpty()) this.tr(g, when, x + w - rightW - 4, y + 42, q.expiresAt() - this.serverNow() < 3_600_000L ? ORANGE : MUTED);
         if (claimed) this.tr(g, "✓ Récupérée", x + w - 12, y + 6, ACC);
         double stq = this.anim() ? Fx.stagger(now, this.transitionAt, qi, 80, 380) : 1.0;
         if (stq < 1.0) g.fill(x, y, x + w, y + h, Fx.a(0xFF0A111C, 1.0 - stq));
         qi++;
      }
      int fit = this.questRowsFit();
      if (list.size() > fit) {
         this.tr(g, (this.qScroll + 1) + "–" + Math.min(list.size(), this.qScroll + fit) + " sur " + list.size() + " · molette pour défiler", this.cx + this.cw, this.cy + this.ch - 9, DIM);
      }
   }

   private static int diffColor(Reforged.Difficulty d) {
      return switch (d) {
         case EASY -> ACC;
         case NORMAL -> CYAN;
         case HARD -> ORANGE;
         case EPIC -> PURPLE;
      };
   }

   private static String diffLabel(Reforged.Difficulty d) {
      return switch (d) {
         case EASY -> "Facile";
         case NORMAL -> "Normale";
         case HARD -> "Difficile";
         case EPIC -> "Épique";
      };
   }

   private static String activityIcon(String a) {
      return switch (a) {
         case "MINE" -> "minecraft:iron_pickaxe";
         case "CRAFT" -> "minecraft:crafting_table";
         case "KILL" -> "minecraft:iron_sword";
         case "WALK" -> "minecraft:leather_boots";
         case "FARM" -> "minecraft:wheat";
         case "FISH" -> "minecraft:fishing_rod";
         case "TRADE" -> "minecraft:emerald";
         case "EXPLORE" -> "minecraft:compass";
         default -> "minecraft:chest";
      };
   }

   // ───────────────────────── SAISONS ─────────────────────────
   private static final int TILE_W = 64;
   private static final int TILE_H = 100;
   private static final int TILE_GAP = 6;

   private int tilesVisible() {
      return Math.max(2, (this.cw - 60) / (TILE_W + TILE_GAP));
   }

   private int trackTop() {
      return this.cy + 78;
   }

   private ReforgedView.TierRow tier(int level) {
      for (ReforgedView.TierRow t : this.m.tiers) if (t.level() == level) return t;
      return null;
   }

   private void seasonWidgets() {
      int vis = this.tilesVisible();
      int maxStart = Math.max(0, this.m.tiers.size() - vis);
      this.trackTarget = Math.max(0, Math.min(maxStart, this.trackTarget));
      int top = this.trackTop();
      this.btn("‹", 1, this.cx, top, 22, TILE_H, () -> this.scrollTrack(-vis + 1));
      this.btn("›", 1, this.cx + this.cw - 22, top, 22, TILE_H, () -> this.scrollTrack(vis - 1));
      int x0 = this.cx + 28;
      int first = (int)Math.floor(this.trackPos);
      for (int i = first; i <= Math.min(this.m.tiers.size() - 1, first + vis + 1); i++) {
         ReforgedView.TierRow t = this.m.tiers.get(i);
         int x = x0 + (int)Math.round((i - this.trackPos) * (TILE_W + TILE_GAP));
         if (x < x0 - 2 || x + TILE_W > this.cx + this.cw - 26) continue;
         int lvl = t.level();
         this.btn("", 2, x, top, TILE_W, TILE_H, () -> { this.selTier = lvl; this.rebuild(); });
      }
      ReforgedView.TierRow sel = this.tier(this.selTier);
      int dy = top + TILE_H + 10;
      if (sel != null && dy + 26 < this.cy + this.ch) {
         int bx = this.cx + this.cw - 150;
         if (sel.state().equals("READY")) {
            int lv = sel.level();
            this.btn("Récupérer", 0, bx, dy + 6, 140, 22, () -> this.send("rf_tier", "", lv, 0));
         } else if (sel.type() == Reforged.RewardType.TITLE && sel.state().equals("CLAIMED")) {
            boolean eq = this.m.equippedTitle.equals(sel.id());
            String id = sel.id();
            this.btn(eq ? "Retirer le titre" : "Équiper le titre", 1, bx, dy + 6, 140, 22, () -> this.send("rf_title", eq ? "" : id, 0, 0));
         }
      }
      if (this.m.unclaimedTiers > 0) {
         this.btn("Tout récupérer (" + this.m.unclaimedTiers + ")", 0, this.cx + this.cw - 160, this.cy + 40, 150, 22, () -> this.send("rf_tierall", "", 0, 0));
      }
   }

   private void scrollTrack(int d) {
      this.trackTarget = Math.max(0, Math.min(Math.max(0, this.m.tiers.size() - this.tilesVisible()), this.trackTarget + d));
      this.rebuild();
   }

   private void season(GuiGraphicsExtractor g, int mx, int my, long now) {
      boolean anim = this.anim();
      // Bannière saisonnière : bandes colorées dégradées + informations.
      int bw = this.cw, bh = 70;
      this.card(g, this.cx, this.cy, bw, bh);
      Fx.gradH(g, this.cx + 1, this.cy + 1, bw - 2, bh - 2, 0xFF124A44, 0xFF3A1F6E);
      if (anim) {
         Fx.stripes(g, this.cx + 1, this.cy + 1, bw - 2, bh - 2, 0xFFFFFFFF, 0.05, now);
         Fx.sheen(g, this.cx + 1, this.cy + 1, bw - 2, bh - 2, now, 4200.0, 0.9);
         Fx.motes(g, this.cx + 1, this.cy + 1, bw - 2, bh - 2, now, 16, 0xFFFFE9A0, 5);
      }
      int medX = this.cx + bw - 54, medY = this.cy + 18;
      if (anim) Fx.glow(g, medX, medY, 34, 34, GOLD, 0.4 + 0.5 * Fx.pulse(now, 1300.0, 0.0), 4);
      Fx.round(g, medX, medY, 34, 34, 17, GOLD);
      Fx.round(g, medX + 3, medY + 3, 28, 28, 14, 0xFF1A1508);
      this.tc(g, String.valueOf(this.m.seasonLevel), medX, 34, medY + 13, GOLD);
      if (anim) {
         int sx = (int)((now / 14) % (bw + 120)) - 60;
         g.fill(Math.max(this.cx + 1, this.cx + sx), this.cy + 1, Math.min(this.cx + bw - 1, this.cx + sx + 34), this.cy + 2, EmeroHud.alpha(0xFFFFFFFF, 0.18));
      }
      this.t(g, this.m.seasonName.toUpperCase(Locale.ROOT), this.cx + 12, this.cy + 9, GOLD);
      String end = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRANCE).format(Instant.ofEpochMilli(this.m.seasonEnd).atZone(ZoneId.systemDefault()));
      boolean ended = this.m.seasonState.equals("ENDED");
      this.t(g, ended ? "Saison terminée le " + end : "Fin le " + end + " · " + this.remaining(this.m.seasonEnd - this.serverNow()), this.cx + 12, this.cy + 22, ended ? RED : MUTED);
      long pulse = now - this.levelPulseAt;
      int lvlCol = pulse < 1200L && anim ? (pulse / 150 % 2 == 0 ? 0xFFFFFFFF : CYAN) : CYAN;
      this.t(g, "NIVEAU " + this.m.seasonLevel + " / " + this.m.levels, this.cx + 12, this.cy + 38, lvlCol);
      int barW = Math.min(300, bw - 190);
      this.bar(g, this.cx + 12, this.cy + 52, barW, 8, this.smooth("sbar", this.m.seasonFraction()), CYAN);
      this.t(g, this.m.seasonLevel >= this.m.levels ? "Pass terminé" : this.m.seasonXp % this.m.xpPerLevel + " / " + this.m.xpPerLevel + " XP", this.cx + 20 + barW, this.cy + 51, MUTED);
      this.t(g, "Pass 100 % gratuit", this.cx + bw - 66 - this.font.width("Pass 100 % gratuit"), this.cy + 9, 0xFF9DFFD8);

      // Défilement fluide de la piste.
      double target = this.trackTarget;
      this.trackPos = anim ? this.trackPos + (target - this.trackPos) * 0.22 : target;
      if (Math.abs(target - this.trackPos) < 0.01) this.trackPos = target;
      int vis = this.tilesVisible();
      int top = this.trackTop();
      int x0 = this.cx + 28;
      int railY = top - 6;
      Fx.round(g, x0, railY - 1, this.cx + this.cw - 28 - x0, 4, 2, 0xFF1A2A3A);
      int curX = x0 + (int)Math.round((this.m.seasonLevel - 1 - this.trackPos + 0.5) * (TILE_W + TILE_GAP)) - TILE_GAP / 2;
      int fillTo = Math.max(x0, Math.min(this.cx + this.cw - 28, curX));
      if (fillTo > x0) {
         Fx.gradH(g, x0, railY - 1, fillTo - x0, 4, 0xFF2FB8E8, GOLD);
         if (anim) {
            int dot = x0 + (int)((now / 12) % Math.max(1, fillTo - x0));
            g.fill(dot - 3, railY - 1, dot + 3, railY + 3, EmeroHud.alpha(0xFFFFFFFF, 0.8));
         }
      }

      int first = (int)Math.floor(this.trackPos);
      for (int i = first; i <= Math.min(this.m.tiers.size() - 1, first + vis + 1); i++) {
         ReforgedView.TierRow t = this.m.tiers.get(i);
         int x = x0 + (int)Math.round((i - this.trackPos) * (TILE_W + TILE_GAP));
         if (x < x0 - 2 || x + TILE_W > this.cx + this.cw - 26) continue;
         boolean sel = t.level() == this.selTier, claimed = t.state().equals("CLAIMED"), ready = t.state().equals("READY");
         int rc = tierColor(t);
         int border = sel ? 0xFFFFFFFF : ready ? GOLD : claimed ? 0xFF2E6E58 : BORDER;
         if (ready && anim) border = EmeroHud.alpha(GOLD, 0.55 + 0.45 * (0.5 + 0.5 * Math.sin(now / 280.0 + i)));
         boolean locked = t.state().equals("LOCKED");
         if (ready && anim) Fx.glow(g, x, top, TILE_W, TILE_H, GOLD, 0.5 + 0.4 * Fx.pulse(now, 800.0, i), 3);
         this.panel(g, x, top, TILE_W, TILE_H, 0xFF0E1621, border);
         Fx.gradV(g, x + 1, top + 1, TILE_W - 2, TILE_H - 2, Fx.mix(0xFF0E1621, rc, claimed ? 0.18 : locked ? 0.07 : 0.34), Fx.mix(0xFF0A111C, rc, locked ? 0.0 : 0.1));
         Fx.gradH(g, x + 3, top + 3, TILE_W - 6, 3, Fx.a(rc, locked ? 0.35 : 1.0), Fx.a(Fx.lighten(rc, 0.5), locked ? 0.35 : 1.0));
         if (ready && anim) Fx.sheen(g, x + 1, top + 1, TILE_W - 2, TILE_H - 2, now + i * 170L, 1800.0, 1.0);
         if (!locked) Fx.round(g, x + TILE_W / 2 - 13, top + 21, 26, 22, 8, Fx.a(Fx.darken(rc, 0.55), 0.9));
         this.tc(g, "NIV " + t.level(), x, TILE_W, top + 9, ready ? GOLD : claimed ? ACC : MUTED);
         ItemStack st = this.icon(tierIcon(t));
         this.ico(g, st, x + TILE_W / 2 - 8, top + 24);
         this.tc(g, this.fit(shortName(t), TILE_W - 6), x, TILE_W, top + 46, t.state().equals("LOCKED") ? DIM : TEXT);
         if (t.type() == Reforged.RewardType.EMERALDS) this.tc(g, "+" + Money.number(t.amount()), x, TILE_W, top + 58, t.state().equals("LOCKED") ? DIM : GOLD);
         else this.tc(g, typeLabel(t.type()), x, TILE_W, top + 58, t.state().equals("LOCKED") ? DIM : rc);
         String st2 = claimed ? "✓ Obtenu" : ready ? "À récupérer" : "Verrouillé";
         this.tc(g, st2, x, TILE_W, top + 84, claimed ? ACC : ready ? GOLD : DIM);
         if (t.level() == this.m.seasonLevel) {
            Fx.round(g, x + TILE_W / 2 - 10, railY - 4, 20, 10, 5, 0xFFFFFFFF);
            this.tc(g, "▼", x, TILE_W, railY - 14 - (anim ? (int)Math.round(Fx.pulse(now, 500.0, 0.0) * 2) : 0), GOLD);
         }
      }

      // Détail du palier sélectionné.
      ReforgedView.TierRow sel = this.tier(this.selTier);
      int dy = top + TILE_H + 10;
      if (sel != null && dy + 40 < this.cy + this.ch) {
         this.card(g, this.cx, dy, this.cw, Math.min(46, this.cy + this.ch - dy));
         this.ico(g, this.icon(tierIcon(sel)), this.cx + 10, dy + 7);
         this.t(g, this.fit(sel.name(), this.cw - 190), this.cx + 34, dy + 6, TEXT);
         String info = typeLabel(sel.type()) + " · niveau requis " + sel.level() + " · " + (sel.state().equals("CLAIMED") ? "obtenu" : sel.state().equals("READY") ? "prêt à récupérer" : "encore " + Math.max(1, sel.level() - this.m.seasonLevel) + " niveau(x)");
         this.t(g, this.fit(info, this.cw - 190), this.cx + 34, dy + 18, MUTED);
         if (sel.type() == Reforged.RewardType.EMERALDS) this.t(g, "+" + Money.number(sel.amount()) + " Ɇ", this.cx + 34, dy + 30, GOLD);
         else if (sel.type() != Reforged.RewardType.EMERALDS && dy + 40 < this.cy + this.ch) this.t(g, "Conservé définitivement après la saison.", this.cx + 34, dy + 30, DIM);
      }
   }

   private static String shortName(ReforgedView.TierRow t) {
      return t.type() == Reforged.RewardType.EMERALDS ? "Émeris" : t.name();
   }

   private static int rarity(Reforged.RewardType t) {
      return switch (t) {
         case TROPHY -> GOLD;
         case EMBLEM -> PURPLE;
         case TITLE -> CYAN;
         case EFFECT -> ORANGE;
         case EMERALDS -> ACC;
         case ITEM -> ORANGE;
         default -> MUTED;
      };
   }

   private static String typeLabel(Reforged.RewardType t) {
      return switch (t) {
         case EMERALDS -> "Émeris";
         case TITLE -> "Titre";
         case ICON -> "Icône";
         case EMBLEM -> "Emblème";
         case EFFECT -> "Effet visuel";
         case DECOR -> "Décoration";
         case TROPHY -> "Trophée";
         case COSMETIC -> "Cosmétique";
         case ITEM -> "Objet";
      };
   }

   /** Icône d'un palier : objet vanilla réel, emplacement du cosmétique, ou icône du type. */
   private static String tierIcon(ReforgedView.TierRow t) {
      if (t.type() == Reforged.RewardType.ITEM) {
         Cosmetics.Grant g = Cosmetics.parseGrant(t.id());
         if (g != null) return g.itemId();
      }
      if (t.type() == Reforged.RewardType.COSMETIC) {
         Cosmetics.Item c = Cosmetics.byId(t.id());
         if (c != null) return Cosmetics.physicalItem(c.id());
      }
      return rewardIcon(t.type());
   }

   private static int tierColor(ReforgedView.TierRow t) {
      if (t.type() == Reforged.RewardType.COSMETIC) {
         Cosmetics.Item c = Cosmetics.byId(t.id());
         if (c != null) return c.color();
      }
      return rarity(t.type());
   }

   private static String rewardIcon(Reforged.RewardType t) {
      return switch (t) {
         case EMERALDS -> "minecraft:emerald";
         case TITLE -> "minecraft:name_tag";
         case ICON -> "minecraft:painting";
         case EMBLEM -> "minecraft:shield";
         case EFFECT -> "minecraft:firework_star";
         case DECOR -> "minecraft:flower_pot";
         case TROPHY -> "minecraft:nether_star";
         case COSMETIC -> "minecraft:amethyst_shard";
         case ITEM -> "minecraft:chest";
      };
   }

   // ───────────────────────── PROGRESSION ─────────────────────────
   private void progressWidgets() {
      int colW = this.progressCols() == 2 ? (this.cw - 10) / 2 : this.cw;
      int x = this.cx + (this.progressCols() == 2 ? colW + 10 : 0);
      int y = this.cy + (this.progressCols() == 2 ? 0 : 0) + this.statsHeight() + 8;
      List<ReforgedView.OwnedRow> titles = new ArrayList<>();
      for (ReforgedView.OwnedRow o : this.m.owned) if (o.type() == Reforged.RewardType.TITLE) titles.add(o);
      int shown = 0;
      int ty = this.titlesTop() + 20;
      for (ReforgedView.OwnedRow o : titles) {
         if (ty + 16 > this.cy + this.ch || shown >= 4) break;
         String id = o.id();
         boolean eq = o.equipped();
         this.btn(eq ? "Retirer" : "Équiper", 1, x + colW - 70, ty - 2, 62, 16, () -> this.send("rf_title", eq ? "" : id, 0, 0));
         ty += 18;
         shown++;
      }
   }

   private int progressCols() {
      return this.cw >= 520 ? 2 : 1;
   }

   private int statsHeight() {
      return 0;
   }

   private int titlesTop() {
      return this.progressCols() == 2 ? this.cy + 112 : this.cy + 170;
   }

   private void progress(GuiGraphicsExtractor g, long now) {
      boolean two = this.progressCols() == 2;
      int colW = two ? (this.cw - 10) / 2 : this.cw;
      int lx = this.cx, rx = two ? this.cx + colW + 10 : this.cx;
      int y = this.cy;
      // Niveaux
      this.card(g, lx, y, colW, 100);
      this.cardTitle(g, "Niveaux", lx + 10, y + 8, colW - 20, PURPLE);
      this.t(g, "Général : niveau " + this.m.generalLevel + " · " + Levels.title(this.m.generalLevel), lx + 10, y + 26, TEXT);
      double gf = this.m.generalLevel >= this.m.genMax || this.m.genNext <= this.m.genStart ? 1.0 : (double)(this.m.genXp - this.m.genStart) / (this.m.genNext - this.m.genStart);
      this.bar(g, lx + 10, y + 38, colW - 20, 6, this.smooth("pg", gf), PURPLE);
      this.t(g, "Saison : niveau " + this.m.seasonLevel + " / " + this.m.levels, lx + 10, y + 52, TEXT);
      this.bar(g, lx + 10, y + 64, colW - 20, 6, this.smooth("ps", this.m.seasonFraction()), CYAN);
      this.t(g, this.m.questsClaimedTotal + " quête(s) terminée(s) · " + this.m.owned.size() + " cosmétique(s)", lx + 10, y + 78, MUTED);
      y += 108;
      // Métiers
      int jobsH = Math.min(this.cy + this.ch - y, 22 + this.m.jobs.size() * 18);
      if (jobsH > 40) {
         this.card(g, lx, y, colW, jobsH);
         this.cardTitle(g, "Métiers", lx + 10, y + 8, colW - 20, ORANGE);
         int jy = y + 26;
         for (ReforgedView.JobRow j : this.m.jobs) {
            if (jy + 14 > y + jobsH) break;
            this.t(g, j.name(), lx + 10, jy, TEXT);
            this.tr(g, "Nv " + j.level(), lx + colW - 10, jy, MUTED);
            double f = j.level() >= j.max() || j.next() <= j.start() ? 1.0 : (double)(j.xp() - j.start()) / (j.next() - j.start());
            this.bar(g, lx + 10, jy + 10, colW - 20, 3, this.smooth("j" + j.id(), f), EmeroHud.jobColor(j.id()));
            jy += 18;
         }
      }
      // Colonne droite : statistiques, titres, historique
      int sy = this.cy;
      int sh = two ? 100 : 0;
      if (two) {
         this.card(g, rx, sy, colW, sh);
         this.cardTitle(g, "Statistiques", rx + 10, sy + 8, colW - 20, ACC);
         String[][] st = {{"MINE", "Blocs minés"}, {"CRAFT", "Fabriqués"}, {"KILL", "Créatures"}, {"FARM", "Récoltes"}, {"FISH", "Pêches"}, {"TRADE", "Échanges"}, {"EXPLORE", "Explorations"}};
         int col = 0, row = 0;
         for (String[] s : st) {
            int sx = rx + 10 + col * ((colW - 20) / 2);
            int yy = sy + 24 + row * 12;
            this.t(g, s[1], sx, yy, MUTED);
            this.tr(g, String.valueOf(this.m.stats.getOrDefault(s[0], 0L)), sx + (colW - 20) / 2 - 10, yy, TEXT);
            if (++row >= 6 && col == 0) { col = 1; row = 0; }
         }
      }
      int ty = two ? sy + sh + 8 : y + (jobsH > 40 ? jobsH + 8 : 0);
      int th = Math.min(this.cy + this.ch - ty, 26 + 4 * 18);
      if (th > 40) {
         this.card(g, rx, ty, colW, th);
         this.cardTitle(g, "Titres débloqués", rx + 10, ty + 8, colW - 20, CYAN);
         int yy = ty + 26;
         int n = 0;
         for (ReforgedView.OwnedRow o : this.m.owned) {
            if (o.type() != Reforged.RewardType.TITLE) continue;
            if (yy + 14 > ty + th || n >= 4) break;
            this.t(g, this.fit((o.equipped() ? "✓ " : "") + o.name(), colW - 100), rx + 10, yy, o.equipped() ? ACC : TEXT);
            yy += 18;
            n++;
         }
         if (n == 0) this.t(g, "Aucun titre : montez dans le Pass pour en obtenir.", rx + 10, ty + 28, MUTED);
      }
      int hy = ty + th + 8;
      int hh = this.cy + this.ch - hy;
      if (two && hh > 40) {
         this.card(g, rx, hy, colW, hh);
         this.cardTitle(g, "Historique des saisons", rx + 10, hy + 8, colW - 20, GOLD);
         int yy = hy + 26;
         if (this.m.history.isEmpty()) this.t(g, "Aucune saison terminée pour l'instant.", rx + 10, yy, MUTED);
         for (int i = this.m.history.size() - 1; i >= 0 && yy + 11 <= hy + hh; i--) {
            ReforgedView.HistoryRow h = this.m.history.get(i);
            this.t(g, this.fit(h.name(), colW - 110), rx + 10, yy, TEXT);
            this.tr(g, "niveau " + h.level() + " · " + h.xp() + " XP", rx + colW - 10, yy, MUTED);
            yy += 12;
         }
      }
   }

   // ───────────────────────── ÉCONOMIE ─────────────────────────
   private static final String[][] ECO = {
      {"Banque", "Comptes, dépôts, virements", "2", "minecraft:chest"},
      {"Marché", "Prix dynamiques et courbes", "1", "minecraft:barrel"},
      {"Métiers", "Niveaux et primes de métier", "5", "minecraft:iron_pickaxe"},
      {"Entreprises", "Sociétés et investissements", "3", "minecraft:crafting_table"},
      {"Territoires", "Chunks, taxes, protections", "4", "minecraft:grass_block"},
      {"Assurances", "Protection de votre compte", "2", "minecraft:shield"},
      {"Crédits", "Prêts et remboursements", "2", "minecraft:book"}
   };

   private void economyWidgets() {
      int cols = this.cw >= 560 ? 3 : 2;
      int cwid = (this.cw - (cols - 1) * 8) / cols;
      for (int i = 0; i < ECO.length; i++) {
         int x = this.cx + (i % cols) * (cwid + 8), y = this.cy + (i / cols) * 58;
         if (y + 50 > this.cy + this.ch) break;
         int target = Integer.parseInt(ECO[i][2]);
         this.btn("", 2, x, y, cwid, 50, () -> EmeroClient.requestOpen(target));
      }
   }

   private void economy(GuiGraphicsExtractor g) {
      int cols = this.cw >= 560 ? 3 : 2;
      int cwid = (this.cw - (cols - 1) * 8) / cols;
      for (int i = 0; i < ECO.length; i++) {
         int x = this.cx + (i % cols) * (cwid + 8), y = this.cy + (i / cols) * 58;
         if (y + 50 > this.cy + this.ch) break;
         this.card(g, x, y, cwid, 50);
         g.fill(x, y + 4, x + 3, y + 46, ACC);
         this.ico(g, this.icon(ECO[i][3]), x + 12, y + 17);
         this.t(g, ECO[i][0], x + 38, y + 11, TEXT);
         this.t(g, this.fit(ECO[i][1], cwid - 46), x + 38, y + 25, MUTED);
      }
      this.t(g, "Ces espaces s'ouvrent dans l'interface économique existante (rien n'a été retiré).", this.cx, this.cy + this.ch - 10, DIM);
   }

   // ───────────────────────── ADMINISTRATION ─────────────────────────
   private void adminWidgets() {
      int tw = this.cw / ASUB.length;
      for (int i = 0; i < ASUB.length; i++) {
         int k = i;
         this.btn(ASUB[i], 3, this.cx + i * tw, this.cy, tw - 3, 20, () -> { this.asub = k; this.rebuild(); }).selected(() -> this.asub == k);
      }
      int y = this.cy + 30;
      int half = (this.cw - 8) / 2;
      switch (this.asub) {
         case 0 -> {
            this.box(this.cx, y + 14, half, this.aSeasonName, "Nom de la saison", 40, v -> this.aSeasonName = v);
            this.box(this.cx + half + 8, y + 14, 80, this.aDays, "Jours", 3, v -> this.aDays = v);
            this.btn("Lancer une nouvelle saison", 0, this.cx, y + 38, half, 20, () -> this.confirmed("season", () -> this.send("rf_a_season", this.aSeasonName, num(this.aDays), 0)));
            this.btn("Fin de saison dans N jours", 1, this.cx + half + 8, y + 38, half, 20, () -> this.send("rf_a_extend", "", num(this.aDays), 0));
            int fy = y + 80;
            int i = 0;
            for (String f : Reforged.FEATURES) {
               boolean off = this.m.disabled.contains(f);
               int x = this.cx + (i % 2) * (half + 8);
               int yy = fy + (i / 2) * 24;
               this.btn(featureLabel(f) + " : " + (off ? "NON" : "OUI"), off ? 1 : 0, x, yy, half, 20, () -> this.send("rf_a_feature", f, off ? 1 : 0, 0));
               i++;
            }
         }
         case 1 -> {
            int w3 = (this.cw - 16) / 3;
            this.box(this.cx, y + 12, w3, this.aQuestId, "Identifiant", 40, v -> this.aQuestId = v.replace("|", ""));
            this.box(this.cx + w3 + 8, y + 12, w3 * 2 + 8, this.aQuestTitle, "Titre", 48, v -> this.aQuestTitle = v.replace("|", ""));
            this.btn(() -> "Catégorie : " + QCATS[this.aCat], 1, this.cx, y + 36, w3, 18, () -> { this.aCat = (this.aCat + 1) % QCAT_ENUM.length; this.rebuild(); });
            this.btn(() -> "Activité : " + Reforged.Activity.values()[this.aAct].name(), 1, this.cx + w3 + 8, y + 36, w3, 18, () -> { this.aAct = (this.aAct + 1) % Reforged.Activity.values().length; this.rebuild(); });
            this.btn(() -> "Difficulté : " + diffLabel(Reforged.Difficulty.values()[this.aDiff]), 1, this.cx + 2 * (w3 + 8), y + 36, w3, 18, () -> { this.aDiff = (this.aDiff + 1) % 4; this.rebuild(); });
            int w4 = (this.cw - 24) / 4;
            this.box(this.cx, y + 72, w4, this.aTarget, "Cible", 40, v -> this.aTarget = v.replace("|", ""));
            this.box(this.cx + (w4 + 8), y + 72, w4, this.aRequired, "Objectif", 8, v -> this.aRequired = v);
            this.box(this.cx + 2 * (w4 + 8), y + 72, w4, this.aEmeralds, "Émeris", 10, v -> this.aEmeralds = v);
            this.box(this.cx + 3 * (w4 + 8), y + 72, w4, this.aQuestXp, "XP saison", 6, v -> this.aQuestXp = v);
            this.box(this.cx, y + 108, w4, this.aHours, "Durée (h, 0 = illimitée)", 5, v -> this.aHours = v);
            this.btn("Enregistrer la quête", 0, this.cx + (w4 + 8), y + 107, w4 * 2 + 8, 20, () -> this.send("rf_a_quest", this.questSpec(), num(this.aHours), 0));
            this.box(this.cx, y + 146, w3, this.aDelete, "Identifiant à supprimer", 40, v -> this.aDelete = v);
            this.btn("Supprimer", 1, this.cx + w3 + 8, y + 145, w3, 20, () -> this.confirmed("delq", () -> this.send("rf_a_delquest", this.aDelete, 0, 0)));
         }
         case 2 -> {
            int w3 = (this.cw - 16) / 3;
            this.box(this.cx, y + 12, 70, this.aTierLevel, "Niveau", 3, v -> this.aTierLevel = v);
            this.btn(() -> "Type : " + typeLabel(Reforged.RewardType.values()[this.aType]), 1, this.cx + 78, y + 11, w3, 20, () -> { this.aType = (this.aType + 1) % Reforged.RewardType.values().length; this.rebuild(); });
            this.box(this.cx, y + 48, this.cw - 90, this.aTierName, "Nom de la récompense", 48, v -> this.aTierName = v.replace("|", ""));
            this.box(this.cx + this.cw - 82, y + 48, 82, this.aAmountText(), "Émeris", 10, v -> this.aTierAmount = v);
            this.btn("Appliquer au palier", 0, this.cx, y + 76, w3 + 40, 20, () -> this.send("rf_a_tier", this.tierSpec(), num(this.aTierLevel), 0));
         }
         case 3 -> {
            this.box(this.cx, y + 12, half, this.aPlayer, "Nom du joueur", 24, v -> this.aPlayer = v);
            this.box(this.cx + half + 8, y + 12, 90, this.aXp, "XP", 7, v -> this.aXp = v);
            int w3 = (this.cw - 16) / 3;
            this.btn("+ XP saison", 0, this.cx, y + 40, w3, 20, () -> this.send("rf_a_xp", this.aPlayer, Math.abs(num(this.aXp)), 0));
            this.btn("− XP saison", 1, this.cx + w3 + 8, y + 40, w3, 20, () -> this.send("rf_a_xp", this.aPlayer, -Math.abs(num(this.aXp)), 0));
            this.btn("Remise à zéro", 1, this.cx + 2 * (w3 + 8), y + 40, w3, 20, () -> this.confirmed("reset", () -> this.send("rf_a_reset", this.aPlayer, 0, 0)));
            this.btn("Économie (ancienne administration)", 1, this.cx, y + 76, this.cw, 20, () -> EmeroClient.requestOpen(6));
         }
         default -> { }
      }
   }

   private String aAmountText() {
      return this.aTierAmount;
   }

   private static String featureLabel(String f) {
      return switch (f) {
         case "quests" -> "Quêtes";
         case "pass" -> "Pass saisonnier";
         case "community" -> "Quêtes communautaires";
         case "story" -> "Quêtes scénarisées";
         case "autoseason" -> "Saison automatique";
         default -> f;
      };
   }

   private String questSpec() {
      return String.join("|", this.aQuestId, this.aQuestTitle, QCAT_ENUM[this.aCat].name(), Reforged.Activity.values()[this.aAct].name(),
         this.aTarget.isBlank() ? "*" : this.aTarget, String.valueOf(num(this.aRequired)), String.valueOf(Money.parseOrZero(this.aEmeralds)), String.valueOf(num(this.aQuestXp)),
         Reforged.Difficulty.values()[this.aDiff].name(), "");
   }

   private String tierSpec() {
      Reforged.RewardType t = Reforged.RewardType.values()[this.aType];
      long amount = t == Reforged.RewardType.EMERALDS ? Money.parseOrZero(this.aTierAmount) : 0;
      String name = this.aTierName.isBlank() ? typeLabel(t) + " niveau " + this.aTierLevel : this.aTierName;
      return t.name() + "|custom-" + this.m.seasonId + "-" + this.aTierLevel + "-" + t.name().toLowerCase(Locale.ROOT) + "|" + name + "|" + amount;
   }

   private void confirmed(String key, Runnable action) {
      long now = System.currentTimeMillis();
      if (this.confirm.equals(key) && now < this.confirmUntil) {
         this.confirm = "";
         action.run();
      } else {
         this.confirm = key;
         this.confirmUntil = now + 4000L;
         this.setToast("Cliquez une seconde fois pour confirmer.");
      }
   }

   private void admin(GuiGraphicsExtractor g) {
      int y = this.cy + 30;
      switch (this.asub) {
         case 0 -> {
            this.t(g, "Nouvelle saison : nom et durée libre (1 à 366 jours). Les joueurs sont archivés, les cosmétiques conservés.", this.cx, y, MUTED);
            this.t(g, this.m.adminPlayers + " joueur(s) · " + this.m.adminQuests + " quête(s) · " + Money.number(this.m.adminPaid) + " Ɇ versés par Reforgé", this.cx, y + 64, TEXT);
            this.t(g, "Fonctionnalités", this.cx, y + 76 - 10 + 10, CYAN);
         }
         case 1 -> {
            this.t(g, "Créer ou remplacer une quête (même identifiant = remplacement).", this.cx, y, MUTED);
            this.t(g, "Montant en Émeris (ex. 0,50) · durée 0 = sans expiration.", this.cx, y + 58, DIM);
         }
         case 2 -> {
            ReforgedView.TierRow t = this.tier((int)num(this.aTierLevel));
            this.t(g, "Modifier la récompense d'un palier de la saison en cours.", this.cx, y, MUTED);
            this.t(g, t == null ? "Palier inexistant." : "Actuel : " + typeLabel(t.type()) + " — " + t.name() + (t.amount() > 0 ? " (" + Money.number(t.amount()) + " Ɇ)" : ""), this.cx, y + 104, TEXT);
         }
         case 3 -> this.t(g, "Le nom doit être celui d'un joueur déjà connecté au moins une fois. Toutes les opérations sont journalisées.", this.cx, y, MUTED);
         default -> {
            int yy = y;
            if (this.m.audit.isEmpty()) this.t(g, "Journal vide.", this.cx, yy, MUTED);
            for (int i = this.m.audit.size() - 1; i >= 0 && yy + 12 <= this.cy + this.ch; i--) {
               ReforgedView.AuditRow a = this.m.audit.get(i);
               String when = DateTimeFormatter.ofPattern("dd/MM HH:mm").format(Instant.ofEpochMilli(a.time()).atZone(ZoneId.systemDefault()));
               this.t(g, when + "  " + a.who() + "  " + a.action() + "  " + this.fit(a.detail(), this.cw - 220), this.cx, yy, TEXT);
               yy += 13;
            }
         }
      }
   }

   // ───────────────────────── CASIER ─────────────────────────
   private static final String[] SLOT_SHORT = {"Aura", "Cape", "Cadre", "Chapeau", "Sac", "Armure", "Emote", "Thème"};
   private static final String[] SLOT_ICON = {"minecraft:blaze_powder", "minecraft:white_banner", "minecraft:item_frame", "minecraft:leather_helmet",
      "minecraft:bundle", "minecraft:diamond_chestplate", "minecraft:player_head", "minecraft:painting"};
   private static final String[] RARITY = {"Commun", "Rare", "Épique", "Légendaire"};
   private int lSlot;
   private int lFilter;
   private boolean lSave;
   private static final String[] FILTERS = {"Tous", "Favoris", "Débloqués", "À débloquer"};
   private static final int PRESET_H = 46;

   /** Cosmétiques de l'emplacement, filtrés selon le filtre choisi ; les favoris passent en premier. */
   private List<Cosmetics.Item> visible(Cosmetics.Slot slot) {
      List<Cosmetics.Item> fav = new ArrayList<>(), rest = new ArrayList<>();
      for (Cosmetics.Item it : Cosmetics.inSlot(slot)) {
         boolean f = this.m.favorites.contains(it.id()), own = this.owns(it.id());
         boolean ok = switch (this.lFilter) {
            case 1 -> f;
            case 2 -> own;
            case 3 -> !own;
            default -> true;
         };
         if (!ok) continue;
         (f ? fav : rest).add(it);
      }
      fav.addAll(rest);
      return fav;
   }
   /** Vue du casier : true = vrai skin du joueur, false = personnage en blocs avec la tenue (aperçu des cosmétiques). */
   private boolean lSkin = true;
   private int lScroll;

   private int casierRows() {
      return Math.max(1, (this.ch - 28 - 76) / 38);
   }

   private boolean owns(String id) {
      for (ReforgedView.OwnedRow o : this.m.owned) if (o.id().equals(id)) return true;
      return false;
   }

   private int stageW() {
      return Math.max(140, Math.min(210, this.cw * 38 / 100));
   }

   private void casierWidgets() {
      int rx = this.cx + this.stageW() + 8, rw = this.cw - this.stageW() - 8;
      int n = Cosmetics.Slot.values().length;
      int tw = rw / n;
      for (int i = 0; i < n; i++) {
         int k = i;
         this.btn(SLOT_SHORT[i], 3, rx + i * tw, this.cy, tw - 3, 20, () -> { this.lSlot = k; this.lScroll = 0; this.rebuild(); }).selected(() -> this.lSlot == k);
      }
      this.btn(() -> this.lSkin ? "Vue : mon skin" : "Vue : tenue (blocs)", 1, this.cx + this.stageW() - 98, this.cy + 4, 92, 14, () -> { this.lSkin = !this.lSkin; this.rebuild(); });
      Cosmetics.Slot slot = Cosmetics.Slot.values()[this.lSlot];
      List<Cosmetics.Item> items = this.visible(slot);
      int rows = this.casierRows();
      this.lScroll = Math.max(0, Math.min(this.lScroll, Math.max(0, items.size() - rows)));
      int y = this.cy + 28;
      for (int i = this.lScroll; i < Math.min(items.size(), this.lScroll + rows); i++) {
         Cosmetics.Item it = items.get(i);
         if (this.owns(it.id())) {
            boolean on = worn(this.m.equipped.get(slot.name()), it.id());
            String id = it.id();
            if (slot == Cosmetics.Slot.ARMOR) {
               // l'armure est un objet : on la porte depuis l'inventaire
            } else if (on) this.btn("Retirer", 1, rx + rw - 96, y + 8, 70, 18, () -> this.send("rf_unequip", slot.name(), 0, 0));
            else this.btn("Équiper", 0, rx + rw - 96, y + 8, 70, 18, () -> this.send("rf_equip", id, 0, 0));
         }
         String fid = it.id();
         this.btn("", 4, rx + rw - 22, y + 9, 16, 16, () -> this.send("rf_fav", fid, 0, 0));
         y += 38;
      }
      this.btn(() -> "Filtre : " + FILTERS[this.lFilter], 1, rx, this.cy + 28 + rows * 38 + 2, 130, 14, () -> { this.lFilter = (this.lFilter + 1) % FILTERS.length; this.lScroll = 0; this.rebuild(); });
      int sbh = PRESET_H, sty = this.cy + this.ch - 62 - sbh;
      int pw = (this.stageW() - 12 - 9) / 4;
      for (int i = 0; i < Locker.PRESETS; i++) {
         int k = i;
         this.btn(String.valueOf(i + 1), 3, this.cx + 6 + i * (pw + 3), sty + 12, pw, 14, () -> {
            if (this.lSave || this.m.presets[k].isEmpty()) this.send("rf_preset_save", "", k, 0);
            else this.send("rf_preset_load", "", k, 0);
         }).selected(() -> !this.m.presets[k].isEmpty());
      }
      this.btn(() -> this.lSave ? "Mode : enregistrer" : "Mode : équiper", 1, this.cx + 6, sty + 29, this.stageW() - 12, 14, () -> { this.lSave = !this.lSave; this.rebuild(); });
   }

   private void casier(GuiGraphicsExtractor g, int mx, int my, long now) {
      boolean anim = this.anim();
      Cosmetics.Slot[] slots = Cosmetics.Slot.values();
      int sw = this.stageW();
      int rx = this.cx + sw + 8, rw = this.cw - sw - 8;
      int tw = rw / slots.length;
      for (int i = 0; i < slots.length; i++) {
         String eq = this.m.equipped.get(slots[i].name());
         Cosmetics.Item e = eq == null ? null : Cosmetics.byId(eq.split(",")[0]);
         if (e != null) Fx.gradH(g, rx + i * tw + 3, this.cy + 18, tw - 9, 2, e.color(), Fx.a(e.color(), 0.3));
      }
      Cosmetics.Slot slot = slots[this.lSlot];
      List<Cosmetics.Item> items = this.visible(slot);
      int rows = this.casierRows();

      // Aperçu : survoler un cosmétique l'essaie sur le personnage, même s'il n'est pas encore débloqué.
      Map<String, String> look = new HashMap<>(this.m.equipped);
      String preview = null;
      int yy = this.cy + 28;
      for (int i = this.lScroll; i < Math.min(items.size(), this.lScroll + rows); i++) {
         if (mx >= rx && mx < rx + rw && my >= yy && my < yy + 34) {
            preview = items.get(i).id();
            look.put(slot.name(), preview);
         }
         yy += 38;
      }

      // Scène du personnage.
      int stH = this.ch - 62;
      int ac = this.tabAccent();
      Fx.rr(g, this.cx, this.cy, sw, stH, Fx.a(ac, 0.7));
      Fx.gradV(g, this.cx + 1, this.cy + 1, sw - 2, stH - 2, Fx.mix(0xFF2A1A52, ac, 0.18), 0xFF0A1020);
      String auraId = look.getOrDefault("AURA", "");
      Cosmetics.Item aura = Cosmetics.byId(auraId);
      int mid = this.cx + sw / 2;
      int u = Math.max(2, Math.min(4, (stH - 62 - PRESET_H) / 34));
      int feet = this.cy + stH - 26 - PRESET_H;
      if (anim) {
         Fx.rays(g, mid, feet - 16 * u, 10, sw * 0.5, aura != null ? aura.color() : ac, aura != null ? 0.7 : 0.35, now, 12);
         Fx.motes(g, this.cx + 2, this.cy + 2, sw - 4, stH - 4, now, 22, aura != null ? aura.color() : Fx.lighten(ac, 0.5), 9);
      }
      Fx.gradH(g, mid - 22 - u * 4, feet + 1, 44 + u * 8, 3, Fx.a(ac, 0.0), Fx.a(ac, 0.8));
      Fx.gradH(g, mid, feet + 1, 22 + u * 4, 3, Fx.a(ac, 0.8), Fx.a(ac, 0.0));
      if (this.lSkin && Minecraft.getInstance().player != null) {
         // Vrai personnage du joueur (skin compris), dessiné par la fonction vanilla de l'inventaire.
         int bx1 = this.cx + 6, by1 = this.cy + 22, bx2 = this.cx + sw - 6, by2 = feet + 4;
         InventoryScreen.extractEntityInInventoryFollowsMouse(g, bx1, by1, bx2, by2, Math.max(16, (int)((by2 - by1) * 0.42)), 0.0625F, (float)mx, (float)my, Minecraft.getInstance().player);
      } else {
         this.drawAvatar(g, mid, feet, u, look, now);
      }
      String plateText = this.m.titleName.isEmpty() ? "Aventurier" : this.m.titleName;
      Cosmetics.Item fr = Cosmetics.byId(look.getOrDefault("FRAME", ""));
      int pw = Math.min(sw - 16, this.font.width(plateText) + 24);
      int pcol = fr != null ? fr.color() : 0xFF3A5068;
      Fx.round(g, mid - pw / 2, feet + 7, pw, 15, 6, pcol);
      Fx.round(g, mid - pw / 2 + 1, feet + 8, pw - 2, 13, 5, 0xFF0B121C);
      this.tc(g, this.fit(plateText, pw - 12), mid - pw / 2, pw, feet + 11, fr != null ? Fx.lighten(fr.color(), 0.3) : TEXT);
      if (fr != null && anim) Fx.sheen(g, mid - pw / 2, feet + 7, pw, 15, now, 2200.0, 0.9);
      this.t(g, this.fit(preview != null ? "APERÇU : " + Cosmetics.byId(preview).name() : "Votre tenue", sw - 110), this.cx + 8, this.cy + 7, preview != null ? GOLD : MUTED);
      this.t(g, "TENUES", this.cx + 8, this.cy + stH - PRESET_H + 1, MUTED);
      this.tr(g, this.lSkin ? "skin + 3D" : "silhouette", this.cx + sw - 8, this.cy + stH - PRESET_H + 1, DIM);

      // Liste des cosmétiques de l'emplacement.
      if (items.isEmpty()) this.t(g, "Aucun élément avec ce filtre.", rx + 10, this.cy + 42, DIM);
      int y = this.cy + 28;
      for (int i = this.lScroll; i < Math.min(items.size(), this.lScroll + rows); i++) {
         Cosmetics.Item it = items.get(i);
         boolean own = this.owns(it.id());
         boolean on = worn(this.m.equipped.get(slot.name()), it.id());
         this.card(g, rx, y, rw, 34);
         int col = own ? it.color() : DIM;
         Fx.gradH(g, rx + 1, y + 1, rw / 3, 32, Fx.a(col, own ? 0.28 : 0.08), Fx.a(col, 0.0));
         if (on && anim) Fx.glow(g, rx, y, rw, 34, it.color(), 0.35 + 0.3 * Fx.pulse(now, 1200.0, 0.0), 2);
         Fx.round(g, rx + 6, y + 4, 26, 26, 6, Fx.darken(col, 0.55));
         Fx.outline(g, rx + 6, y + 4, 26, 26, Fx.a(col, 0.9));
         g.fakeItem(this.icon(Cosmetics.physicalItem(it.id())), rx + 11, y + 9);
         String nm = this.fit(it.name(), rw - 190);
         this.t(g, nm, rx + 40, y + 7, own ? TEXT : MUTED);
         StringBuilder stars = new StringBuilder();
         for (int s = 0; s <= it.rarity(); s++) stars.append('★');
         this.t(g, stars.toString(), rx + 46 + this.font.width(nm), y + 7, col);
         this.t(g, this.fit(it.blurb(), rw - 150), rx + 40, y + 19, MUTED);
         if (!own) this.tr(g, "niv. " + it.level() + " requis", rx + rw - 28, y + 13, it.level() <= this.m.seasonLevel ? ACC : DIM);
         else if (slot == Cosmetics.Slot.ARMOR) this.tr(g, "pièce à porter", rx + rw - 28, y + 13, ACC);
         else if (on) this.tr(g, "ÉQUIPÉ", rx + rw - 104, y + 13, ACC);
         boolean fav = this.m.favorites.contains(it.id());
         this.tc(g, "★", rx + rw - 22, 16, y + 13, fav ? GOLD : 0xFF3C5266);
         y += 38;
      }
      if (items.size() > rows) this.tr(g, (this.lScroll + 1) + "-" + Math.min(items.size(), this.lScroll + rows) + " / " + items.size() + " · molette", this.cx + this.cw - 4, this.cy + 28 + rows * 38 + 5, DIM);

      // Reliques évolutives : le stade suit le niveau général du joueur.
      int ry = this.cy + this.ch - 48;
      this.cardTitle(g, "Reliques évolutives · niveau général " + this.m.generalLevel, this.cx, ry - 12, this.cw, GOLD);
      int rwid = (this.cw - 8) / Cosmetics.RELICS.size();
      for (int i = 0; i < Cosmetics.RELICS.size(); i++) {
         Cosmetics.Relic r = Cosmetics.RELICS.get(i);
         int x = this.cx + i * (rwid + 8);
         int st = r.stage(this.m.generalLevel);
         int next = r.nextLevel(this.m.generalLevel);
         this.card(g, x, ry, rwid, 40);
         Fx.gradH(g, x + 1, ry + 1, 60, 38, Fx.a(GOLD, 0.2), Fx.a(GOLD, 0.0));
         g.fakeItem(this.icon(r.icons()[st]), x + 10, ry + 12);
         this.t(g, this.fit(r.name(), rwid - 50), x + 34, ry + 7, TEXT);
         this.t(g, this.fit(r.stageNames()[st] + (next < 0 ? " · stade maximal" : " · prochain : niveau " + next), rwid - 44), x + 34, ry + 20, next < 0 ? GOLD : MUTED);
         double f = next < 0 ? 1.0 : Math.max(0.0, Math.min(1.0, (double)(this.m.generalLevel - r.stageLevels()[st]) / (next - r.stageLevels()[st])));
         this.bar(g, x + 34, ry + 31, rwid - 44, 4, this.smooth("relic" + i, f), GOLD);
      }
      if (this.m.pendingItems > 0) this.tr(g, this.m.pendingItems + " objet(s) du Pass en cours de remise", this.px + this.W - 14, this.py + 49, ORANGE);
   }

   private static void blk(GuiGraphicsExtractor g, int cxm, int top, int u, int x, int y, int w, int h, int c) {
      g.fill(cxm + x * u, top + y * u, cxm + (x + w) * u, top + (y + h) * u, c);
   }

   /** Vrai si {@code id} fait partie de ce qui est porté dans l'emplacement (l'armure en contient plusieurs, séparés par des virgules). */
   private static boolean worn(String equipped, String id) {
      if (equipped == null) return false;
      for (String s : equipped.split(",")) if (s.equals(id)) return true;
      return false;
   }

   /** Personnage en blocs (32 unités de haut) habillé des cosmétiques de {@code look} : emplacement → identifiant. */
   private void drawAvatar(GuiGraphicsExtractor g, int cxm, int feet, int u, Map<String, String> look, long now) {
      boolean anim = this.anim();
      String emote = look.getOrDefault("EMOTE", "");
      int sway = anim && emote.equals("cos:emote-dance") ? (int)Math.round(Math.sin(now / 190.0) * u) : 0;
      int bob = anim ? (int)Math.round(Math.sin(now / 520.0) * 0.8) : 0;
      int cx0 = cxm + sway;
      int top = feet - 32 * u + bob;
      Cosmetics.Item cape = Cosmetics.byId(look.getOrDefault("CAPE", ""));
      Cosmetics.Item pack = Cosmetics.byId(look.getOrDefault("BACKPACK", ""));
      Cosmetics.Item hat = Cosmetics.byId(look.getOrDefault("HAT", ""));
      boolean helm = worn(look.get("ARMOR"), "cos:armor-helm");
      // Le casier ne garde qu'une pièce par emplacement : l'aperçu montre la pièce équipée ou survolée.
      String armor = look.getOrDefault("ARMOR", "");
      boolean chest = worn(armor, "cos:armor-chest"), legs = worn(armor, "cos:armor-legs"), boots = worn(armor, "cos:armor-boots");
      int skin = 0xFFD6A27E, shirt = 0xFF2E86D1, pants = 0xFF3A3E9C, shoes = 0xFF2A2B3A;

      if (pack != null && pack.id().equals("cos:back-wings")) {
         double fl = anim ? Math.sin(now / 260.0) * 0.8 : 0.0;
         int wc = Fx.a(pack.color(), 0.55);
         blk(g, cx0, top, u, -13, 6 + (int)fl, 9, 3, wc);
         blk(g, cx0, top, u, -12, 9 + (int)fl, 8, 4, Fx.a(pack.color(), 0.4));
         blk(g, cx0, top, u, 4, 6 + (int)fl, 9, 3, wc);
         blk(g, cx0, top, u, 4, 9 + (int)fl, 8, 4, Fx.a(pack.color(), 0.4));
      }
      if (cape != null) {
         int sw2 = anim ? (int)Math.round(Math.sin(now / 340.0) * 1.0) : 0;
         Fx.gradV(g, cx0 - 4 * u - sw2, top + 8 * u, 8 * u + 2 * sw2, 17 * u, cape.color(), Fx.darken(cape.color(), 0.55));
         blk(g, cx0, top, u, -4, 8, 8, 1, Fx.lighten(cape.color(), 0.3));
      }
      // jambes
      blk(g, cx0, top, u, -4, 20, 4, 12, pants);
      blk(g, cx0, top, u, 0, 20, 4, 12, Fx.darken(pants, 0.12));
      blk(g, cx0, top, u, -4, 29, 4, 3, shoes);
      blk(g, cx0, top, u, 0, 29, 4, 3, shoes);
      // corps
      blk(g, cx0, top, u, -4, 8, 8, 12, shirt);
      blk(g, cx0, top, u, -4, 8, 8, 1, Fx.lighten(shirt, 0.25));
      // bras (emotes : salut, victoire)
      boolean wave = anim && emote.equals("cos:emote-wave") && Math.sin(now / 160.0) > 0;
      boolean cheer = emote.equals("cos:emote-cheer");
      int cb = cheer && anim ? (int)Math.round(Math.sin(now / 220.0) * 1.0) : 0;
      if (cheer) {
         blk(g, cx0, top, u, -8, -4 + cb, 4, 12, skin);
         blk(g, cx0, top, u, 4, -4 + cb, 4, 12, skin);
      } else {
         blk(g, cx0, top, u, -8, 8, 4, 12, shirt);
         blk(g, cx0, top, u, -8, 18, 4, 2, skin);
         if (emote.equals("cos:emote-wave")) {
            blk(g, cx0, top, u, 4, wave ? 0 : 2, 4, wave ? 12 : 10, shirt);
            blk(g, cx0, top, u, 4, wave ? 0 : 2, 4, 2, skin);
         } else {
            blk(g, cx0, top, u, 4, 8, 4, 12, shirt);
            blk(g, cx0, top, u, 4, 18, 4, 2, skin);
         }
      }
      // tête
      blk(g, cx0, top, u, -4, 0, 8, 8, skin);
      blk(g, cx0, top, u, -4, 0, 8, 2, 0xFF3A2A1E);
      blk(g, cx0, top, u, -4, 2, 1, 2, 0xFF3A2A1E);
      blk(g, cx0, top, u, 3, 2, 1, 2, 0xFF3A2A1E);
      blk(g, cx0, top, u, -3, 4, 2, 1, 0xFFFFFFFF);
      blk(g, cx0, top, u, 1, 4, 2, 1, 0xFFFFFFFF);
      blk(g, cx0, top, u, -2, 4, 1, 1, 0xFF2A3A66);
      blk(g, cx0, top, u, 1, 4, 1, 1, 0xFF2A3A66);
      blk(g, cx0, top, u, -1, 6, 2, 1, 0xFFB5705A);
      // armure d'Émero (pièce équipée ou aperçue)
      Cosmetics.Item ai = Cosmetics.byId(armor);
      int armorCol = ai != null ? ai.color() : 0;
      if (helm) {
         blk(g, cx0, top, u, -5, -1, 10, 3, armorCol);
         blk(g, cx0, top, u, -5, 2, 1, 5, Fx.darken(armorCol, 0.2));
         blk(g, cx0, top, u, 4, 2, 1, 5, Fx.darken(armorCol, 0.2));
         blk(g, cx0, top, u, -5, -1, 10, 1, Fx.lighten(armorCol, 0.4));
      }
      if (chest) {
         blk(g, cx0, top, u, -5, 8, 10, 12, armorCol);
         blk(g, cx0, top, u, -5, 8, 10, 1, Fx.lighten(armorCol, 0.4));
         blk(g, cx0, top, u, -1, 10, 2, 6, Fx.lighten(armorCol, 0.3));
      }
      if (legs) {
         blk(g, cx0, top, u, -5, 20, 5, 9, armorCol);
         blk(g, cx0, top, u, 0, 20, 5, 9, Fx.darken(armorCol, 0.15));
      }
      if (boots) {
         blk(g, cx0, top, u, -5, 28, 5, 4, armorCol);
         blk(g, cx0, top, u, 0, 28, 5, 4, Fx.darken(armorCol, 0.15));
      }
      // sac à dos
      if (pack != null && pack.id().equals("cos:back-satchel")) {
         blk(g, cx0, top, u, 4, 12, 4, 7, pack.color());
         blk(g, cx0, top, u, 4, 12, 4, 1, Fx.lighten(pack.color(), 0.3));
         blk(g, cx0, top, u, 5, 14, 2, 2, Fx.darken(pack.color(), 0.4));
      }
      // chapeaux
      if (hat != null && hat.id().equals("cos:hat-crown")) {
         blk(g, cx0, top, u, -4, -3, 8, 3, hat.color());
         blk(g, cx0, top, u, -4, -5, 2, 2, hat.color());
         blk(g, cx0, top, u, -1, -6, 2, 3, hat.color());
         blk(g, cx0, top, u, 2, -5, 2, 2, hat.color());
         blk(g, cx0, top, u, -1, -2, 2, 1, 0xFFE0405A);
      } else if (hat != null) {
         blk(g, cx0, top, u, -6, -1, 12, 2, hat.color());
         blk(g, cx0, top, u, -4, -4, 8, 3, Fx.darken(hat.color(), 0.15));
         blk(g, cx0, top, u, -4, -2, 8, 1, 0xFF5A3A22);
      }
   }

   // ───────────────────────── Rendu principal ─────────────────────────
   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
      PinHud.hideNow();
      long now = System.currentTimeMillis();
      if (now - this.lastRefresh > 5000L) {
         this.lastRefresh = now;
         this.send("rf_refresh", "", 0, 0);
      }
      this.lastFrame = now;
      this.lmx = mx;
      this.lmy = my;
      boolean anim = this.anim();
      double transition = anim ? easeOut((now - this.transitionAt) / 260.0) : 1.0;
      long age = now - this.openedAt;
      int accent = this.tabAccent();
      double beat = anim ? Fx.pulse(now, 2200.0, 0.0) : 0.5;

      // Cadre : ombre, halo respirant, bordure teintée par l'onglet.
      g.fill(this.px - 6, this.py - 6, this.px + this.W + 6, this.py + this.H + 6, 0x88000000);
      if (anim) Fx.glow(g, this.px, this.py, this.W, this.H, accent, 0.45 + 0.35 * beat, 5);
      this.panel(g, this.px, this.py, this.W, this.H, WIN, Fx.mix(0xFF315064, accent, 0.5));
      Fx.gradV(g, this.px + 1, this.py + 40, this.W - 2, this.H - 41, 0xFF0C1828, 0xFF070A14);

      // En-tête : dégradé vivant, rayures lentes, reflet qui passe.
      Fx.gradH(g, this.px + 1, this.py + 1, this.W - 2, 38, Fx.mix(0xFF0F3A44, accent, 0.18), 0xFF1B1646);
      if (anim) {
         Fx.stripes(g, this.px + 1, this.py + 1, this.W - 2, 38, accent, 0.045, now);
         Fx.sheen(g, this.px + 1, this.py + 1, this.W - 2, 38, now, 5200.0, 0.8);
      }
      g.fill(this.px + 1, this.py + 39, this.px + this.W - 1, this.py + 40, Fx.a(accent, 0.55));
      int sweep = (int)Math.round(this.W * transition);
      if (sweep > 0) Fx.gradH(g, this.px + 1, this.py + 38, sweep, 2, Fx.a(accent, 0.2), Fx.a(Fx.lighten(accent, 0.3), 0.95));

      // Marque : émeraude qui respire, étincelle.
      if (anim) Fx.glow(g, this.px + 12, this.py + 9, 24, 24, ACC, 0.5 + 0.5 * beat, 4);
      Fx.rr(g, this.px + 12, this.py + 9, 24, 24, 0xFF123D35);
      Fx.gradV(g, this.px + 13, this.py + 10, 22, 22, 0xFF1C6B55, 0xFF0F2F2C);
      g.fakeItem(new ItemStack(Items.EMERALD), this.px + 16, this.py + 13);
      if (anim) {
         double sp = Fx.pulse(now, 1700.0, 1.3);
         if (sp > 0.6) Fx.sparkle(g, this.px + 33, this.py + 12, 2, 0xFFFFFFFF, (sp - 0.6) * 2.5);
      }
      this.t(g, "ÉMERO", this.px + 44, this.py + 10, anim ? Fx.mix(TEXT, CYAN, beat * 0.5) : TEXT);
      this.t(g, "REFORGÉ", this.px + 44, this.py + 21, anim ? Fx.mix(ACC, GOLD, beat) : ACC);

      // Solde : pastille dorée, éclat quand de l'argent arrive.
      String bal = this.balanceText(now);
      int balW = Math.min(200, this.font.width(bal) + 30);
      int balX = this.px + this.W - balW - 14;
      double gainK = anim ? Math.max(0.0, 1.0 - (now - this.gainAt) / 1400.0) : 0.0;
      if (gainK > 0.0) Fx.glow(g, balX, this.py + 7, balW, 25, GOLD, gainK, 5);
      Fx.rr(g, balX, this.py + 7, balW, 25, Fx.mix(0xFF4A3A12, GOLD, gainK * 0.5));
      Fx.gradV(g, balX + 1, this.py + 8, balW - 2, 23, Fx.mix(0xFF2A2A22, 0xFF6A5420, gainK), 0xFF141A22);
      this.t(g, "Ɇ", balX + 9, this.py + 15, GOLD);
      this.t(g, this.fit(bal, balW - 28), balX + 22, this.py + 15, gainK > 0.0 ? Fx.mix(GOLD, 0xFFFFFFFF, gainK) : GOLD);
      this.t(g, this.fit(this.m.seasonName + " · niv. " + this.m.seasonLevel, this.W - balW - 200), this.px + 130, this.py + 15, MUTED);

      // Barre latérale : fond, onglets colorés ; l'onglet actif a une barre lumineuse et un halo.
      int sbx = this.px + 4, sby = this.py + 44;
      Fx.gradV(g, sbx, sby, this.sbW() + 8, this.H - 44 - 30, 0xFF0B1522, 0xFF080D16);
      g.fill(sbx + this.sbW() + 8, sby, sbx + this.sbW() + 9, sby + this.H - 44 - 30, Fx.a(accent, 0.35));
      for (int k = 0; k < this.chipCount(); k++) {
         int t = CHIPS[k];
         int col = navColor(t);
         int[] r = this.sbRect(k);
         int x = r[0], y = r[1], w = r[2], h = r[3];
         boolean sel = this.tab == t;
         boolean hot = mx >= x && mx < x + w && my >= y && my < y + h;
         if (sel && anim) Fx.glow(g, x, y, w, h, col, 0.35 + 0.3 * Fx.pulse(now, 1100.0, k), 3);
         Fx.round(g, x, y, w, h, 8, sel ? Fx.lighten(col, 0.3) : Fx.mix(0xFF1A2738, col, hot ? 0.7 : 0.25));
         Fx.gradH(g, x + 1, y + 1, w - 2, h - 2, sel ? Fx.mix(0xFF16263A, col, 0.55) : Fx.mix(0xFF0F1A28, col, hot ? 0.3 : 0.08), sel ? Fx.mix(0xFF0C1522, col, 0.18) : 0xFF0B1320);
         if (sel) {
            Fx.round(g, x + 2, y + 4, 3, h - 8, 1, Fx.lighten(col, 0.5));
            if (anim) Fx.sheen(g, x + 1, y, w - 2, h - 2, now, 2800.0, 0.8);
         }
         int badge = t == 1 ? this.m.unclaimedQuests : t == 2 ? this.m.unclaimedTiers : t == 6 ? this.m.pendingItems : 0;
         if (badge > 0) {
            int bx = x + w - 15, bY = y + 3;
            if (anim) Fx.glow(g, bx, bY, 12, 11, GOLD, 0.3 + 0.5 * Fx.pulse(now, 800.0, k), 2);
            Fx.round(g, bx, bY, 12, 11, 5, GOLD);
            this.tc(g, String.valueOf(Math.min(9, badge)), bx, 12, bY + 2, 0xFF1A1405);
         }
      }
      // En-tête de page commun : titre de l'onglet + trait d'accent, identique partout.
      this.t(g, TITLES[this.tab].toUpperCase(java.util.Locale.ROOT), this.cx, this.py + 52, Fx.lighten(accent, 0.25));
      Fx.gradH(g, this.cx, this.py + 64, this.cw, 1, Fx.a(accent, 0.7), Fx.a(accent, 0.0));

      // Barre d'état.
      int by = this.py + this.H - 17;
      g.fill(this.cx - 4, by - 5, this.px + this.W - 8, by - 4, BORDER);
      if (now < this.toastUntil) {
         boolean bad = this.toast.startsWith("✖");
         double in = anim ? Fx.easeBack((this.toastUntil - 6000L < 0 ? 1 : (now - (this.toastUntil - 6000L)) / 320.0)) : 1.0;
         int off = (int)((1.0 - Math.min(1.0, in)) * 14);
         Fx.gradH(g, this.cx - 4 - off, by - 2, this.cw - 120, 14, bad ? 0xFF3A1C22 : 0xFF14402C, bad ? 0xFF1E1620 : 0xFF121E2A);
         Fx.outline(g, this.cx - 4 - off, by - 2, this.cw - 120, 14, bad ? 0xFF7A2E36 : 0xFF2E8A58);
         this.t(g, this.fit(this.toast, this.cw - 128), this.cx + 2 - off, by + 1, bad ? RED : ACC);
      } else {
         this.t(g, "Données synchronisées avec le serveur · actualisation automatique", this.cx + 2, by + 1, DIM);
      }

      // Zone de contenu : fond profond + poussières lumineuses.
      Fx.gradV(g, this.cx - 6, this.cy - 5, this.px + this.W - 10 - (this.cx - 6), this.py + this.H - 31 - (this.cy - 5), 0xFF0E1B2B, 0xFF0A111C);
      Fx.outline(g, this.cx - 6, this.cy - 5, this.px + this.W - 10 - (this.cx - 6), this.py + this.H - 31 - (this.cy - 5), 0xFF1B2E42);
      this.hits.clear();
      switch (this.tab) {
         case 0 -> this.home(g, now);
         case 1 -> this.quests(g, mx, my, now);
         case 2 -> this.season(g, mx, my, now);
         case 3 -> this.progress(g, now);
         case 6 -> this.casier(g, mx, my, now);
         case 4 -> this.economy(g);
         case 5 -> this.admin(g);
         default -> { }
      }
      super.extractRenderState(g, mx, my, pt);
      for (Btn b : this.btns) this.drawBtn(g, b, mx, my);
      for (int k = 0; k < this.chipCount(); k++) {
         int t = CHIPS[k];
         int[] r = this.sbRect(k);
         int x = r[0], y = r[1], w = r[2], h = r[3];
         boolean sel = this.tab == t;
         double stc = anim ? Fx.stagger(now, this.openedAt, k, 60, 340) : 1.0;
         int off = (int)((1.0 - stc) * 10);
         g.fakeItem(this.icon(CHIP_ICON[t]), x + (w >= 80 ? 8 : (w - 16) / 2), y + (h - 16) / 2 - off);
         if (w >= 80) this.t(g, this.fit(NAV[t], w - 52), x + 30, y + (h - 8) / 2 - off, Fx.a(sel ? 0xFFFFFFFF : TEXT, stc));
      }
      if (transition < 1.0) {
         int h = (int)Math.round(2 * (1.0 - transition));
         if (h > 0) g.fill(this.cx, this.cy - 3, this.cx + (int)(this.cw * transition), this.cy - 3 + h, accent);
      }
      this.fxLayer(g, now, age);
      this.drawReveal(g, now);
      this.fx.render(g, now);
      double entrance = anim ? easeOut(age / 240.0) : 1.0;
      if (entrance < 1.0) g.fill(this.px + 1, this.py + 1, this.px + this.W - 1, this.py + this.H - 1, EmeroHud.alpha(0xFF080B10, (1.0 - entrance) * 0.42));
   }

   /** Effets de fête : éclat d'ouverture, éclair de niveau, rafales de confettis déclenchées. */
   private void fxLayer(GuiGraphicsExtractor g, long now, long age) {
      boolean anim = this.anim();
      if (this.pendingBurst > 0) {
         int kind = this.pendingBurst;
         this.pendingBurst = 0;
         if (anim) {
            int mid = this.px + this.W / 2;
            if (kind == 1) {
               this.fx.burst(this.px + 24, this.py + 21, 26, new int[]{ACC, CYAN, GOLD, 0xFFFFFFFF}, 0.8);
            } else if (kind == 2) {
               this.fx.burst(this.cx + this.cw / 2.0, this.cy + 40, 44, null, 1.0);
            } else {
               this.fx.burst(this.px + this.W * 0.25, this.py + this.H * 0.45, 60, null, 1.35);
               this.fx.burst(this.px + this.W * 0.75, this.py + this.H * 0.45, 60, null, 1.35);
               this.fx.rain(this.px + 20, this.W - 40, this.py + 42, 50, null);
               this.celebrateAt = now;
            }
         }
      }
      if (!anim) return;
      if (age < 700L) {
         double k = age / 700.0;
         int bx = this.px + (int)(this.W * easeOut(k));
         int fadeBand = (int)(255 * (1.0 - k) * 0.55);
         if (fadeBand > 0) Fx.gradH(g, Math.max(this.px, bx - 26), this.py + 1, Math.min(26, bx - this.px), this.H - 2, 0x00FFFFFF, (fadeBand << 24) | 0xBFFFEA);
      }
      long since = now - this.levelFlashAt;
      long sinceCel = now - this.celebrateAt;
      long t0 = Math.min(since, sinceCel);
      if (t0 < 1300L) {
         double k = 1.0 - t0 / 1300.0;
         for (int i = 0; i < 7; i++) {
            g.fill(this.px + i, this.py + i, this.px + this.W - i, this.py + i + 1, Fx.a(GOLD, k * (0.7 - i * 0.09)));
            g.fill(this.px + i, this.py + this.H - i - 1, this.px + this.W - i, this.py + this.H - i, Fx.a(GOLD, k * (0.7 - i * 0.09)));
            g.fill(this.px + i, this.py + i, this.px + i + 1, this.py + this.H - i, Fx.a(GOLD, k * (0.7 - i * 0.09)));
            g.fill(this.px + this.W - i - 1, this.py + i, this.px + this.W - i, this.py + this.H - i, Fx.a(GOLD, k * (0.7 - i * 0.09)));
         }
         double rk = easeOut(t0 / 1300.0);
         Fx.ring(g, this.px + this.W / 2, this.py + this.H / 2, rk * this.W * 0.45, GOLD, k * 0.9, 2);
         Fx.ring(g, this.px + this.W / 2, this.py + this.H / 2, rk * this.W * 0.32, ACC, k * 0.8, 2);
      }
   }

   /** Fenêtre spéciale : récompense débloquée (se ferme au clic ou au bout de quelques secondes). */
   private void drawReveal(GuiGraphicsExtractor g, long now) {
      if (this.reveal == null) return;
      long age = now - this.revealAt;
      if (age > 6500L) {
         this.reveal = null;
         this.rebuild();
         return;
      }
      boolean anim = this.anim();
      double in = anim ? Fx.easeBack(age / 520.0) : 1.0;
      double fade = age > 5800L ? (6500L - age) / 700.0 : 1.0;
      double a = Math.max(0.0, Math.min(1.0, in)) * Math.max(0.0, fade);
      g.fill(this.px, this.py, this.px + this.W, this.py + this.H, EmeroHud.alpha(0xFF03050A, 0.72 * a));
      int w = Math.min(330, this.W - 40), h = 150;
      int x = this.px + (this.W - w) / 2, y = this.py + (this.H - h) / 2 - (int)((1.0 - Math.min(1.0, in)) * 24);
      Reforged.RewardType rt = Reforged.RewardType.valueOf(this.reveal[2]);
      int col = this.revealColor;
      int mid = x + w / 2, iconY = y + 62;
      if (anim) {
         Fx.rays(g, mid, iconY, 14, 70, col, a, now, 14);
         double r1 = (age % 1600L) / 1600.0;
         Fx.ring(g, mid, iconY, 12 + r1 * 62, col, a * (1.0 - r1), 2);
         double r2 = ((age + 800L) % 1600L) / 1600.0;
         Fx.ring(g, mid, iconY, 12 + r2 * 62, Fx.lighten(col, 0.4), a * (1.0 - r2) * 0.8, 1);
         Fx.glow(g, x, y, w, h, col, a * (0.6 + 0.4 * Fx.pulse(now, 800.0, 0.0)), 6);
      }
      this.panel(g, x, y, w, h, Fx.a(0xFF0B121C, a), Fx.a(col, a));
      Fx.gradV(g, x + 1, y + 1, w - 2, h - 2, Fx.a(Fx.mix(0xFF0B1220, col, 0.28), a), Fx.a(0xFF080C14, a));
      Fx.gradH(g, x + 1, y + 1, w - 2, 3, Fx.a(col, a), Fx.a(Fx.lighten(col, 0.5), a));
      if (anim) Fx.sheen(g, x + 1, y + 1, w - 2, h - 2, now, 2400.0, a);
      int titleCol = anim ? Fx.mix(GOLD, Fx.hue(now / 2500.0), 0.35) : GOLD;
      this.tc(g, "RÉCOMPENSE DÉBLOQUÉE", x, w, y + 12, Fx.a(titleCol, a));
      if (anim) {
         for (int i = 0; i < 10; i++) {
            double ang = i * Math.PI / 5.0 + age / 700.0;
            double r = 34 + 8 * Math.sin(age / 260.0 + i);
            int sx = (int)(mid + Math.cos(ang) * r), sy = (int)(iconY + 8 + Math.sin(ang) * r * 0.7);
            Fx.sparkle(g, sx, sy, 1 + (i & 1), i % 3 == 0 ? 0xFFFFFFFF : col, a * (0.5 + 0.5 * Math.sin(age / 180.0 + i)));
         }
      }
      double pop = anim ? Fx.elastic(age / 700.0) : 1.0;
      int bob = anim ? (int)Math.round(Math.sin(now / 300.0) * 2) : 0;
      Fx.rr(g, mid - 14, iconY - 6 - bob, 28, 28, Fx.a(Fx.darken(col, 0.6), a));
      Fx.outline(g, mid - 14, iconY - 6 - bob, 28, 28, Fx.a(col, a));
      g.fakeItem(this.icon(this.revealIcon), mid - 8, iconY - bob + (int)((1.0 - Math.min(1.2, pop)) * 30));
      this.tc(g, this.fit(this.reveal[0], w - 20), x, w, y + 96, Fx.a(TEXT, a));
      this.tc(g, this.reveal[1] + (this.reveal[3].isEmpty() ? "" : " · niveau " + this.reveal[3]), x, w, y + 109, Fx.a(MUTED, a));
      if (!this.reveal[4].isEmpty()) this.tc(g, this.reveal[4], x, w, y + 121, Fx.a(Fx.mix(GOLD, 0xFFFFFFFF, Fx.pulse(now, 500.0, 0.0) * 0.4), a));
      this.tc(g, "Cliquez pour continuer", x, w, y + 137, Fx.a(DIM, a * (anim ? 0.6 + 0.4 * Fx.pulse(now, 1100.0, 0.0) : 1.0)));
   }

   private int tabAccent() {
      int th = Cosmetics.themeColor(this.m.equipped.getOrDefault("THEME", ""));
      return th != 0 ? th : navColor(this.tab);
   }

   private static int navColor(int i) {
      return switch (i) {
         case 1 -> ACC;
         case 2 -> GOLD;
         case 3 -> PURPLE;
         case 4 -> ORANGE;
         case 5 -> RED;
         case 6 -> 0xFFFF8FB8;
         default -> CYAN;
      };
   }

   public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
      int d = scrollY > 0.0 ? -1 : 1;
      if (this.tab == 1) {
         this.qScroll += d;
         this.rebuild();
         return true;
      }
      if (this.tab == 6) {
         this.lScroll += d;
         this.rebuild();
         return true;
      }
      if (this.tab == 2) {
         this.trackTarget += d * 2;
         this.trackTarget = Math.max(0, Math.min(Math.max(0, this.m.tiers.size() - this.tilesVisible()), this.trackTarget));
         this.rebuild();
         return true;
      }
      return super.mouseScrolled(x, y, scrollX, scrollY);
   }

   // ───────────────────────── Primitives ─────────────────────────
   private double smooth(String key, double target) {
      target = Math.max(0.0, Math.min(1.0, target));
      if (!this.anim()) {
         this.disp.put(key, target);
         return target;
      }
      double cur = this.disp.getOrDefault(key, 0.0);
      cur += (target - cur) * 0.12;
      if (Math.abs(target - cur) < 0.002) cur = target;
      this.disp.put(key, cur);
      return cur;
   }

   private String remaining(long ms) {
      if (ms <= 0) return "terminé";
      long min = ms / 60000L;
      if (min < 60) return Math.max(1, min) + " min";
      if (min < 2880) return min / 60 + " h " + (min % 60 < 10 ? "0" : "") + min % 60;
      return min / 1440 + " j";
   }

   private static long num(String s) {
      try {
         return Long.parseLong(s.trim());
      } catch (NumberFormatException e) {
         return 0L;
      }
   }

   private static double easeOut(double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      return 1.0 - Math.pow(1.0 - t, 3.0);
   }

   private static double easeBack(double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      double c = 1.4;
      return 1.0 + (c + 1.0) * Math.pow(t - 1.0, 3.0) + c * Math.pow(t - 1.0, 2.0);
   }

   private String fit(String s, int maxW) {
      if (s == null) return "";
      if (this.font.width(s) <= maxW) return s;
      while (s.length() > 1 && this.font.width(s + "…") > maxW) s = s.substring(0, s.length() - 1);
      return s + "…";
   }

   private void t(GuiGraphicsExtractor g, String s, int x, int y, int c) {
      g.text(this.font, s, x, y, c);
   }

   private void tr(GuiGraphicsExtractor g, String s, int xr, int y, int c) {
      g.text(this.font, s, xr - this.font.width(s), y, c);
   }

   private void tc(GuiGraphicsExtractor g, String s, int x, int w, int y, int c) {
      g.text(this.font, s, x + (w - this.font.width(s)) / 2, y, c);
   }

   private void rr(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) {
      g.fill(x + 1, y, x + w - 1, y + h, c);
      g.fill(x, y + 1, x + w, y + h - 1, c);
   }

   private void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int border) {
      this.rr(g, x, y, w, h, border);
      this.rr(g, x + 1, y + 1, w - 2, h - 2, fill);
   }

   private void card(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      boolean hot = this.lmx >= x && this.lmx < x + w && this.lmy >= y && this.lmy < y + h && w < 420;
      int ac = this.tabAccent();
      this.rr(g, x, y, w, h, hot ? Fx.a(ac, 0.7) : Fx.a(BORDER, 0.8));
      Fx.gradV(g, x + 1, y + 1, w - 2, h - 2, hot ? 0xFF1D3350 : 0xFF17283D, hot ? 0xFF111F31 : 0xFF0F1A29);
      g.fill(x + 2, y + 1, x + w - 2, y + 2, EmeroHud.alpha(0xFFFFFFFF, hot ? 0.16 : 0.07));
      if (h > 14) g.fill(x + 1, y + 3, x + 3, y + h - 3, Fx.a(ac, hot ? 0.9 : 0.35));
   }

   private void cardTitle(GuiGraphicsExtractor g, String s, int x, int y, int w, int accent) {
      this.rr(g, x, y + 1, 3, 8, accent);
      this.t(g, s.toUpperCase(Locale.ROOT), x + 8, y, TEXT);
   }

   private void ico(GuiGraphicsExtractor g, ItemStack s, int x, int y) {
      g.fakeItem(s, x, y);
   }

   private void bar(GuiGraphicsExtractor g, int x, int y, int w, int h, double frac, int color) {
      this.rr(g, x, y, w, h, Fx.a(color, 0.3));
      this.rr(g, x + 1, y + 1, w - 2, h - 2, 0xFF060A10);
      int fw = (int)Math.round(Math.max(0.0, Math.min(1.0, frac)) * (w - 2));
      if (fw > 0) {
         Fx.gradH(g, x + 1, y + 1, fw, h - 2, Fx.darken(color, 0.3), Fx.lighten(color, 0.12));
         if (h >= 6) g.fill(x + 1, y + 1, x + 1 + fw, y + 2, EmeroHud.alpha(0xFFFFFFFF, 0.28));
         if (this.anim() && fw > 8 && h >= 5) {
            Fx.sheen(g, x + 1, y + 1, fw, h - 2, this.lastFrame + x * 13L, 2200.0, 1.0);
            if (frac < 0.999) g.fill(x + fw - 1, y + 1, x + fw + 1, y + h - 1, Fx.a(0xFFFFFFFF, 0.55 + 0.4 * Fx.pulse(this.lastFrame, 600.0, 0.0)));
         }
      }
   }

   private void drawBtn(GuiGraphicsExtractor g, Btn b, int mx, int my) {
      if (b.on != null) b.w.active = b.on.getAsBoolean();
      boolean act = b.w.active;
      boolean hot = act && mx >= b.x && mx < b.x + b.bw && my >= b.y && my < b.y + b.bh;
      boolean sel = b.sel != null && b.sel.getAsBoolean();
      boolean anim = this.anim();
      long now = this.lastFrame;
      boolean label = true;
      int fg = TEXT;
      switch (b.style) {
         case 0 -> {
            int ac = this.tabAccent();
            if (act && anim) Fx.glow(g, b.x, b.y, b.bw, b.bh, ac, hot ? 0.95 : 0.25 + 0.3 * Fx.pulse(now, 1300.0, b.x), hot ? 4 : 2);
            this.rr(g, b.x, b.y, b.bw, b.bh, !act ? BORDER : Fx.lighten(ac, hot ? 0.45 : 0.15));
            if (act) Fx.gradV(g, b.x + 1, b.y + 1, b.bw - 2, b.bh - 2, Fx.lighten(ac, hot ? 0.35 : 0.18), Fx.darken(ac, hot ? 0.05 : 0.22));
            else Fx.gradV(g, b.x + 1, b.y + 1, b.bw - 2, b.bh - 2, 0xFF1A2634, 0xFF121B26);
            if (act) g.fill(b.x + 3, b.y + 2, b.x + b.bw - 3, b.y + 3, EmeroHud.alpha(0xFFFFFFFF, hot ? 0.4 : 0.22));
            if (act && anim) Fx.sheen(g, b.x + 1, b.y + 1, b.bw - 2, b.bh - 2, now + b.x * 11L, hot ? 900.0 : 3200.0, 1.0);
            fg = act ? 0xFF05110C : DIM;
         }
         case 1 -> {
            this.rr(g, b.x, b.y, b.bw, b.bh, !act ? 0xFF111B23 : hot ? Fx.a(this.tabAccent(), 0.8) : 0xFF2A4157);
            Fx.gradV(g, b.x + 1, b.y + 1, b.bw - 2, b.bh - 2, !act ? 0xFF111B23 : hot ? 0xFF2C4560 : 0xFF1F3348, !act ? 0xFF0E161D : hot ? 0xFF1C3046 : 0xFF152433);
            fg = act ? (hot ? 0xFFFFFFFF : TEXT) : DIM;
         }
         case 2 -> {
            if (hot) {
               this.rr(g, b.x, b.y, b.bw, b.bh, EmeroHud.alpha(0xFF2A4157, 0.35));
               Fx.outline(g, b.x, b.y, b.bw, b.bh, Fx.a(this.tabAccent(), 0.55));
            }
            label = false;
         }
         case 3 -> {
            if (sel) {
               Fx.gradV(g, b.x, b.y, b.bw, b.bh, 0xFF1C3552, 0xFF11202F);
               Fx.gradH(g, b.x + 2, b.y + b.bh - 2, b.bw - 4, 2, this.tabAccent(), Fx.lighten(this.tabAccent(), 0.4));
            } else if (hot) {
               Fx.gradV(g, b.x, b.y, b.bw, b.bh, 0xFF18293A, 0xFF111D29);
            }
            fg = sel ? TEXT : hot ? 0xFFC8D8E2 : MUTED;
         }
         default -> label = false; // 4 : navigation (libellés dessinés à part), 6 : fond cliquable
      }
      if (label) {
         String s = b.label.get();
         int ty = b.y + (b.bh - 8) / 2 + (hot && b.style <= 1 ? -1 : 0);
         this.tc(g, s, b.x, b.bw, ty, fg);
      }
   }

   private static String qcatLabelOf(int i) {
      return QCATS[i];
   }

   private final class Btn {
      Button w;
      Supplier<String> label;
      int style;
      int x;
      int y;
      int bw;
      int bh;
      BooleanSupplier on;
      BooleanSupplier sel;

      Btn selected(BooleanSupplier c) {
         this.sel = c;
         return this;
      }

      Btn when(BooleanSupplier c) {
         this.on = c;
         return this;
      }
   }
}
