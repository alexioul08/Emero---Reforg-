package fr.emero.mod;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Interface Économie d'Émero Reforgé : navigation unifiée, banque, entreprises, terrains et progression. */
public class EmeroScreen extends Screen {
   private static EmeroScreen current;
   private static final String[] TABS = new String[]{"Accueil", "Marché", "Banque", "Entreprises", "Terrains", "Progression", "Admin"};
   private static final String[] TITLES = new String[]{"Vue d'ensemble", "Marché et cotations", "Banque et assurance", "Entreprises et investissements", "Terrains et protections", "Progression et métiers", "Administration"};
   private static final net.minecraft.world.item.Item[] ICONS = new net.minecraft.world.item.Item[]{
      Items.EMERALD, Items.BARREL, Items.CHEST, Items.CRAFTING_TABLE, Items.GRASS_BLOCK, Items.EXPERIENCE_BOTTLE, Items.COMMAND_BLOCK
   };
   private static final String[] SORTS = new String[]{"Nom", "Prix", "Stock", "Tendance"};
   private static final String[] PERIODS = new String[]{"24 h", "7 jours", "30 jours"};
   private static final String[] MSUB = new String[]{"Boutique", "Courbes"};
   private static final String[] BSUB = new String[]{"Économie", "Compte", "Virements", "Prêts", "Faillite", "Assurance"};
   private static final String[] ASUB = new String[]{"Économie", "Sanctions"};
   private static final String[] CSUB = new String[]{"Vue générale", "Investir", "Équipe"};
   private static final String[] FLAGS = new String[]{"Poser", "Casser", "Utiliser", "Coffres", "Entités"};
   private static final String[] STATES = new String[]{"Stable", "Sous tension", "EN FAILLITE"};
   private static final int WIN = 0xFF0B1119;
   private static final int SIDE = 0xFF0A1520;
   private static final int CARD = 0xFF142330;
   private static final int CARD_HOT = 0xFF203746;
   private static final int BORDER = 0xFF294252;
   private static final int ACC = 0xFF35E6A1;
   private static final int ACC_HOT = 0xFF8CFFD0;
   private static final int ACC_BG = 0xFF123D35;
   private static final int TEXT = 0xFFF0F7FA;
   private static final int MUTED = 0xFFB8CCD8;
   private static final int DIM = 0xFF8AA3B3;
   private static final int GOLD = 0xFFFFD166;
   private static final int RED = 0xFFFF6B6B;
   private static final int BLUE = 0xFF5CCBFF;
   private static final int ORANGE = 0xFFFFB45E;
   private static final int ID = 1;
   private static final int NAME = 2;
   private static final int CAT = 3;
   private static final int BUY = 4;
   private static final int SELL = 5;
   private static final int STOCK = 6;
   private static final int CHG = 7;

   /** Une identité visuelle commune, avec une couleur d'accent propre à chaque univers. */
   private int tabAccent() {
      return switch (this.tab) {
         case 1 -> ORANGE;                 // marché : cuivre / échanges
         case 2 -> BLUE;                   // banque : confiance / liquidité
         case 3 -> 0xFF55D6B0;              // entreprises : croissance
         case 4 -> 0xFF9ABF72;              // terrains : nature / ancrage
         case 5 -> 0xFFC6A1FF;              // progression : magie / maîtrise
         case 6 -> RED;                    // administration : vigilance
         default -> ACC;                   // accueil : émeraude
      };
   }

   private int accentSoft() {
      return switch (this.tab) {
         case 1 -> 0xFF38291D;
         case 2 -> 0xFF1D2D40;
         case 3 -> 0xFF1B3933;
         case 4 -> 0xFF2A3522;
         case 5 -> 0xFF30283E;
         case 6 -> 0xFF3B2225;
         default -> ACC_BG;
      };
   }
   private Snap snap;
   private boolean live = true;
   private int tab;
   private int msub;
   private int bsub;
   private int asub;
   private int csub;
   private long selectedCompanyId;
   private String selectedEmployee = "";
   private String companyName = "";
   private String companyAmount = "500";
   private String companyShares = "100";
   private String companySharePrice = "10";
   private String employeeName = "";
   private String employeeWage = "100";
   private String companyItem = "minecraft:diamond";
   private String companyItemQty = "1";
   private String selJob = "miner";
   private double animFrac;
   private long animLast;
   private long openedAt = System.currentTimeMillis();
   private long transitionAt = System.currentTimeMillis();
   private long lastFrameAt;
   private final Map<String, Double> jobAnim = new HashMap<>();
   private String confirmTarget = "";
   private long confirmUntil;
   private int sort;
   private int catIdx;
   private int period;
   private int marketScroll;
   private int playerScroll;
   private int companyScroll;
   private int employeeScroll;
   private int inst = 5;
   private int W;
   private int H;
   private int px;
   private int py;
   private int navStep;
   private int navItemHeight;
   private int cx;
   private int cy;
   private int cw;
   private int ch;
   private boolean scopeAll;
   private String amt = "";
   private String qty = "1";
   private String search = "";
   private String sel = "";
   private String graph = "index";
   private String selPlayer = "";
   private String selChunk = "";
   private String pass = "";
   private String pass2 = "";
   private String oldPass = "";
   private String friend = "";
   private String toast = "";
   private long lastRefresh = System.currentTimeMillis();
   private long toastUntil;
   private final Map<String, ItemStack> icons = new HashMap<>();
   private final List<EmeroScreen.Btn> btns = new ArrayList<>();
   private final List<EditBox> boxes = new ArrayList<>();

   EmeroScreen(Snap s, int tab) {
      super(Component.literal("Émero"));
      this.snap = s;
      this.tab = tab >= 0 && tab <= 6 && (tab != 6 || s.admin) ? (tab == 0 ? 2 : tab) : 2;
      current = this;
      this.setToast(s.msg);
   }

   private void setToast(String m) {
      if (m != null && !m.isEmpty()) {
         this.toast = m;
         this.toastUntil = System.currentTimeMillis() + 6000L;
      }
   }

   static void receive(boolean open, String data) {
      Snap s = Snap.parse(data);
      if (open) {
         Minecraft.getInstance().gui.setScreen(new EmeroScreen(s, s.openTab));
      } else if (current != null && current.live) {
         current.snap = s;
         current.setToast(s.msg);
         boolean typing = false;

         for (EditBox b : current.boxes) {
            if (b.isFocused()) {
               typing = true;
            }
         }

         if (!typing) {
            current.rebuild();
         }
      }
   }

   public void onClose() {
      this.live = false;
      current = null;
      super.onClose();
   }

   protected void init() {
      this.rebuild();
   }

   private void send(String action, String s, long a, long b) {
      this.send(action, s, a, b, "", "");
   }

   private void send(String action, String s, long a, long b, String x, String y) {
      ClientPacketDistributor.sendToServer(
         new Net.Request(String.join("\u001f", action, s, a + "", b + "", UUID.randomUUID().toString(), this.graph, this.period + "", x, y)),
         new CustomPacketPayload[0]
      );
   }

   private void go(int t) {
      if (t == 0) t = 2;
      this.tab = t;
      this.transitionAt = System.currentTimeMillis();
      if (t == 5) {
         this.openedAt = System.currentTimeMillis();
         this.animFrac = 0.0;
         this.jobAnim.clear();
      }

      if (t == 1) {
         this.graph = this.msub == 1 ? this.graph : "index";
      }

      this.rebuild();
   }

   /** Champ mot de passe : masqué si l'API de formatage est disponible (recherche par réflexion). */
   private EditBox secret(int x, int y, int w, String init, String hint, Consumer<String> onChange) {
      EditBox e = this.box(x, y, w, init, hint, onChange);

      for (Method m : EditBox.class.getMethods()) {
         if ((m.getName().equals("addFormatter") || m.getName().equals("setFormatter")) && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInterface()) {
            try {
               Object fmt = Proxy.newProxyInstance(
                  m.getParameterTypes()[0].getClassLoader(),
                  new Class[]{m.getParameterTypes()[0]},
                  (proxy, method, args) -> {
                     if (method.getReturnType() == FormattedCharSequence.class && args != null && args.length > 0 && args[0] instanceof String s) {
                        return FormattedCharSequence.forward("•".repeat(s.length()), Style.EMPTY);
                     }

                     return switch (method.getName()) {
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        case "toString" -> "EmeroMask";
                        default -> null;
                     };
                  }
               );
               m.invoke(e, fmt);
               break;
            } catch (ReflectiveOperationException | RuntimeException ex) {
               // pas de masque : le champ reste lisible
            }
         }
      }

      return e;
   }

   private boolean term() {
      return this.snap.unlocked;
   }

   private void rebuild() {
      this.clearWidgets();
      this.btns.clear();
      this.boxes.clear();
      this.W = Math.min(this.width - 16, 940);
      this.H = Math.min(this.height - 16, 620);
      if (this.W < 420) this.W = Math.max(300, this.width - 8);
      if (this.H < 340) this.H = Math.max(220, this.height - 8);
      this.px = (this.width - this.W) / 2;
      this.py = (this.height - this.H) / 2;
      int visibleTabs = this.snap.admin ? 6 : 5;
      int navAvailable = Math.max(0, this.H - 126);
      this.navStep = Math.min(34, Math.max(24, visibleTabs > 1 ? navAvailable / (visibleTabs - 1) : 34));
      this.navItemHeight = Math.min(30, this.navStep - 3);
      this.cx = this.px + 148;
      this.cy = this.py + 78;
      this.cw = this.W - 166;
      this.ch = this.H - 116;
      if ((this.sel.isEmpty() || this.item(this.sel) == null) && !this.snap.items.isEmpty()) {
         this.sel = this.snap.items.get(0)[1];
      }

      for (int i = 1; i < TABS.length; i++) {
         if (i != 6 || this.snap.admin) {
            int t = i;
            this.btn("", 4, this.px + 8, this.py + 58 + (i - 1) * this.navStep, 128, this.navItemHeight, () -> this.go(t)).selected(() -> this.tab == t);
         }
      }

      if (this.H >= 400) {
         this.btn("◀ Quêtes et Pass", 1, this.px + 8, this.py + this.H - 58, 128, 18, () -> EmeroClient.requestHub(0));
      }

      switch (this.tab) {
         case 0 -> this.homeWidgets();
         case 1 -> this.marketTabWidgets();
         case 2 -> this.bankTabWidgets();
         case 3 -> this.companyWidgets();
         case 4 -> this.landWidgets();
         case 5 -> this.levelWidgets();
         case 6 -> this.adminWidgets();
         default -> {
         }
      }
   }

   private void subTabs(String[] names, int cur, java.util.function.IntConsumer pick) {
      int w = this.cw / names.length;

      for (int i = 0; i < names.length; i++) {
         int k = i;
         this.btn(names[i], 5, this.cx + i * w, this.cy, w - 3, 18, () -> pick.accept(k)).selected(() -> k == cur);
      }
   }

   private void homeWidgets() {
      int w = (this.cw - 8) / 2;
      int y = this.cy + 132;
      this.btn("", 2, this.cx, y, w, 36, () -> this.go(1));
      this.btn("", 2, this.cx + w + 8, y, w, 36, () -> this.go(2));
      this.btn("", 2, this.cx, y + 42, w, 36, () -> this.go(4));
      this.btn("", 2, this.cx + w + 8, y + 42, w, 36, () -> this.go(5));
      this.btn("", 2, this.cx, y + 84, w, 36, () -> this.go(3));
   }

   // ------------------------------------------------------------------ marché

   private void marketTabWidgets() {
      this.subTabs(MSUB, this.msub, k -> {
         this.msub = k;
         this.graph = k == 1 ? "price:" + this.sel : "index";
         this.send("refresh", "", 0L, 0L);
         this.rebuild();
      });
      if (this.msub == 0) {
         this.shopWidgets();
      } else {
         this.graphWidgets(new String[][]{{"Prix", "price:" + this.sel}, {"Stock", "stock:" + this.sel}, {"Indice", "index"}, {"Volume", "mvolume"}}, true);
      }
   }

   private void shopWidgets() {
      int oy = 22;
      this.box(this.cx, this.cy + oy, 82, this.search, "Rechercher…", vx -> {
         this.search = vx;
         this.marketScroll = 0;
      });
      this.btn("Tri : " + SORTS[this.sort], 1, this.cx + 86, this.cy + oy, 66, 18, () -> {
         this.sort = (this.sort + 1) % 4;
         this.rebuild();
      });
      List<String> cats = this.cats();
      this.btn(this.catIdx != 0 && this.catIdx <= cats.size() ? cats.get(this.catIdx - 1) : "Toutes catégories", 1, this.cx + 156, this.cy + oy,
         this.listW() - 156 + 2, 18, () -> {
            this.catIdx = (this.catIdx + 1) % (cats.size() + 1);
            this.marketScroll = 0;
            this.rebuild();
         });
      List<String[]> l = this.filtered();
      int rows = this.marketRows();
      this.marketScroll = clamp(this.marketScroll, 0, Math.max(0, l.size() - rows));

      for (int r = 0; r < rows && this.marketScroll + r < l.size(); r++) {
         String id = l.get(this.marketScroll + r)[1];
         this.btn("", 3, this.cx, this.cy + oy + 24 + r * 18, this.listW(), 18, () -> {
            this.sel = id;
            this.rebuild();
         }).selected(() -> id.equals(this.sel));
      }

      int dx = this.cx + this.listW() + 6;
      int dw = 124;
      int by = this.cy + oy + 78;
      this.btn("-", 1, dx, by, 18, 18, () -> {
         this.qty = Math.max(1L, num(this.qty) - 1L) + "";
         this.rebuild();
      });
      this.box(dx + 20, by, 46, this.qty, "qté", vx -> this.qty = vx);
      this.btn("+", 1, dx + 68, by, 18, 18, () -> {
         this.qty = num(this.qty) + 1L + "";
         this.rebuild();
      });
      int[] qs = new int[]{1, 16, 64};

      for (int i = 0; i < 3; i++) {
         int v = qs[i];
         this.btn("x" + v, 1, dx + i * 42, by + 22, 40, 16, () -> {
            this.qty = v + "";
            this.rebuild();
         });
      }

      this.btn(() -> {
         String[] it = this.item(this.sel);
         String lk = it == null ? null : this.lockOf(it);
         return lk != null ? "Verrouillé · " + lk : "Acheter " + (it == null ? "" : this.snap.fmt(Math.max(1L, num(this.qty)) * Snap.n(it[BUY])));
      }, 0, dx, by + 42, dw, 20, () -> this.send("buy", this.sel, Math.max(1L, num(this.qty)), 0L)).when(() -> {
         String[] it = this.item(this.sel);
         return it != null && this.lockOf(it) == null;
      });
      this.btn(() -> {
         String[] it = this.item(this.sel);
         return "Vendre +" + (it == null ? "" : this.snap.fmt(Math.max(1L, num(this.qty)) * Snap.n(it[SELL])));
      }, 1, dx, by + 64, dw, 20, () -> this.send("sell", this.sel, Math.max(1L, num(this.qty)), 0L));
      this.btn("Voir la courbe", 1, dx, by + 86, dw, 14, () -> {
         this.msub = 1;
         this.graph = "price:" + this.sel;
         this.send("refresh", "", 0L, 0L);
         this.rebuild();
      });
   }

   private void graphWidgets(String[][] series, boolean items) {
      int n = series.length;
      int w = this.cw / n;
      int y0 = this.cy + 22;

      for (int i = 0; i < n; i++) {
         String key = series[i][1];
         String pre = key.contains(":") ? key.substring(0, key.indexOf(58) + 1) : key;
         this.btn(series[i][0], 5, this.cx + i * w, y0, w - 3, 18, () -> {
            this.graph = key;
            this.send("refresh", "", 0L, 0L);
         }).selected(() -> this.graph.equals(key) || key.contains(":") && this.graph.startsWith(pre));
      }

      for (int ix = 0; ix < 3; ix++) {
         int p = ix;
         this.btn(PERIODS[ix], 5, this.cx + ix * 60, y0 + 22, 57, 16, () -> {
            this.period = p;
            this.send("refresh", "", 0L, 0L);
         }).selected(() -> this.period == p);
      }

      if (items) {
         this.btn("◀", 1, this.cx + this.cw - 44, y0 + 22, 20, 16, () -> this.cycleItem(-1));
         this.btn("▶", 1, this.cx + this.cw - 22, y0 + 22, 20, 16, () -> this.cycleItem(1));
      }
   }

   private void cycleItem(int d) {
      for (int i = 0; i < this.snap.items.size(); i++) {
         if (this.snap.items.get(i)[1].equals(this.sel)) {
            String id = this.snap.items.get(Math.floorMod(i + d, this.snap.items.size()))[1];
            this.sel = id;
            if (this.graph.startsWith("price:")) {
               this.graph = "price:" + id;
            } else if (this.graph.startsWith("stock:")) {
               this.graph = "stock:" + id;
            }
            break;
         }
      }

      this.send("refresh", "", 0L, 0L);
   }

   // ------------------------------------------------------------------ banque

   private static final String[] BSUB3 = {"Compte", "Prêts", "Économie"};
   private static final int[] BSUB3_TO = {1, 3, 0};

   private void pickBank(int k) {
      this.bsub = k;
      this.graph = k == 0 ? "index" : this.graph;
      this.send("refresh", "", 0L, 0L);
      this.rebuild();
   }

   private void bankTabWidgets() {
      int mainW = this.cw * 6 / 10;
      int pw = mainW / BSUB3.length;
      int grp = this.bsub == 1 || this.bsub == 2 ? 0 : this.bsub == 0 ? 2 : 1;
      for (int i = 0; i < BSUB3.length; i++) {
         int k = i;
         this.btn(BSUB3[i], 5, this.cx + i * pw, this.cy, pw - 3, 18, () -> this.pickBank(BSUB3_TO[k])).selected(() -> grp == k);
      }
      int[][] links = grp == 0 ? new int[][]{{1}, {2}} : grp == 1 ? new int[][]{{3}, {5}, {4}} : new int[0][];
      String[] linkNames = grp == 0 ? new String[]{"Solde", "Virement"} : new String[]{"Prêts", "Assurance", "Faillite"};
      if (links.length > 0) {
         int remW = this.cw - mainW - 8;
         int lw = remW / links.length;
         for (int i = 0; i < links.length; i++) {
            int target = links[i][0];
            this.btn(linkNames[i], 1, this.cx + mainW + 8 + i * lw, this.cy, lw - 3, 18, () -> this.pickBank(target)).selected(() -> this.bsub == target);
         }
      }
      switch (this.bsub) {
         case 0 -> {
            String[][] s = this.snap.admin
               ? new String[][]{{"Prix", "index"}, {"Cours", "rate"}, {"Monnaie", "supply"}, {"Prêts", "loans"}, {"Réserves", "reserves"}}
               : new String[][]{{"Prix", "index"}, {"Cours", "rate"}, {"Monnaie", "supply"}, {"Prêts", "loans"}};
            this.graphWidgets(s, false);
         }
         case 1 -> this.accountWidgets();
         case 2 -> this.payWidgets();
         case 3 -> this.loanWidgets();
         case 4 -> this.bankruptWidgets();
         case 5 -> this.insuranceWidgets();
         default -> this.bankruptWidgets();
      }
   }

   private static final Map<String, net.minecraft.world.item.Item> JOB_ICONS = Map.of(
      "miner", Items.IRON_PICKAXE, "lumber", Items.IRON_AXE, "farmer", Items.IRON_HOE, "hunter", Items.IRON_SWORD, "crafter", Items.CRAFTING_TABLE,
      "explorer", Items.COMPASS
   );

   private int jobLevelOf(String id) {
      for (String[] j : this.snap.jobs) {
         if (j[1].equals(id)) {
            return (int)Snap.n(j[3]);
         }
      }

      return 0;
   }

   private String jobNameOf(String id) {
      for (String[] j : this.snap.jobs) {
         if (j[1].equals(id)) {
            return j[2];
         }
      }

      return id;
   }

   /** Texte du verrou si l'objet est bloqué pour ce joueur, sinon null. */
   private String lockOf(String[] it) {
      if (it.length > 9 && !it[8].isEmpty()) {
         long need = Snap.n(it[9]);
         if (need > this.jobLevelOf(it[8])) {
            return jobNameOf(it[8]) + " niv. " + need;
         }
      }

      return null;
   }

   private static String rank(long lvl) {
      return emero.Levels.title((int)lvl);
   }

   private void levelWidgets() {
      int w = (this.cw - 8) / 3;
      int i = 0;

      for (String[] j : this.snap.jobs) {
         String id = j[1];
         int x = this.cx + i % 3 * (w + 4);
         int y = this.cy + 66 + i / 3 * 44;
         this.btn("", 4, x, y, w, 40, () -> {
            this.selJob = id;
            this.rebuild();
         }).selected(() -> id.equals(this.selJob));
         i++;
      }
   }

   /** Écran de verrouillage commun : renvoie vrai si le compte est utilisable. */
   private boolean gate(int y) {
      return this.gate(this.cx, y, this.cw);
   }

   private boolean gate(int gx, int y, int gw) {
      Snap s = this.snap;
      if (!s.inTerminal) {
         return false;
      }

      if (!s.hasPass) {
         this.secret(gx, y + 30, (gw - 6) / 2, this.pass, "mot de passe", v -> this.pass = v);
         this.secret(gx + (gw - 6) / 2 + 6, y + 30, (gw - 6) / 2, this.pass2, "confirmer", v -> this.pass2 = v);
         this.btn("Créer mon mot de passe", 0, gx, y + 54, Math.min(180, gw), 20, this::createPassword);
         return false;
      }

      if (!s.unlocked) {
         this.secret(gx, y + 30, gw - 106, this.pass, "mot de passe", v -> this.pass = v);
         this.btn("Déverrouiller", 0, gx + gw - 100, y + 29, 100, 20, () -> {
            this.send("unlock", "", 0L, 0L, this.pass, "");
            this.pass = "";
            this.rebuild();
         }).when(() -> this.snap.lockSec == 0L && !this.pass.isEmpty());
         return false;
      }

      return true;
   }

   private void createPassword() {
      if (this.pass.length() < this.snap.passMin) {
         this.setToast("✖ Mot de passe trop court : " + this.snap.passMin + " caractères minimum.");
      } else if (!this.pass.equals(this.pass2)) {
         this.setToast("✖ Les deux mots de passe diffèrent.");
      } else {
         this.send("setpass", "", 0L, 0L, "", this.pass);
         this.pass = "";
         this.pass2 = "";
      }
   }

   /** Version compacte du verrouillage (onglet Propriété) : renvoie vrai si le compte est utilisable. */
   private boolean gateMini(int x, int y, int w) {
      Snap s = this.snap;
      if (s.unlocked) {
         return true;
      }

      if (!s.inTerminal) {
         return false;
      }

      if (!s.hasPass) {
         int bw = (w - 4) / 2;
         this.secret(x, y + 12, bw, this.pass, "mot de passe", v -> this.pass = v);
         this.secret(x + bw + 4, y + 12, bw, this.pass2, "confirmer", v -> this.pass2 = v);
         this.btn("Créer le mot de passe", 0, x, y + 32, w, 16, this::createPassword);
      } else {
         this.secret(x, y + 12, w - 84, this.pass, "mot de passe", v -> this.pass = v);
         this.btn("Déverrouiller", 0, x + w - 80, y + 12, 80, 18, () -> {
            this.send("unlock", "", 0L, 0L, this.pass, "");
            this.pass = "";
            this.rebuild();
         }).when(() -> this.snap.lockSec == 0L && !this.pass.isEmpty());
      }

      return false;
   }

   private void gateMiniText(GuiGraphicsExtractor g, int x, int y, int w) {
      Snap s = this.snap;
      if (!s.inTerminal) {
         this.t(g, this.fit("Terminal bancaire requis pour cette opération.", w), x, y, ORANGE);
         this.t(g, this.fit("Ouvrez un terminal (bloc) à moins de 8 blocs.", w), x, y + 11, MUTED);
      } else if (!s.hasPass) {
         this.t(g, this.fit("Créez votre mot de passe (" + s.passMin + " car. min.) :", w), x, y, TEXT);
      } else if (!s.unlocked) {
         this.t(g, this.fit(s.lockSec > 0L ? "Trop d'essais : réessayez dans " + s.lockSec + " s" : "Compte verrouillé · essais restants : " + s.attemptsLeft, w), x, y, s.lockSec > 0L ? RED : TEXT);
      }
   }

   private void accountWidgets() {
      int y = this.cy + 24;
      if (!this.gate(y)) {
         return;
      }

      int w = (this.cw - 8) / 3;
      int[] q = new int[]{1, 10, 64};

      for (int i = 0; i < 3; i++) {
         int v = q[i];
         this.btn("Déposer " + v, 1, this.cx + i * (w + 4), y + 50, w, 20, () -> this.send("deposit", "", v, 0L)).when(() -> this.emeraldsInInventory() >= v && (!this.snap.minedOnly || this.snap.minedAvailable >= v));
         this.btn("Retirer " + v, 1, this.cx + i * (w + 4), y + 74, w, 20, () -> this.send("withdraw", "", v, 0L)).when(() -> this.snap.balance > 0L);
      }

      this.secret(this.cx, y + 126, 90, this.oldPass, "ancien", v -> this.oldPass = v);
      this.secret(this.cx + 94, y + 126, 90, this.pass, "nouveau", v -> this.pass = v);
      this.btn("Changer", 1, this.cx + 188, y + 125, 70, 20, () -> {
         this.send("setpass", "", 0L, 0L, this.oldPass, this.pass);
         this.oldPass = "";
         this.pass = "";
      }).when(() -> this.pass.length() >= this.snap.passMin);
      this.btn("Verrouiller", 1, this.cx + this.cw - 80, y + 125, 78, 20, () -> this.send("lock", "", 0L, 0L));
   }

   private void payWidgets() {
      int rows = 3;
      int max = Math.max(0, this.snap.players.size() - rows);
      this.playerScroll = clamp(this.playerScroll, 0, max);
      int y0 = this.cy + 40;

      for (int r = 0; r < rows && this.playerScroll + r < this.snap.players.size(); r++) {
         String nm = this.snap.players.get(this.playerScroll + r)[1];
         this.btn("", 3, this.cx, y0 + r * 22, this.cw, 21, () -> {
            this.selPlayer = nm;
            this.rebuild();
         }).selected(() -> nm.equals(this.selPlayer));
      }

      int y = y0 + rows * 22 + 6;
      this.box(this.cx, y, 90, this.amt, "montant", v -> this.amt = v);
      int[] q = new int[]{10, 100, 1000};

      for (int i = 0; i < 3; i++) {
         int add = q[i];
         this.btn("+" + add, 1, this.cx + 96 + i * 44, y, 42, 18, () -> {
            this.amt = emero.Money.number(cents(this.amt) + add * 100L).replace(" ", "");
            this.rebuild();
         });
      }

      this.btn("Tout", 1, this.cx + 96 + 132, y, 42, 18, () -> {
         this.amt = (this.term() ? this.snap.balance : Math.min(this.snap.balance, this.snap.mobileLeft)) + "";
         this.rebuild();
      });
      this.btn(() -> this.selPlayer.isEmpty() ? "Choisissez un destinataire" : "Envoyer " + this.snap.fmt(cents(this.amt)) + " à " + this.selPlayer, 0, this.cx,
         y + 24, this.cw, 22, () -> this.send("pay", this.selPlayer, cents(this.amt), 0L))
         .when(() -> !this.selPlayer.isEmpty() && cents(this.amt) > 0L && cents(this.amt) <= this.snap.balance
            && (this.term() || cents(this.amt) <= this.snap.mobileLeft));
   }

   private void loanWidgets() {
      int y = this.cy + 24;
      if (!this.gate(y)) {
         return;
      }

      int w = (this.cw - 16) / 5;
      long[] q = new long[]{500L, 1000L, 2500L, 5000L};

      for (int i = 0; i < 4; i++) {
         long v = q[i];
         this.btn(emero.Money.number(v), 1, this.cx + i * (w + 4), y, w, 18, () -> {
            this.amt = emero.Money.number(v).replace(" ", "");
            this.rebuild();
         });
      }

      this.btn("Max", 1, this.cx + 4 * (w + 4), y, w, 18, () -> {
         this.amt = this.snap.capacity + "";
         this.rebuild();
      });
      this.box(this.cx, y + 24, 80, this.amt, "montant", v -> this.amt = v);
      this.btn("-", 1, this.cx + 150, y + 24, 18, 18, () -> {
         this.inst = clamp(this.inst - 1, 1, this.snap.maxInst);
         this.rebuild();
      });
      this.btn("+", 1, this.cx + 192, y + 24, 18, 18, () -> {
         this.inst = clamp(this.inst + 1, 1, this.snap.maxInst);
         this.rebuild();
      });
      this.btn(() -> "Emprunter " + this.snap.fmt(cents(this.amt)), 0, this.cx + 216, y + 24, this.cw - 216, 18, () -> this.send("loan", "", cents(this.amt), this.inst))
         .when(() -> cents(this.amt) > 0L && cents(this.amt) <= this.snap.capacity);
      int ly = y + 74;
      int shown = 0;

      for (String[] l : this.snap.loans) {
         if (shown >= 3) {
            break;
         }

         long id = Snap.n(l[1]);
         long owed = Snap.n(l[4]);
         if (!l[2].equals("PAID")) {
            this.btn("Rembourser", 1, this.cx + this.cw - 80, ly + 1, 78, 20, () -> this.send("repay", "", id, Math.min(owed, this.snap.balance)))
               .when(() -> this.snap.balance > 0L);
         }

         ly += 26;
         shown++;
      }
   }

   private void bankruptWidgets() {
      int y = this.cy + 24;
      if (!this.gate(y)) {
         return;
      }

      this.btn("Déclarer ma faillite personnelle", 1, this.cx, y + 100, this.cw, 22, () -> this.send("bankrupt", "", 0L, 0L)).when(() -> !this.snap.bankrupt);
   }

   private void insuranceWidgets() {
      int y = this.cy + 28;
      if (!this.snap.insuranceEnabled) return;
      int gap = 8;
      int cardW = (this.cw - gap * 2) / 3;
      String[] names = {"STANDARD", "PLUS", "PREMIUM"};
      String[] desc = {"Le socle de protection", "Un filet de sécurité renforcé", "La couverture maximale"};
      int[] cols = {BLUE, ACC, GOLD};
      for (int i = 1; i <= 3; i++) {
         int plan = i;
         int x = this.cx + (i - 1) * (cardW + gap);
         this.btn(() -> this.snap.insurancePlan == plan ? "Formule active" : "Souscrire", this.snap.insurancePlan == plan ? 0 : 1,
            x + 8, y + 166, cardW - 16, 22, () -> this.send("insure", "", plan, 0L))
            .when(() -> this.snap.insurancePlan != plan);
      }
      this.btn("Résilier l'assurance", 6, this.cx, y + 256, Math.min(190, this.cw), 20,
         () -> this.send("insure", "", 0L, 0L)).when(() -> this.snap.insurancePlan > 0);
   }

   private String[] company(long id) {
      for (String[] c : this.snap.companies) if (Snap.n(c[1]) == id) return c;
      return null;
   }

   private String[] selectedCompany() {
      String[] c = this.company(this.selectedCompanyId);
      if (c == null && !this.snap.companies.isEmpty()) {
         // À l'ouverture, privilégier une entreprise que le joueur possède ou dans laquelle il travaille.
         for (String[] row : this.snap.companies) {
            if (row.length > 13 && ("1".equals(row[12]) || "1".equals(row[13]))) {
               c = row;
               break;
            }
         }
         if (c == null) c = this.snap.companies.get(0);
         this.selectedCompanyId = Snap.n(c[1]);
      }
      return c;
   }

   private List<String[]> employees(long companyId) {
      List<String[]> out = new ArrayList<>();
      for (String[] e : this.snap.companyEmployees) if (Snap.n(e[1]) == companyId) out.add(e);
      return out;
   }

   private void companyWidgets() {
      this.subTabs(CSUB, this.csub, k -> {
         this.csub = k;
         this.send("refresh", "", 0L, 0L);
         this.rebuild();
      });
      if (!this.snap.companiesEnabled) return;
      int y = this.cy + 25;
      if (this.csub == 0) {
         this.box(this.cx, y, Math.max(100, this.cw - 150), this.companyName, "Nom de votre entreprise", v -> this.companyName = v);
         this.btn(() -> "Créer · " + this.snap.fmt(this.snap.companyCreateFee), 0, this.cx + this.cw - 144, y, 144, 18,
            () -> this.send("company", "create", 0L, 0L, this.companyName, "")).when(() -> this.companyName.trim().length() >= 3 && this.companyName.trim().length() <= 24);
         int leftW = Math.min(238, Math.max(170, this.cw / 3));
         int rows = 7;
         this.companyScroll = clamp(this.companyScroll, 0, Math.max(0, this.snap.companies.size() - rows));
         for (int r = 0; r < rows && this.companyScroll + r < this.snap.companies.size(); r++) {
            String[] c = this.snap.companies.get(this.companyScroll + r);
            long id = Snap.n(c[1]);
            this.btn("", 3, this.cx, this.cy + 52 + 25 + r * 27, leftW, 25, () -> {
               this.selectedCompanyId = id;
               this.rebuild();
            }).selected(() -> this.selectedCompanyId == id);
         }
         String[] c = this.selectedCompany();
         if (c != null) {
            int rx = this.cx + leftW + 12;
            int rw = this.cw - leftW - 12;
            this.box(rx, y + 214, Math.max(70, rw / 2 - 4), this.companyAmount, "Montant", v -> this.companyAmount = v);
            this.btn("Déposer", 0, rx + rw / 2 + 2, y + 214, rw / 2 - 2, 18,
               () -> this.send("company", "deposit:" + c[1], cents(this.companyAmount), 0L))
               .when(() -> c[12].equals("1") && cents(this.companyAmount) > 0L && cents(this.companyAmount) <= this.snap.balance);
            this.btn("Retirer", 1, rx, y + 236, rw, 18,
               () -> this.send("company", "withdraw:" + c[1], cents(this.companyAmount), 0L))
               .when(() -> c[12].equals("1") && cents(this.companyAmount) > 0L && cents(this.companyAmount) <= Snap.n(c[4]));
            this.box(rx, y + 260, Math.max(55, rw / 3 - 4), this.companyShares, "Parts", v -> this.companyShares = v);
            this.box(rx + rw / 3, y + 260, Math.max(55, rw / 3 - 4), this.companySharePrice, "Prix/part", v -> this.companySharePrice = v);
            this.btn("Mettre en vente", 1, rx + 2 * rw / 3, y + 260, rw / 3 - 2, 18,
               () -> this.send("company", "offer:" + c[1], num(this.companyShares), cents(this.companySharePrice)))
               .when(() -> c[12].equals("1") && num(this.companyShares) > 0L && num(this.companyShares) <= Snap.n(c[11]) - 1000L && cents(this.companySharePrice) > 0L);
            this.btn("Distribuer des dividendes", 1, rx, y + 284, rw, 18,
               () -> this.send("company", "dividends:" + c[1], cents(this.companyAmount), 0L))
               .when(() -> c[12].equals("1") && cents(this.companyAmount) > 0L && cents(this.companyAmount) <= Snap.n(c[4]));
            this.box(rx, y + 308, Math.max(90, rw - 112), this.companyItem, "minecraft:diamond", v -> this.companyItem = v);
            this.box(rx + rw - 106, y + 308, 42, this.companyItemQty, "Qté", v -> this.companyItemQty = v);
            this.btn("Vendre à la société", 1, rx, y + 332, rw, 18,
               () -> this.send("company", "sell:" + c[1], Math.max(1L, num(this.companyItemQty)), 0L, this.companyItem, "")).when(() -> c[13].equals("1") && !this.companyItem.isBlank() && num(this.companyItemQty) > 0L);
         }
      } else if (this.csub == 1) {
         String[] currentlySelected = this.company(this.selectedCompanyId);
         if (currentlySelected == null || Snap.n(currentlySelected[6]) <= 0L || Snap.n(currentlySelected[7]) <= 0L || currentlySelected[12].equals("1")) {
            for (String[] offer : this.snap.companies) {
               if (Snap.n(offer[6]) > 0L && Snap.n(offer[7]) > 0L && !offer[12].equals("1")) {
                  this.selectedCompanyId = Snap.n(offer[1]);
                  break;
               }
            }
         }
         int leftW = Math.min(320, Math.max(210, this.cw / 2));
         int rows = 9;
         int shown = 0;
         for (String[] c : this.snap.companies) {
            if (Snap.n(c[6]) <= 0L || Snap.n(c[7]) <= 0L || c[12].equals("1")) continue;
            if (shown >= rows) break;
            long id = Snap.n(c[1]);
            int yy = this.cy + 27 + 24 + shown * 34;
            this.btn("", 3, this.cx, yy, leftW, 31, () -> {
               this.selectedCompanyId = id;
               this.rebuild();
            }).selected(() -> this.selectedCompanyId == id);
            shown++;
         }
         String[] c = this.company(this.selectedCompanyId);
         if (c != null && Snap.n(c[6]) > 0L && Snap.n(c[7]) > 0L) {
            int rx = this.cx + leftW + 14;
            int rw = this.cw - leftW - 14;
            this.box(rx, y + 185, 90, this.companyShares, "Parts", v -> this.companyShares = v);
            this.btn("Investir", 0, rx + 98, y + 185, rw - 98, 20,
               () -> this.send("company", "invest:" + c[1], num(this.companyShares), 0L))
               .when(() -> num(this.companyShares) > 0L && num(this.companyShares) <= Snap.n(c[6])
                  && Snap.n(c[7]) > 0L && num(this.companyShares) <= this.snap.balance / Snap.n(c[7]));
         }
      } else {
         int leftW = Math.min(238, Math.max(170, this.cw / 3));
         for (int r = 0; r < Math.min(7, this.snap.companies.size()); r++) {
            String[] c = this.snap.companies.get(r);
            long id = Snap.n(c[1]);
            this.btn("", 3, this.cx, this.cy + 27 + 24 + r * 30, leftW, 28, () -> {
               this.selectedCompanyId = id;
               this.employeeScroll = 0;
               this.rebuild();
            }).selected(() -> this.selectedCompanyId == id);
         }
         String[] c = this.selectedCompany();
         if (c != null && c[12].equals("1")) {
            int rx = this.cx + leftW + 12;
            int rw = this.cw - leftW - 12;
            this.box(rx, y + 125, rw / 2 - 4, this.employeeName, "Pseudo du joueur", v -> this.employeeName = v);
            this.box(rx + rw / 2 + 4, y + 125, rw / 2 - 4, this.employeeWage, "Salaire", v -> this.employeeWage = v);
            this.btn("Embaucher", 0, rx, y + 149, rw, 20,
               () -> this.send("company", "hire:" + c[1], cents(this.employeeWage), 0L, this.employeeName, ""))
               .when(() -> !this.employeeName.isBlank() && cents(this.employeeWage) > 0L);
            List<String[]> staff = this.employees(Snap.n(c[1]));
            this.employeeScroll = clamp(this.employeeScroll, 0, Math.max(0, staff.size() - 7));
            for (int r = 0; r < 7 && this.employeeScroll + r < staff.size(); r++) {
               String[] e = staff.get(this.employeeScroll + r);
               String name = e[3];
               this.btn("", 3, this.cx, this.cy + 27 + 24 + r * 30, leftW, 28, () -> {
                  this.selectedEmployee = name;
                  this.employeeName = name;
                  this.employeeWage = e[4];
                  this.rebuild();
               }).selected(() -> name.equals(this.selectedEmployee));
            }
            this.btn("Modifier le salaire", 1, rx, y + 246, rw / 2 - 3, 20,
               () -> this.send("company", "salary:" + c[1], cents(this.employeeWage), 0L, this.employeeName, ""))
               .when(() -> !this.employeeName.isBlank() && cents(this.employeeWage) > 0L);
            this.btn("Licencier", 6, rx + rw / 2 + 3, y + 246, rw / 2 - 3, 20,
               () -> this.send("company", "fire:" + c[1], 0L, 0L, this.employeeName, ""))
               .when(() -> !this.employeeName.isBlank());
         }
      }
   }

   // ------------------------------------------------------------------ propriété

   private String cellKey(int dx, int dz) {
      return this.snap.dim + "|" + (this.snap.pcx + dx) + "|" + (this.snap.pcz + dz);
   }

   private int selDx() {
      for (int dz = -4; dz <= 4; dz++) {
         for (int dx = -4; dx <= 4; dx++) {
            if (this.cellKey(dx, dz).equals(this.selChunk)) {
               return dx;
            }
         }
      }

      return Integer.MIN_VALUE;
   }

   private char cell(int dx, int dz) {
      int i = (dz + 4) * 9 + dx + 4;
      return i >= 0 && i < this.snap.grid.length() ? this.snap.grid.charAt(i) : '.';
   }

   private char selCell() {
      for (int dz = -4; dz <= 4; dz++) {
         for (int dx = -4; dx <= 4; dx++) {
            if (this.cellKey(dx, dz).equals(this.selChunk)) {
               return this.cell(dx, dz);
            }
         }
      }

      return '?';
   }

   private void landWidgets() {
      if (this.selDx() == Integer.MIN_VALUE) {
         this.selChunk = this.cellKey(0, 0);
      }

      int gx = this.cx;
      int gy = this.cy + 14;

      for (int dz = -4; dz <= 4; dz++) {
         for (int dx = -4; dx <= 4; dx++) {
            String key = this.cellKey(dx, dz);
            this.btn("", 3, gx + (dx + 4) * 12, gy + (dz + 4) * 12, 12, 12, () -> {
               this.selChunk = key;
               this.rebuild();
            });
         }
      }

      this.btn("Payer mes arriérés", 1, this.cx, this.cy + 188, 108, 16, () -> this.send("paytax", "", 0L, 0L)).when(() -> this.snap.arrears > 0L && this.term());
      int rx = this.cx + 116;
      int rw = this.cw - 116;
      char c = this.selCell();
      if (c == '.') {
         if (this.gateMini(rx, this.cy + 56, rw)) {
            this.btn(() -> this.snap.level < this.snap.landReq ? "Niveau " + this.snap.landReq + " requis" : "Acheter " + this.snap.fmt(this.snap.landPrice), 0, rx, this.cy + 56, rw, 20,
               () -> this.send("landbuy", this.selChunk, 0L, 0L)).when(() -> this.snap.level >= this.snap.landReq);
         }
      } else if (c == 'M') {
         if (this.gateMini(rx, this.cy + 38, rw)) {
            this.btn("Revendre " + this.snap.fmt(this.snap.sellBack), 1, rx, this.cy + 56, rw / 2 - 2, 20, () -> this.send("landsell", this.selChunk, 0L, 0L));
            this.btn("Abandonner", 1, rx + rw / 2 + 2, this.cy + 56, rw / 2 - 2, 20, () -> this.send("landabandon", this.selChunk, 0L, 0L));
         }

         String[] cl = this.snap.claim(this.selChunk);
         if (cl != null) {
            int pub = (int)Snap.n(cl[2]);
            int fr = (int)Snap.n(cl[3]);
            String all = this.scopeAll ? "ALL" : "";
            int cwid = rw / 5;

            for (int i = 0; i < 5; i++) {
               int bit = 1 << i;
               this.btn(FLAGS[i], 5, rx + i * cwid, this.cy + 98, cwid - 2, 16, () -> this.send("rules", this.selChunk, 0L, pub ^ bit, all, "")).selected(() -> (pub & bit) != 0);
               this.btn(FLAGS[i], 5, rx + i * cwid, this.cy + 128, cwid - 2, 16, () -> this.send("rules", this.selChunk, 1L, fr ^ bit, all, "")).selected(() -> (fr & bit) != 0);
            }

            boolean expl = cl[4].equals("1");
            this.btn(expl ? "Explosions : OUI" : "Explosions : non", 5, rx, this.cy + 150, rw / 2 - 2, 16, () -> this.send("expl", this.selChunk, expl ? 0L : 1L, 0L, all, "")).selected(() -> expl);
            this.btn(this.scopeAll ? "Portée : tous mes chunks" : "Portée : ce chunk", 5, rx + rw / 2 + 2, this.cy + 150, rw / 2 - 2, 16, () -> {
               this.scopeAll = !this.scopeAll;
               this.rebuild();
            }).selected(() -> this.scopeAll);
            this.box(rx, this.cy + 172, 90, this.friend, "ami", v -> this.friend = v);
            this.btn("Ajouter", 1, rx + 94, this.cy + 172, 58, 18, () -> this.send("trust", this.selChunk, 1L, 0L, this.friend, all)).when(() -> !this.friend.isEmpty());
            this.btn("Retirer", 1, rx + 156, this.cy + 172, 58, 18, () -> this.send("trust", this.selChunk, 0L, 0L, this.friend, all)).when(() -> !this.friend.isEmpty());
         }
      }
   }

   private void adminWidgets() {
      this.subTabs(ASUB, this.asub, k -> {
         this.asub = k;
         this.rebuild();
      });
      int w = (this.cw - 6) / 2;
      if (this.asub == 0) {
         int y = this.cy + 128;
         this.btn("Actualiser les prix", 1, this.cx, y, w, 20, () -> this.send("admin", "prices", 0L, 0L));
         this.btn("Traiter les échéances", 1, this.cx + w + 6, y, w, 20, () -> this.send("admin", "loans", 0L, 0L));
         this.btn("Prélever les taxes", 1, this.cx, y + 24, w, 20, () -> this.send("admin", "taxes", 0L, 0L));
         this.btn("Recalculer l'état banque", 1, this.cx + w + 6, y + 24, w, 20, () -> this.send("admin", "state", 0L, 0L));
         this.btn("Sauvegarder", 0, this.cx, y + 48, w, 20, () -> this.send("admin", "save", 0L, 0L));
         this.btn("Copie de secours", 1, this.cx + w + 6, y + 48, w, 20, () -> this.send("admin", "backup", 0L, 0L));
         return;
      }

      int rows = 3;
      this.playerScroll = clamp(this.playerScroll, 0, Math.max(0, this.snap.players.size() - rows));
      int y0 = this.cy + 38;

      for (int r = 0; r < rows && this.playerScroll + r < this.snap.players.size(); r++) {
         String nm = this.snap.players.get(this.playerScroll + r)[1];
         this.btn("", 3, this.cx, y0 + r * 22, this.cw, 21, () -> {
            this.selPlayer = nm;
            this.rebuild();
         }).selected(() -> nm.equals(this.selPlayer));
      }

      int by = y0 + rows * 22 + 6;
      this.btn(() -> !this.selPlayer.isEmpty() && this.selPlayer.equals(this.confirmTarget) && System.currentTimeMillis() < this.confirmUntil
            ? "Confirmer la faillite de " + this.selPlayer + " ?"
            : "Imposer la faillite", 6, this.cx, by, w, 20, () -> {
         if (this.selPlayer.equals(this.confirmTarget) && System.currentTimeMillis() < this.confirmUntil) {
            this.confirmTarget = "";
            this.send("admin", "bankrupt:" + this.selPlayer, 0L, 0L);
         } else {
            this.confirmTarget = this.selPlayer;
            this.confirmUntil = System.currentTimeMillis() + 5000L;
         }
      }).when(() -> !this.selPlayer.isEmpty());
      this.btn("Lever la faillite", 1, this.cx + w + 6, by, w, 20, () -> this.send("admin", "pardon:" + this.selPlayer, 0L, 0L)).when(() -> !this.selPlayer.isEmpty());
      String[] names = {"Auto", "Stable", "Tension", "Crise"};
      String[] args = {"auto", "0", "1", "2"};
      int cw4 = this.cw / 4;

      for (int i = 0; i < 4; i++) {
         String arg = args[i];
         this.btn(names[i], 5, this.cx + i * cw4, by + 44, cw4 - 3, 16, () -> this.send("admin", "bankstate:" + arg, 0L, 0L));
      }
   }

   public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
      int d = scrollY > 0.0 ? -1 : 1;
      if (this.tab == 6 && this.asub == 1) {
         this.playerScroll += d;
         this.rebuild();
         return true;
      } else if (this.tab == 3 && this.csub == 0) {
         this.companyScroll += d;
         this.rebuild();
         return true;
      } else if (this.tab == 3 && this.csub == 2) {
         this.employeeScroll += d;
         this.rebuild();
         return true;
      } else if (this.tab == 1 && this.msub == 0) {
         this.marketScroll += d;
         this.rebuild();
         return true;
      } else if (this.tab == 2 && this.bsub == 2) {
         this.playerScroll += d;
         this.rebuild();
         return true;
      } else {
         return super.mouseScrolled(x, y, scrollX, scrollY);
      }
   }

   private static long cents(String v) {
      return emero.Money.parseOrZero(v);
   }

   private static long safeProduct(long a, long b) {
      try {
         return Math.multiplyExact(a, b);
      } catch (ArithmeticException ex) {
         return Long.MAX_VALUE;
      }
   }

   private static long num(String v) {
      try {
         return Long.parseLong(v.trim().replace(" ", ""));
      } catch (NumberFormatException var2) {
         return 0L;
      }
   }

   private static int clamp(int v, int lo, int hi) {
      return Math.max(lo, Math.min(hi, v));
   }


   private EmeroScreen.Btn btn(Supplier<String> label, int style, int x, int y, int w, int h, Runnable r) {
      EmeroScreen.Btn b = new EmeroScreen.Btn();
      b.label = label;
      b.style = style;
      b.x = x;
      b.y = y;
      b.bw = w;
      b.bh = h;
      b.w = Button.builder(Component.literal(""), x0 -> r.run()).pos(x, y).size(w, h).build();
      b.w.setAlpha(0.0F); // Le widget ne fournit que la zone de clic : le rendu est dessiné par Émero.
      this.addRenderableWidget(b.w);
      this.btns.add(b);
      return b;
   }

   private EmeroScreen.Btn btn(String label, int style, int x, int y, int w, int h, Runnable r) {
      return this.btn(() -> label, style, x, y, w, h, r);
   }


   private EditBox box(int x, int y, int w, String init, String hint, Consumer<String> onChange) {
      EditBox e = new EditBox(this.font, x, y, w, 18, Component.literal(hint));
      e.setMaxLength(32);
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
         } catch (RuntimeException var2) {
            return new ItemStack(Items.BARRIER);
         }
      });
   }


   private long emeraldsInInventory() {
      LocalPlayer p = Minecraft.getInstance().player;
      if (p == null) {
         return 0L;
      } else {
         long n = 0L;
         Inventory inv = p.getInventory();

         for (int i = 0; i < Math.min(36, inv.getContainerSize()); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.is(Items.EMERALD) && s.getComponentsPatch().isEmpty()) {
               n += s.getCount();
            }
         }

         return n;
      }
   }


   private String[] item(String id) {
      for (String[] i : this.snap.items) {
         if (i[1].equals(id)) {
            return i;
         }
      }

      return null;
   }

   private String fit(String s, int maxW) {
      if (this.font.width(s) <= maxW) {
         return s;
      } else {
         while (s.length() > 1 && this.font.width(s + "…") > maxW) {
            s = s.substring(0, s.length() - 1);
         }

         return s + "…";
      }
   }

   private static String ago(long ms) {
      long m = Math.max(0L, ms) / 60000L;
      return m < 60L ? "il y a " + m + " min" : (m < 2880L ? "il y a " + m / 60L + " h" : "il y a " + m / 1440L + " j");
   }


   private List<String> cats() {
      List<String> c = new ArrayList<>();

      for (String[] i : this.snap.items) {
         if (!c.contains(i[3])) {
            c.add(i[3]);
         }
      }

      return c;
   }

   private List<String[]> filtered() {
      List<String> cats = this.cats();
      String cat = this.catIdx != 0 && this.catIdx <= cats.size() ? cats.get(this.catIdx - 1) : "";
      List<String[]> r = new ArrayList<>();

      for (String[] i : this.snap.items) {
         if ((cat.isEmpty() || i[3].equals(cat)) && i[2].toLowerCase().contains(this.search.toLowerCase().trim())) {
            r.add(i);
         }
      }
      Comparator<String[]> c = switch (this.sort) {
         case 1 -> Comparator.comparingLong(ix -> -Snap.n(ix[4]));
         case 2 -> Comparator.comparingLong(ix -> -Snap.n(ix[6]));
         case 3 -> Comparator.comparingLong(ix -> -Math.abs(Snap.n(ix[7])));
         default -> Comparator.comparing(ix -> ix[2]);
      };
      r.sort(c);
      return r;
   }

   private int marketRows() {
      return Math.max(3, (this.ch - 48) / 18);
   }

   private int listW() {
      return this.cw - 130;
   }


   private void t(GuiGraphicsExtractor g, String s, int x, int y, int c) {
      g.text(this.font, s, x, y, c);
   }

   private void tr(GuiGraphicsExtractor g, String s, int xr, int y, int c) {
      g.text(this.font, s, xr - this.font.width(s), y, c);
   }

   private void tb(GuiGraphicsExtractor g, String s, int x, int y, int c) {
      g.text(this.font, s, x, y, c);
   }

   private void rr(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) {
      g.fill(x + 1, y, x + w - 1, y + h, c);
      g.fill(x, y + 1, x + w, y + h - 1, c);
   }

   /** Rectangle arrondi avec bordure d'un pixel. */
   private void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int border) {
      this.rr(g, x, y, w, h, border);
      this.rr(g, x + 1, y + 1, w - 2, h - 2, fill);
   }

   private void card(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      this.rr(g, x, y, w, h, Fx.a(BORDER, 0.8));
      Fx.gradV(g, x + 1, y + 1, w - 2, h - 2, 0xFF17283D, 0xFF0F1A29);
      g.fill(x + 2, y + 1, x + w - 2, y + 2, EmeroHud.alpha(0xFFFFFFFF, 0.07));
      if (h > 14) g.fill(x + 1, y + 3, x + 3, y + h - 3, Fx.a(this.tabAccent(), 0.4));
   }

   /** Texte centré horizontalement dans [x, x+w]. */
   private void tc(GuiGraphicsExtractor g, String s, int x, int w, int y, int c) {
      g.text(this.font, s, x + (w - this.font.width(s)) / 2, y, c);
   }

   /** Ligne « libellé ........ valeur » alignée à gauche / à droite. */
   private void kv(GuiGraphicsExtractor g, String label, String value, int x, int y, int w, int vc) {
      this.t(g, label, x, y, MUTED);
      this.tr(g, this.fit(value, w - this.font.width(label) - 10), x + w, y, vc);
   }

   /** Titre de section : texte appuyé et filet fin. */
   private void head(GuiGraphicsExtractor g, String s, int x, int y, int w) {
      this.rr(g, x, y + 2, 4, 7, this.tabAccent());
      this.t(g, s.toUpperCase(java.util.Locale.ROOT), x + 9, y, TEXT);
      g.fill(x, y + 13, x + w, y + 14, 0xFF263F4E);
      g.fill(x, y + 13, x + Math.min(w, 34), y + 14, this.tabAccent());
   }

   private void ico(GuiGraphicsExtractor g, ItemStack s, int x, int y) {
      g.fakeItem(s, x, y);
   }

   private void drawBtn(GuiGraphicsExtractor g, EmeroScreen.Btn b, int mx, int my) {
      if (b.on != null) {
         b.w.active = b.on.getAsBoolean();
      }

      boolean act = b.w.active;
      boolean hot = act && mx >= b.x && mx < b.x + b.bw && my >= b.y && my < b.y + b.bh;
      boolean sel = b.sel != null && b.sel.getAsBoolean();
      boolean label = true;
      int fg = TEXT;
      switch (b.style) {
         case 0 -> {
            int ac = this.tabAccent();
            this.rr(g, b.x, b.y, b.bw, b.bh, !act ? BORDER : Fx.lighten(ac, hot ? 0.45 : 0.15));
            if (act) Fx.gradV(g, b.x + 1, b.y + 1, b.bw - 2, b.bh - 2, Fx.lighten(ac, hot ? 0.35 : 0.18), Fx.darken(ac, hot ? 0.05 : 0.22));
            else Fx.gradV(g, b.x + 1, b.y + 1, b.bw - 2, b.bh - 2, 0xFF1A2634, 0xFF121B26);
            if (act && ClientPrefs.animations()) Fx.sheen(g, b.x + 1, b.y + 1, b.bw - 2, b.bh - 2, System.currentTimeMillis() + b.x * 11L, hot ? 900.0 : 3200.0, 1.0);
            if (act) g.fill(b.x + 3, b.y + 2, b.x + b.bw - 3, b.y + 3, EmeroHud.alpha(0xFFFFFFFF, hot ? 0.28 : 0.13));
            fg = act ? 0xFF07130F : DIM;
         }
         case 1 -> {
            this.rr(g, b.x, b.y, b.bw, b.bh, !act ? 0xFF111B23 : hot ? Fx.a(this.tabAccent(), 0.8) : 0xFF2A4157);
            Fx.gradV(g, b.x + 1, b.y + 1, b.bw - 2, b.bh - 2, !act ? 0xFF111B23 : hot ? 0xFF2C4560 : 0xFF1F3348, !act ? 0xFF0E161D : hot ? 0xFF1C3046 : 0xFF152433);
            fg = act ? TEXT : DIM;
         }
         case 2 -> {
            this.rr(g, b.x, b.y, b.bw, b.bh, hot ? CARD_HOT : CARD);
            label = false;
         }
         case 3 -> {
            if (sel) {
               this.rr(g, b.x, b.y, b.bw, b.bh, this.accentSoft());
               g.fill(b.x, b.y + 2, b.x + 2, b.y + b.bh - 2, this.tabAccent());
            } else if (hot) {
               this.rr(g, b.x, b.y, b.bw, b.bh, CARD_HOT);
            }

            label = false;
         }
         case 4 -> {
            if (sel) {
               this.rr(g, b.x, b.y, b.bw, b.bh, this.accentSoft());
            } else if (hot) {
               this.rr(g, b.x, b.y, b.bw, b.bh, 0xFF171B22);
            }

            label = false;
         }
         case 6 -> {
            this.panel(g, b.x, b.y, b.bw, b.bh, !act ? 0xFF2A1C1E : (hot ? 0xFFFF8585 : RED), !act ? 0xFF2A1C1E : 0xFFC94D4D);
            fg = act ? 0xFF2A0707 : DIM;
         }
         default -> {
            int ac = this.tabAccent();
            this.rr(g, b.x, b.y, b.bw, b.bh, sel ? this.accentSoft() : (hot ? CARD_HOT : CARD));
            fg = sel ? ac : (act ? MUTED : DIM);
         }
      }

      if (hot && b.style != 0 && b.style != 6) {
         g.fill(b.x + 3, b.y + b.bh - 2, b.x + b.bw - 3, b.y + b.bh - 1, EmeroHud.alpha(this.tabAccent(), 0.8));
      }
      if (label) {
         String s = this.fit(b.label.get(), b.bw - 8);
         g.text(this.font, s, b.x + (b.bw - this.font.width(s)) / 2, b.y + (b.bh - 8) / 2 + 1, fg);
      }
   }

   private void market(GuiGraphicsExtractor g) {
      List<String[]> l = this.filtered();
      int rows = this.marketRows();
      int lw = this.listW();

      for (int r = 0; r < rows && this.marketScroll + r < l.size(); r++) {
         String[] i = l.get(this.marketScroll + r);
         int y = this.cy + 24 + r * 18;
         boolean s = i[1].equals(this.sel);
         long c = Snap.n(i[7]);
         if (s) {
            this.rr(g, this.cx, y, lw - 6, 18, this.accentSoft());
            g.fill(this.cx, y + 2, this.cx + 2, y + 16, this.tabAccent());
         } else if (r % 2 == 0) {
            this.rr(g, this.cx, y, lw - 6, 18, 0xFF151A21);
         }

         this.ico(g, this.icon(i[1]), this.cx + 2, y + 1);
         String lock = this.lockOf(i);
         this.t(g, this.fit(i[2] + (lock != null ? "  ✖ " + lock : ""), lw - 110), this.cx + 22, y + 5, lock != null ? DIM : (s ? this.tabAccent() : TEXT));
         String arrow = c > 50L ? "▲ " : (c < -50L ? "▼ " : "");
         this.tr(g, arrow + emero.Money.number(Snap.n(i[4])) + " " + this.snap.symbol, this.cx + lw - 10, y + 5, c > 50L ? ORANGE : (c < -50L ? BLUE : MUTED));
      }

      if (l.size() > rows) {
         int th = rows * 18;
         int kh = Math.max(10, th * rows / l.size());
         int ky = this.cy + 24 + (th - kh) * this.marketScroll / Math.max(1, l.size() - rows);
         this.rr(g, this.cx + lw - 4, this.cy + 24, 3, th, 0xFF0E1116);
         this.rr(g, this.cx + lw - 4, ky, 3, kh, 0xFF3A4454);
      }

      if (l.isEmpty()) {
         this.t(g, "Aucun objet trouvé.", this.cx + 6, this.cy + 30, -7629657);
      } else if (l.size() > rows) {
         this.tr(
            g,
            this.marketScroll + 1 + "–" + Math.min(l.size(), this.marketScroll + rows) + " / " + l.size() + " · molette",
            this.cx + lw,
            this.cy + 24 + rows * 18 + 2,
            -10590600
         );
      }

      String[] it = this.item(this.sel);
      int dx = this.cx + lw + 6;
      this.card(g, dx, this.cy + 22, 124, 74);
      if (it != null) {
         long c = Snap.n(it[7]);
         this.ico(g, this.icon(it[1]), dx + 6, this.cy + 26);
         this.t(g, this.fit(it[2], 92), dx + 26, this.cy + 31, -1512204);
         this.t(g, "Achat  " + this.snap.fmt(Snap.n(it[4])), dx + 8, this.cy + 48, -12723068);
         this.t(g, "Vente  " + this.snap.fmt(Snap.n(it[5])), dx + 8, this.cy + 59, -22195);
         this.t(g, "Stock " + it[6], dx + 8, this.cy + 72, -7629657);
         if (this.lockOf(it) != null) {
            this.t(g, this.fit("Requis : " + this.lockOf(it), 112), dx + 8, this.cy + 83, RED);
         }
         this.tr(g, Snap.pct(c), dx + 118, this.cy + 72, c > 0L ? -22195 : (c < 0L ? -10768129 : -7629657));
      }

      this.t(g, "Quantité", dx + 4, this.cy + 86, -10590600);
   }


   private void chart(GuiGraphicsExtractor g, int mx, int my, long now) {
      int x = this.cx;
      int top = this.cy + 44;
      int gx = x + 44;
      int gw = this.cw - 48;
      int h = Math.max(50, this.ch - 44 - 34);
      this.t(g, this.snap.graphLabel1 + (this.snap.graphLabel2.isEmpty() ? "" : "  ·  " + this.snap.graphLabel2), x + 2, top, -1512204);
      String[] it = this.item(this.sel);
      if (it != null && this.tab == 1) {
         this.ico(g, this.icon(it[1]), this.cx + this.cw - 70 - 18, this.cy + 20);
         this.tr(g, this.fit(it[2], 90), this.cx + this.cw - 92, this.cy + 26, -7629657);
      }

      int y = top + 12;
      h -= 12;
      this.panel(g, gx, y, gw, h, 0xFF0E1116, BORDER);

      for (int k = 1; k < 4; k++) {
         g.fill(gx, y + h * k / 4, gx + gw, y + h * k / 4 + 1, -14538182);
      }

      List<long[]> a = this.snap.g1;
      List<long[]> b = this.snap.g2;
      if (a.size() < 2) {
         this.t(g, "Pas encore assez d'historique pour ce graphique.", gx + 10, y + h / 2 - 4, -7629657);
      } else {
         long min = Long.MAX_VALUE;
         long max = Long.MIN_VALUE;

         for (List<long[]> s : List.of(a, b)) {
            for (long[] p : s) {
               min = Math.min(min, p[1]);
               max = Math.max(max, p[1]);
            }
         }

         if (max == min) {
            max = min + 1L;
         }

         int n = a.size();
         int bw = Math.max(1, gw / n);
         int prevTop = -1;

         for (int i = 0; i < n; i++) {
            int bh = (int)((a.get(i)[1] - min) * (h - 4) / (max - min)) + 2;
            int bx = gx + i * gw / n;
            int ty = y + h - bh;
            g.fill(bx, ty, bx + bw, y + h, 1430117508);
            int lo = prevTop < 0 ? ty : Math.min(prevTop, ty);
            int hi = prevTop < 0 ? ty + 1 : Math.max(prevTop, ty) + 1;
            g.fill(bx, lo, bx + bw, hi + 1, -12723068);
            prevTop = ty;
         }

         int pb = -1;

         for (int i = 0; i < b.size(); i++) {
            int bh = (int)((b.get(i)[1] - min) * (h - 4) / (max - min)) + 2;
            int bx = gx + i * gw / b.size();
            int ty = y + h - bh;
            int lo = pb < 0 ? ty : Math.min(pb, ty);
            int hi = pb < 0 ? ty + 1 : Math.max(pb, ty) + 1;
            g.fill(bx, lo, bx + Math.max(1, gw / b.size()), hi + 1, -22195);
            pb = ty;
         }

         this.tr(g, max + "", gx - 4, y, -7629657);
         this.tr(g, min + "", gx - 4, y + h - 8, -7629657);
         long first = a.get(0)[1];
         long last = a.get(n - 1)[1];
         long chg = first == 0L ? 0L : (last - first) * 10000L / first;
         this.t(g, "Dernier " + last, x + 2, y + h + 6, -1512204);
         this.t(g, "Min " + min + "  Max " + max, x + 90, y + h + 6, -7629657);
         this.tr(
            g,
            (last - first >= 0L ? "+" : "") + (last - first) + "  (" + Snap.pct(chg) + ")",
            this.cx + this.cw - 2,
            y + h + 6,
            last >= first ? -12723068 : -38037
         );
         if (mx >= gx && mx < gx + gw && my >= y && my < y + h) {
            int i = Math.min(n - 1, (mx - gx) * n / gw);
            long[] p = a.get(i);
            int bx = gx + i * gw / n;
            g.fill(bx, y, bx + 1, y + h, 1728053247);
            String s = p[1] + "  ·  " + ago(now - p[0]);
            int tw = this.font.width(s) + 8;
            int tx = Math.min(gx + gw - tw, Math.max(gx, mx - tw / 2));
            this.rr(g, tx, y + 2, tw, 14, -301989888);
            this.t(g, s, tx + 4, y + 5, -1512204);
         }
      }
   }

   private static String label(String type) {
      return switch (type) {
         case "TRANSFER" -> "Virement";
         case "DEPOSIT" -> "Dépôt";
         case "WITHDRAW" -> "Retrait";
         case "BUY" -> "Achat";
         case "SELL" -> "Vente";
         case "LOAN" -> "Prêt reçu";
         case "REPAY", "AUTO_REPAY" -> "Remboursement";
         case "PENALTY" -> "Pénalité";
         case "LEVEL_REWARD" -> "Prime de niveau";
         case "LAND_BUY" -> "Achat de chunk";
         case "LAND_SELL" -> "Revente de chunk";
         case "LAND_ABANDON" -> "Chunk abandonné";
         case "LAND_SEIZE" -> "Chunk saisi";
         case "TAX" -> "Taxe foncière";
         case "BANKRUPT" -> "Faillite";
         default -> type;
      };
   }

   private void txList(GuiGraphicsExtractor g, int x, int y, int max) {
      if (this.snap.tx.isEmpty()) {
         this.t(g, "Aucune opération pour l'instant.", x, y, DIM);
         return;
      }

      for (int i = 0; i < Math.min(max, this.snap.tx.size()); i++) {
         String[] r = this.snap.tx.get(i);
         String sg = r.length > 6 ? r[6] : "+";
         int col = sg.equals("-") ? RED : (sg.equals("=") ? MUTED : ACC);
         this.t(g, this.fit(label(r[2]) + (r[5].isEmpty() ? (r[4].isEmpty() ? "" : " · " + r[4]) : " · " + r[5]), this.cw - 110), x, y + i * 12, TEXT);
         this.tr(g, (sg.equals("=") ? "" : sg + " ") + this.snap.fmt(Snap.n(r[3])), x + this.cw - 4, y + i * 12, col);
      }
   }

   private void bar(GuiGraphicsExtractor g, int x, int y, int w, int h, double frac, int color) {
      this.rr(g, x, y, w, h, 0xFF0B0D10);
      int fw = (int)Math.round(Math.max(0.0, Math.min(1.0, frac)) * (w - 2));
      if (fw > 0) {
         this.rr(g, x + 1, y + 1, fw, h - 2, color);
      }
   }

   private double levelFrac() {
      Snap s = this.snap;
      return s.level >= s.maxLevel || s.xpNext <= s.xpStart ? 1.0 : (double)(s.xp - s.xpStart) / (double)(s.xpNext - s.xpStart);
   }

   private static String dur(long ms) {
      long m = Math.max(0L, ms) / 60000L;
      return m < 60L ? m + " min" : (m < 2880L ? m / 60L + " h" : m / 1440L + " j");
   }

   private void stat(GuiGraphicsExtractor g, String label, String v, int x, int y, int w, int c) {
      // Cartes sobres : une surface mate, une seule barre d'accent et une hiérarchie claire.
      this.rr(g, x, y, w, 42, 0xFF15232D);
      g.fill(x, y + 8, x + 2, y + 34, c);
      this.t(g, this.fit(label, w - 20), x + 12, y + 7, MUTED);
      this.t(g, this.fit(v, w - 20), x + 12, y + 22, c);
   }

   private void tile(GuiGraphicsExtractor g, String title, String sub, int x, int y, int w) {
      this.rr(g, x, y, w, 36, 0xFF14212B);
      g.fill(x, y + 7, x + 2, y + 29, this.tabAccent());
      this.t(g, title, x + 12, y + 7, TEXT);
      this.t(g, this.fit(sub, w - 24), x + 12, y + 20, MUTED);
      this.t(g, "›", x + w - 12, y + 12, this.tabAccent());
   }

   private void home(GuiGraphicsExtractor g) {
      Snap s = this.snap;
      int gap = 8;
      int w3 = (this.cw - gap * 2) / 3;
      this.stat(g, "SOLDE DISPONIBLE", s.fmt(s.balance), this.cx, this.cy, w3, GOLD);
      this.stat(g, "VALEUR DE L'ÉMERAUDE", s.fmt(s.emMid), this.cx + w3 + gap, this.cy, w3, ACC);
      this.stat(g, "NIVEAU", s.level + " / " + s.maxLevel, this.cx + 2 * (w3 + gap), this.cy, w3, BLUE);
      this.bar(g, this.cx, this.cy + 47, this.cw, 4, this.levelFrac(), this.tabAccent());
      this.head(g, "Activité récente", this.cx, this.cy + 61, this.cw);
      this.txList(g, this.cx + 2, this.cy + 82, 3);
      int gap2 = 8;
      int w = (this.cw - gap2) / 2;
      int y = this.cy + 116;
      int rowStep = 39;
      this.tile(g, "Marché", "Indice " + String.format("%.2f", s.index / 100.0) + "  ·  " + Snap.pct(s.indexChange), this.cx, y, w);
      this.tile(g, "Banque", STATES[Math.max(0, Math.min(2, s.bankState))] + (s.inTerminal ? "  ·  terminal" : ""), this.cx + w + gap2, y, w);
      this.tile(g, "Terrains", s.owned + " parcelle(s)  ·  taxes " + s.fmt(s.taxDue), this.cx, y + rowStep, w);
      this.tile(g, "Progression", "Prochaine prime : " + s.fmt(s.nextReward), this.cx + w + gap2, y + rowStep, w);
      long ownedCompanies = s.companies.stream().filter(c -> c[12].equals("1")).count();
      this.tile(g, "Entreprises", ownedCompanies + " détenue(s)  ·  " + s.companies.size() + " au total", this.cx, y + rowStep * 2, w);
      int wy = this.cy + 244;
      if (s.inflationBps >= 500L) {
         this.t(g, this.fit("Attention : prix +" + s.inflationBps / 100 + " %", this.cw), this.cx, wy, RED);
         wy += 13;
      }
      if (s.bankrupt) {
         this.t(g, this.fit("Faillite en cours : interdit bancaire " + dur(s.bankruptUntil - System.currentTimeMillis()), this.cw), this.cx, wy, RED);
      } else if (s.arrears > 0L) {
         this.t(g, this.fit("Taxes foncières impayées : " + s.fmt(s.arrears), this.cw), this.cx, wy, ORANGE);
      }
   }

   private void gateText(GuiGraphicsExtractor g, int y) {
      int gw = this.cw;
      Snap s = this.snap;
      if (!s.inTerminal) {
         this.t(g, this.fit("Opération réservée aux terminaux bancaires.", gw), this.cx, y + 8, ORANGE);
         this.t(g, this.fit("Approchez-vous d'un terminal (bloc) et ouvrez-le : la touche K", gw), this.cx, y + 22, MUTED);
         this.t(g, this.fit("ne donne accès qu'aux cours, au marché et aux petits virements.", gw), this.cx, y + 34, MUTED);
      } else if (!s.hasPass) {
         this.t(g, "Créez le mot de passe personnel de votre compte (" + s.passMin + " caractères min.).", this.cx, y + 8, TEXT);
         this.t(g, this.fit("Il sera exigé à chaque session de terminal. Ne le partagez pas.", gw), this.cx, y + 18, MUTED);
         this.t(g, this.pass.length() + " / " + s.passMin + " caractères min." + (!this.pass2.isEmpty() && !this.pass.equals(this.pass2) ? "  ·  les deux champs diffèrent" : ""), this.cx, y + 80,
            this.pass.length() >= s.passMin ? ACC : ORANGE);
      } else if (!s.unlocked) {
         this.t(g, this.fit("Compte verrouillé : entrez votre mot de passe.", gw), this.cx, y + 8, TEXT);
         if (s.lockSec > 0L) {
            this.t(g, "Trop d'essais : réessayez dans " + s.lockSec + " s.", this.cx, y + 18, RED);
         } else {
            this.t(g, "Essais restants : " + s.attemptsLeft, this.cx, y + 18, MUTED);
         }
      }
   }

   private void bank(GuiGraphicsExtractor g, int mx, int my, long now) {
      Snap s = this.snap;
      int y = this.cy + 24;
      switch (this.bsub) {
         case 0 -> {
            int sv = this.cy;
            int sh = this.ch;
            this.cy += 22;
            this.ch -= 22;
            this.chart(g, mx, my, now);
            this.cy = sv;
            this.ch = sh;
            int rateColor = s.emChange >= 0L ? ACC : RED;
            this.tr(g, "Cours moyen : " + s.fmt(s.emMid) + " / émeraude", this.cx + this.cw - 2, this.cy + 48, TEXT);
            this.tr(g, (s.emChange >= 0L ? "↗ +" : "↘ ") + String.format("%.2f", Math.abs(s.emChange) / 100.0) + " % / 24 h", this.cx + this.cw - 2, this.cy + 60, rateColor);
            int c = s.bankState == 0 ? ACC : (s.bankState == 1 ? ORANGE : RED);
            this.t(g, "État : " + STATES[Math.max(0, Math.min(2, s.bankState))] + " · liquidité " + s.coverage + " % · défauts " + s.defaultPct + " % · trésor " + s.fmt(s.bankFunds),
               this.cx, this.cy + 194, c);
         }
         case 1 -> {
            if (!s.unlocked) {
               this.gateText(g, y);
               if (s.inTerminal && s.hasPass) {
                  return;
               }

               return;
            }

            int w3 = (this.cw - 8) / 3;
            this.stat(g, "Solde", s.fmt(s.balance), this.cx, y, w3, GOLD);
            this.stat(g, "Émeraudes sur vous", this.emeraldsInInventory() + "", this.cx + w3 + 4, y, w3, ACC);
            this.stat(g, "Session", s.sessionLeft + " s", this.cx + 2 * (w3 + 4), y, w3, MUTED);
            this.t(g, s.minedOnly ? "Éligibles au dépôt : " + s.minedAvailable + " émeraude(s) minée(s)" : "Dépôt libre selon les paramètres du serveur", this.cx, y + 38, s.minedOnly && s.minedAvailable == 0L ? ORANGE : MUTED);
            this.kv(g, "Dépôt : 1 émeraude", s.fmt(s.emSell), this.cx, y + 100, this.cw / 2 - 6, ACC);
            this.kv(g, "Retrait : 1 émeraude", s.fmt(s.emBuy), this.cx + this.cw / 2 + 6, y + 100, this.cw / 2 - 6, ORANGE);
            this.head(g, "Mot de passe (ancien / nouveau)", this.cx, y + 112, this.cw);
            if (s.bankState == 2) {
               this.t(g, "Banque en crise : retraits limités à " + s.crisisLimit + " émeraudes.", this.cx, y + 150, RED);
            }
         }
         case 2 -> {
            this.t(g, s.unlocked ? "Terminal : virements sans plafond." : "Hors terminal : reste " + s.fmt(s.mobileLeft) + " sur " + s.fmt(s.mobileCap) + " (24 h).", this.cx, this.cy + 24, s.unlocked ? ACC : ORANGE);
            int rows = 3;

            for (int r = 0; r < rows && this.playerScroll + r < s.players.size(); r++) {
               String[] p = s.players.get(this.playerScroll + r);
               int py2 = this.cy + 40 + r * 22;
               g.fill(this.cx + 6, py2 + 8, this.cx + 10, py2 + 12, p[2].equals("1") ? ACC : DIM);
               this.t(g, p[1], this.cx + 16, py2 + 7, p[1].equals(this.selPlayer) ? ACC_HOT : TEXT);
            }

            if (s.players.isEmpty()) {
               this.t(g, "Aucun autre joueur connu.", this.cx + 6, this.cy + 48, DIM);
            }
         }
         case 3 -> {
            if (!s.unlocked) {
               this.gateText(g, y);
               return;
            }

            this.t(g, "Taux : " + String.format("%.2f", s.rateBps / 100.0) + " % · capacité " + s.fmt(s.capacity) + " · " + this.inst + " échéance(s)", this.cx, y + 48 + 4 + 0, MUTED);
            int ly = y + 74;
            int shown = 0;

            for (String[] l : s.loans) {
               if (shown >= 3) {
                  break;
               }

               this.rr(g, this.cx, ly, this.cw - 84, 22, CARD);
               this.t(g, "#" + l[1] + " · " + l[2] + " · reste " + s.fmt(Snap.n(l[4])), this.cx + 6, ly + 3, TEXT);
               this.t(g, "échéance " + s.fmt(Snap.n(l[5])) + " · versé " + s.fmt(Snap.n(l[6])), this.cx + 6, ly + 13, MUTED);
               ly += 26;
               shown++;
            }

            if (s.loans.isEmpty()) {
               this.t(g, "Aucun prêt.", this.cx, ly + 4, DIM);
            }
         }
         case 4 -> {
            if (!s.unlocked) {
               this.gateText(g, y);
               return;
            }
            int c = s.bankState == 0 ? ACC : (s.bankState == 1 ? ORANGE : RED);
            this.t(g, "Banque : " + STATES[Math.max(0, Math.min(2, s.bankState))] + " (liquidité " + s.coverage + " %, défauts " + s.defaultPct + " %)", this.cx, y, c);
            this.kv(g, "Patrimoine net", s.fmt(s.netWorth), this.cx, y + 14, this.cw, TEXT);
            this.kv(g, "Dettes", s.fmt(s.owed), this.cx, y + 28, this.cw, s.owed > 0L ? ORANGE : TEXT);
            this.kv(g, s.bankrupt ? "Faillite : temps restant" : "Faillites passées", s.bankrupt ? dur(s.bankruptUntil - now) : s.bankruptCount + "", this.cx, y + 42, this.cw, s.bankrupt ? RED : TEXT);
            this.kv(g, "Dettes effacées au total", s.fmt(s.writtenOff), this.cx, y + 56, this.cw, MUTED);
            this.t(g, "Conséquences : dettes effacées, prêts, achats de terrain et", this.cx, y + 74, DIM);
            this.t(g, "retraits importants bloqués pendant la durée de la faillite.", this.cx, y + 85, DIM);
            this.t(g, "Les chunks restent à vous, mais les taxes continuent.", this.cx, y + 96, DIM);
         }
         case 5 -> {
            int[] cols = {BLUE, ACC, GOLD};
            String[] names = {"STANDARD", "PLUS", "PREMIUM"};
            String[] details = {"Protection essentielle", "Protection renforcée", "Couverture maximale"};
            this.card(g, this.cx, y, this.cw, 54);
            this.t(g, "PROTECTION PATRIMONIALE", this.cx + 12, y + 8, BLUE);
            this.t(g, s.insurancePlan == 0 ? "Aucune formule active" : "Votre formule : " + names[s.insurancePlan - 1], this.cx + 12, y + 24, TEXT);
            this.t(g, s.insuranceEnabled ? "Protection des terrains saisis · prélèvement automatique" : "Fonction désactivée par l'administrateur", this.cx + 12, y + 39, s.insuranceEnabled ? MUTED : ORANGE);
            if (!s.insuranceEnabled) {
               this.t(g, "Demandez à l'administrateur d'activer l'assurance dans la configuration Émero.", this.cx, y + 70, ORANGE);
            } else {
               int gap = 8;
               int w = (this.cw - gap * 2) / 3;
               for (int i = 1; i <= 3; i++) {
                  int xx = this.cx + (i - 1) * (w + gap);
                  int col = cols[i - 1];
                  boolean active = s.insurancePlan == i;
                  this.panel(g, xx, y + 66, w, 132, active ? 0xFF1E2A2B : CARD, active ? col : BORDER);
                  this.t(g, names[i - 1], xx + 10, y + 78, col);
                  this.t(g, details[i - 1], xx + 10, y + 94, MUTED);
                  this.t(g, s.fmt(s.insuranceCosts[i]) + " / période", xx + 10, y + 120, TEXT);
                  this.t(g, s.insuranceCoverage[i] + " % remboursés", xx + 10, y + 136, col);
                  this.t(g, active ? "FORMULE ACTIVE" : "", xx + 10, y + 151, active ? col : DIM);
               }
               this.kv(g, "Prime actuelle", s.insurancePlan > 0 ? s.fmt(s.insuranceCosts[s.insurancePlan]) : "Aucune", this.cx, y + 210, this.cw / 2 - 8, TEXT);
               this.kv(g, "Remboursement", s.insurancePlan > 0 ? s.insuranceCoverage[s.insurancePlan] + " %" : "—", this.cx + this.cw / 2 + 8, y + 210, this.cw / 2 - 8, ACC);
               this.t(g, "La formule peut être changée à tout moment. Une prime impayée entraîne la résiliation.", this.cx, y + 231, MUTED);
            }
         }
      }
   }

   private void company(GuiGraphicsExtractor g, long now) {
      int accent = this.tabAccent();
      int y = this.cy + 27;
      String[] c = this.selectedCompany();
      if (!this.snap.companiesEnabled) {
         this.panel(g, this.cx, y, this.cw, 92, CARD, BORDER);
         this.t(g, "ESPACE ENTREPRISES INDISPONIBLE", this.cx + 14, y + 14, ORANGE);
         this.t(g, "L'administrateur doit activer companiesOn dans la configuration du serveur.", this.cx + 14, y + 34, MUTED);
         this.t(g, "Les sociétés existantes ne sont pas supprimées lorsque la fonction est désactivée.", this.cx + 14, y + 50, DIM);
         return;
      }
      if (this.csub == 0) {
         int leftW = Math.min(238, Math.max(170, this.cw / 3));
         this.head(g, "Réseau des entreprises", this.cx, y + 1, leftW);
         if (this.snap.companies.isEmpty()) {
            this.t(g, "Aucune entreprise pour le moment.", this.cx + 4, y + 22, MUTED);
            this.t(g, "Créez la vôtre pour embaucher, vendre et ouvrir son capital.", this.cx + 4, y + 36, DIM);
         }
         int rows = 7;
         for (int r = 0; r < rows && this.companyScroll + r < this.snap.companies.size(); r++) {
            String[] row = this.snap.companies.get(this.companyScroll + r);
            long id = Snap.n(row[1]);
            int yy = this.cy + 52 + 25 + r * 27;
            boolean selected = this.selectedCompanyId == id;
            this.panel(g, this.cx + 1, yy, leftW - 2, 25, selected ? 0xFF1C302B : CARD, selected ? accent : BORDER);
            this.t(g, this.fit("#" + id + "  " + row[2], leftW - 70), this.cx + 8, yy + 4, selected ? accent : TEXT);
            this.tr(g, row[12].equals("1") ? "FONDATEUR" : (row[13].equals("1") ? "SALARIÉ" : "INVEST."), this.cx + leftW - 7, yy + 4, selected ? GOLD : MUTED);
            this.t(g, row[5] + " salarié(s) · " + this.snap.fmt(Snap.n(row[4])), this.cx + 8, yy + 15, DIM);
         }
         if (c != null) {
            int rx = this.cx + leftW + 12;
            int rw = this.cw - leftW - 12;
            this.card(g, rx, y, rw, 102);
            this.t(g, "SOCIÉTÉ  /  #" + c[1], rx + 12, y + 10, accent);
            this.tb(g, this.fit(c[2], rw - 24), rx + 12, y + 25, TEXT);
            String role = c[12].equals("1") ? "FONDATEUR" : (c[13].equals("1") ? "SALARIÉ" : "ACTIONNAIRE");
            this.t(g, this.fit("Fondée par " + c[3] + " · " + c[5] + " salarié(s) · " + role, rw - 24), rx + 12, y + 42, MUTED);
            int half = (rw - 28) / 2;
            this.stat(g, "Trésorerie", this.snap.fmt(Snap.n(c[4])), rx + 10, y + 61, half, GOLD);
            this.stat(g, "Votre capital", (Snap.n(c[11]) / 100) + " %", rx + 18 + half, y + 61, half, accent);
            int rowY = y + 114;
            this.head(g, "Flux et structure financière", rx, rowY, rw);
            this.kv(g, "Chiffre d'affaires cumulé", this.snap.fmt(Snap.n(c[8])), rx, rowY + 16, rw, TEXT);
            this.kv(g, "Salaires versés", this.snap.fmt(Snap.n(c[9])), rx, rowY + 31, rw, TEXT);
            this.kv(g, "Dividendes distribués", this.snap.fmt(Snap.n(c[10])), rx, rowY + 46, rw, TEXT);
            this.kv(g, "Offre publique", Snap.n(c[6]) + " parts à " + this.snap.fmt(Snap.n(c[7])) + " / part", rx, rowY + 61, rw, GOLD);
            if (c[12].equals("1")) this.t(g, "OPÉRATIONS DE SOCIÉTÉ", rx, y + 190, accent);
         } else {
            this.panel(g, this.cx + leftW + 12, y, this.cw - leftW - 12, 150, CARD, BORDER);
            this.t(g, "Choisissez une société", this.cx + leftW + 26, y + 18, TEXT);
            this.t(g, "Ses indicateurs, sa trésorerie et ses opérations", this.cx + leftW + 26, y + 36, MUTED);
            this.t(g, "apparaîtront ici.", this.cx + leftW + 26, y + 49, MUTED);
         }
      } else if (this.csub == 1) {
         this.t(g, "Investissez dans des sociétés qui ouvrent leur capital.", this.cx, y + 2, MUTED);
         int leftW = Math.min(320, Math.max(210, this.cw / 2));
         int row = 0;
         for (String[] offer : this.snap.companies) {
            if (Snap.n(offer[6]) <= 0L || Snap.n(offer[7]) <= 0L || offer[12].equals("1")) continue;
            int yy = y + 24 + row * 34;
            this.panel(g, this.cx, yy, leftW, 31, this.selectedCompanyId == Snap.n(offer[1]) ? 0xFF1C302B : CARD, this.selectedCompanyId == Snap.n(offer[1]) ? accent : BORDER);
            this.t(g, "#" + offer[1] + " · " + this.fit(offer[2], leftW - 60), this.cx + 8, yy + 5, TEXT);
            this.t(g, offer[6] + " parts disponibles", this.cx + 8, yy + 17, MUTED);
            this.tr(g, this.snap.fmt(Snap.n(offer[7])) + "/part", this.cx + leftW - 8, yy + 17, GOLD);
            row++;
         }
         if (row == 0) this.t(g, "Aucune société ne propose actuellement de parts.", this.cx + 4, y + 28, DIM);
         if (c != null && Snap.n(c[6]) > 0L && Snap.n(c[7]) > 0L && !c[12].equals("1")) {
            int rx = this.cx + leftW + 18;
            int rw = this.cw - leftW - 18;
            this.card(g, rx, y + 22, rw, 126);
            this.t(g, "INVESTIR DANS", rx + 12, y + 34, accent);
            this.tb(g, this.fit(c[2], rw - 24), rx + 12, y + 50, TEXT);
            this.kv(g, "Parts proposées", c[6], rx + 12, y + 72, rw - 24, TEXT);
            this.kv(g, "Prix unitaire", this.snap.fmt(Snap.n(c[7])), rx + 12, y + 87, rw - 24, GOLD);
            long qty = Math.max(0L, num(this.companyShares));
            this.kv(g, "Coût estimé", this.snap.fmt(safeProduct(qty, Snap.n(c[7]))), rx + 12, y + 102, rw - 24, accent);
            this.head(g, "Souscrire des parts", rx, y + 160, rw);
         }
      } else {
         if (c == null) {
            this.t(g, "Sélectionnez une entreprise dans l'onglet Vue générale.", this.cx, y + 10, MUTED);
            return;
         }
         boolean adminAudit = c.length > 16 && c[16].equals("1");
         if (!c[12].equals("1") && !c[13].equals("1") && !adminAudit) {
            this.panel(g, this.cx, y, this.cw, 84, CARD, BORDER);
            this.t(g, "ESPACE D'ÉQUIPE PRIVÉ", this.cx + 14, y + 14, ORANGE);
            this.t(g, "Les contrats et rémunérations sont visibles uniquement par les membres de l'entreprise.", this.cx + 14, y + 34, MUTED);
            return;
         }
         if (!c[12].equals("1") && !adminAudit) {
            this.panel(g, this.cx, y, this.cw, 104, CARD, BORDER);
            this.t(g, "VOTRE CONTRAT", this.cx + 14, y + 14, accent);
            this.t(g, c[2] + " · " + this.snap.fmt(Snap.n(c[14])) + " / période", this.cx + 14, y + 34, TEXT);
            this.t(g, "Salaires en attente : " + this.snap.fmt(Snap.n(c[15])), this.cx + 14, y + 54, Snap.n(c[15]) > 0L ? ORANGE : MUTED);
            return;
         }
         int leftW = Math.min(238, Math.max(170, this.cw / 3));
         List<String[]> staff = this.employees(Snap.n(c[1]));
         this.head(g, "Équipe · " + c[2], this.cx, y, leftW);
         if (staff.isEmpty()) this.t(g, "Aucun salarié actuellement.", this.cx + 4, y + 22, DIM);
         int firstEmployee = clamp(this.employeeScroll, 0, Math.max(0, staff.size() - 7));
         for (int r = 0; r < 7 && firstEmployee + r < staff.size(); r++) {
            String[] emp = staff.get(firstEmployee + r);
            int yy = y + 24 + r * 30;
            boolean chosen = emp[3].equals(this.selectedEmployee);
            this.panel(g, this.cx, yy, leftW, 28, chosen ? 0xFF1C302B : CARD, chosen ? accent : BORDER);
            this.t(g, this.fit(emp[3], leftW - 12), this.cx + 8, yy + 4, chosen ? accent : TEXT);
            this.t(g, "Salaire " + this.snap.fmt(Snap.n(emp[4])) + " · dû " + this.snap.fmt(Snap.n(emp[5])), this.cx + 8, yy + 16, MUTED);
         }
         int rx = this.cx + leftW + 14;
         int rw = this.cw - leftW - 14;
         this.card(g, rx, y, rw, 92);
         this.t(g, "GESTION DU PERSONNEL", rx + 12, y + 12, accent);
         this.t(g, c[12].equals("1") ? "Le fondateur peut embaucher, ajuster et licencier." : (adminAudit ? "Vue d'audit administrateur · aucune action de gestion." : "Vous consultez les contrats de votre entreprise."), rx + 12, y + 31, MUTED);
         this.t(g, "Les arriérés de salaires sont prioritaires sur les retraits et dividendes.", rx + 12, y + 49, DIM);
         this.kv(g, "Salariés", c[5] + " / " + this.snap.maxCompanyEmployees, rx + 12, y + 68, rw - 24, TEXT);
         this.head(g, "Contrats et rémunérations", rx, y + 104, rw);
      }
   }

   private static double easeOut(double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      return 1.0 - Math.pow(1.0 - t, 3.0);
   }

   private static String hint(String job) {
      return switch (job) {
         case "miner" -> "Minez minerais et pierre : diamant, débris antiques et émeraude rapportent le plus.";
         case "lumber" -> "Abattez des arbres (les bûches posées par vous ne comptent pas).";
         case "farmer" -> "Récoltez des cultures mûres, élevez, pêchez.";
         case "hunter" -> "Tuez des monstres : plus ils sont dangereux, plus l'XP est élevée. Boss = jackpot.";
         case "crafter" -> "Fabriquez des outils avancés et faites cuire minerais et nourriture.";
         default -> "Découvrez biomes, dimensions et avancements ; commercez avec les villageois.";
      };
   }

   private void level(GuiGraphicsExtractor g) {
      Snap s = this.snap;
      long now = System.currentTimeMillis();
      double dts = this.animLast == 0L ? 0.016 : Math.min(0.1, (now - this.animLast) / 1000.0);
      this.animLast = now;
      double open = easeOut((now - this.openedAt) / 900.0);
      double target = s.level >= s.maxLevel ? 1.0 : (s.xpNext <= s.xpStart ? 1.0 : (double)(s.xp - s.xpStart) / (double)(s.xpNext - s.xpStart));
      this.animFrac += (Math.max(0.0, Math.min(1.0, target)) - this.animFrac) * Math.min(1.0, dts * 4.0);
      boolean burst = now - EmeroHud.levelUpAt < 1600L;
      // ---- carte principale
      this.card(g, this.cx, this.cy, this.cw, 60);
      double glow = 0.5 + 0.5 * Math.sin(now / 380.0);
      int gold = burst ? 0xFFFFFFFF : GOLD;
      this.panel(g, this.cx + 8, this.cy + 8, 44, 44, 0xFF1B1608, EmeroHud.alpha(gold, 0.55 + 0.45 * glow));
      this.panel(g, this.cx + 11, this.cy + 11, 38, 38, 0xFF141006, 0xFF4A3F1C);
      String lv = String.valueOf(Math.round(s.level * open));
      this.tc(g, "NIV", this.cx + 8, 44, this.cy + 15, 0xFF8B7A3E);
      this.tc(g, lv, this.cx + 8, 44, this.cy + 30, gold);
      int bx = this.cx + 62;
      int bw = this.cw - 72;
      this.t(g, rank(s.level).toUpperCase(), bx, this.cy + 8, GOLD);
      this.tr(g, s.level >= s.maxLevel ? "NIVEAU MAX" : "Niveau " + s.level + " / " + s.maxLevel, bx + bw, this.cy + 8, MUTED);
      double shown = this.animFrac * open;
      int fw = (int)Math.round(Math.max(0.0, Math.min(1.0, shown)) * (bw - 2));
      boolean near = shown > 0.85 && s.level < s.maxLevel;
      this.panel(g, bx, this.cy + 22, bw, 14, 0xFF0B0D10, near ? EmeroHud.alpha(GOLD, 0.4 + 0.6 * glow) : BORDER);
      if (fw > 0) {
         this.rr(g, bx + 1, this.cy + 23, fw, 12, near ? 0xFFE8B84A : ACC);
         g.fill(bx + 2, this.cy + 23, bx + fw, this.cy + 26, near ? 0xFFFFE9A8 : ACC_HOT);
         int sx = (int)((now / 9) % (fw + 30)) - 14;
         int a0 = Math.max(0, sx);
         int a1 = Math.min(fw, sx + 12);
         if (a1 > a0) {
            g.fill(bx + 1 + a0, this.cy + 23, bx + 1 + a1, this.cy + 35, 0x55FFFFFF);
         }
      }

      for (int k = 1; k < 10; k++) {
         g.fill(bx + k * bw / 10, this.cy + 31, bx + k * bw / 10 + 1, this.cy + 35, 0x33000000);
      }

      this.t(g, s.level >= s.maxLevel ? s.xp + " XP" : Math.round(s.xp * open) + " / " + s.xpNext + " XP", bx, this.cy + 41, TEXT);
      String rw = s.level >= s.maxLevel ? "" : "Prime suivante  +" + s.fmt(s.nextReward);
      this.tr(g, rw, bx + bw, this.cy + 41, GOLD);
      if (s.rewardFactor < 10000L) {
         this.t(g, "Primes à " + s.rewardFactor / 100 + " %", bx, this.cy + 51, ORANGE);
      }
      int nextTitle = emero.Levels.nextTitleLevel((int)s.level, (int)s.maxLevel);
      if (nextTitle > 0) {
         this.tr(g, "Prochain rang : " + emero.Levels.title(nextTitle) + " · niv. " + nextTitle, bx + bw, this.cy + 51, GOLD);
      } else {
         this.tr(g, "Tous les rangs obtenus", bx + bw, this.cy + 51, ACC);
      }

      if (burst) {
         java.util.Random r = new java.util.Random(EmeroHud.levelUpAt);

         for (int k = 0; k < 28; k++) {
            double ang = r.nextDouble() * Math.PI * 2.0;
            double sp = 18.0 + r.nextDouble() * 60.0;
            double tt = (now - EmeroHud.levelUpAt) / 1000.0;
            int px = this.cx + 30 + (int)(Math.cos(ang) * sp * tt);
            int py = this.cy + 30 + (int)(Math.sin(ang) * sp * tt + 30.0 * tt * tt);
            int c = EmeroHud.alpha(k % 2 == 0 ? GOLD : 0xFFFFFFFF, 1.0 - tt / 1.6);
            if ((c >>> 24) != 0) {
               g.fill(px, py, px + 2, py + 2, c);
            }
         }
      }

      // ---- métiers
      int w = (this.cw - 8) / 3;
      int i = 0;

      for (String[] j : s.jobs) {
         String id = j[1];
         long lvl = Snap.n(j[3]);
         long xp = Snap.n(j[4]);
         long st = Snap.n(j[5]);
         long nx = Snap.n(j[6]);
         long mx = Snap.n(j[7]);
         int x = this.cx + i % 3 * (w + 4);
         int y = this.cy + 66 + i / 3 * 44;
         boolean sel = id.equals(this.selJob);
         int col = EmeroHud.jobColor(id);
         this.panel(g, x, y, w, 40, sel ? 0xFF1B242C : CARD, sel ? col : BORDER);
         if (sel) {
            g.fill(x + 1, y + 1, x + w - 1, y + 3, col);
         }

         this.ico(g, new ItemStack(JOB_ICONS.getOrDefault(id, Items.BOOK)), x + 6, y + 8);
         this.t(g, this.fit(j[2], w - 60), x + 26, y + 8, sel ? col : TEXT);
         this.tr(g, lvl >= mx ? "MAX" : "Niv " + lvl, x + w - 6, y + 8, MUTED);
         double tgt = lvl >= mx ? 1.0 : (nx <= st ? 1.0 : (double)(xp - st) / (double)(nx - st));
         double cur = this.jobAnim.getOrDefault(id, 0.0);
         cur += (Math.max(0.0, Math.min(1.0, tgt)) - cur) * Math.min(1.0, dts * 4.0);
         this.jobAnim.put(id, cur);
         int jw = (int)Math.round(cur * open * (w - 12));
         this.rr(g, x + 6, y + 26, w - 12, 6, 0xFF0B0D10);
         if (jw > 0) {
            this.rr(g, x + 6, y + 26, jw, 6, col);
         }

         this.t(g, lvl >= mx ? "Niveau maximum" : xp + " / " + nx + " XP", x + 26, y + 17, DIM);
         i++;
      }

      // ---- déblocages du métier sélectionné
      int y0 = this.cy + 66 + 88 + 2;
      String jn = this.jobNameOf(this.selJob);
      long[] none = {0L};
      this.head(g, jn + " · débloque", this.cx, y0, this.cw);
      List<String[]> rq = new ArrayList<>();

      for (String[] u : s.reqs) {
         if (u[3].equals(this.selJob)) {
            rq.add(u);
         }
      }

      rq.sort(Comparator.comparingLong(u -> Snap.n(u[4])));
      int mylvl = this.jobLevelOf(this.selJob);
      int shownRows = 0;

      for (int k = 0; k < rq.size() && k < 4; k++) {
         String[] u = rq.get(k);
         boolean ok = mylvl >= Snap.n(u[4]);
         int col2 = k % 2;
         int row = k / 2;
         int rx = this.cx + col2 * (this.cw / 2);
         this.t(g, this.fit((ok ? "✔ " : "✖ ") + u[2] + "  niv. " + u[4], this.cw / 2 - 8), rx, y0 + 16 + row * 11, ok ? ACC : DIM);
         shownRows = row + 1;
      }

      if (rq.isEmpty()) {
         this.t(g, this.fit(hint(this.selJob), this.cw), this.cx, y0 + 16, MUTED);
      } else {
         this.t(g, this.fit(hint(this.selJob), this.cw), this.cx, y0 + 16 + shownRows * 11 + 2, DIM);
      }
   }

   private void land(GuiGraphicsExtractor g) {
      Snap s = this.snap;
      this.t(g, "Carte (vous : cadre blanc)", this.cx, this.cy + 2, MUTED);
      int gx = this.cx;
      int gy = this.cy + 14;

      for (int dz = -4; dz <= 4; dz++) {
         for (int dx = -4; dx <= 4; dx++) {
            char c = this.cell(dx, dz);
            int col = c == 'M' ? ACC : (c == 'F' ? BLUE : (c == 'O' ? RED : -14538182));
            int x = gx + (dx + 4) * 12;
            int y = gy + (dz + 4) * 12;
            g.fill(x + 1, y + 1, x + 11, y + 11, col);
            if (this.cellKey(dx, dz).equals(this.selChunk)) {
               g.fill(x, y, x + 12, y + 1, GOLD);
               g.fill(x, y + 11, x + 12, y + 12, GOLD);
               g.fill(x, y, x + 1, y + 12, GOLD);
               g.fill(x + 11, y, x + 12, y + 12, GOLD);
            }

            if (dx == 0 && dz == 0) {
               g.fill(x + 4, y + 4, x + 8, y + 8, -1);
            }
         }
      }

      int lx = this.cx;
      String[] lg = {"■ vous", "■ ami", "■ autre"};
      int[] lc = {ACC, BLUE, RED};

      for (int i = 0; i < 3; i++) {
         this.t(g, lg[i], lx, this.cy + 126, lc[i]);
         lx += this.font.width(lg[i]) + 8;
      }

      long now = System.currentTimeMillis();
      this.kv(g, "Chunks", s.owned + " / " + s.maxOwned, this.cx, this.cy + 138, 108, TEXT);
      this.kv(g, "Taxe", s.fmt(s.taxDue), this.cx, this.cy + 150, 108, TEXT);
      this.kv(g, "Dans", dur(s.nextTaxMs - now), this.cx, this.cy + 162, 108, MUTED);
      if (s.arrears > 0L) {
         this.t(g, this.fit("Arriérés " + s.fmt(s.arrears), 108), this.cx, this.cy + 174 - 0, RED);
      }
      int rx = this.cx + 116;
      char c = this.selCell();
      String[] key = this.selChunk.split("\\|");
      String pos = key.length == 3 ? key[1] + ", " + key[2] : "?";
      this.tb(g, "Chunk " + pos, rx, this.cy + 2, TEXT);
      switch (c) {
         case '.' -> {
            this.t(g, "Libre : prix " + s.fmt(s.landPrice), rx, this.cy + 16, ACC);
            this.t(g, this.fit("Taxe ensuite : " + s.fmt(s.taxPerChunk) + " /période", this.cw - 116), rx, this.cy + 28, MUTED);
            this.t(g, "Niveau requis : " + s.landReq + " (vous : " + s.level + ")", rx, this.cy + 40, s.level >= s.landReq ? MUTED : RED);
            if (!this.term()) {
               this.gateMiniText(g, rx, this.cy + 56, this.cw - 116);
            }
         }
         case 'M' -> {
            String[] cl = s.claim(this.selChunk);
            this.t(g, "Votre propriété" + (cl != null ? " (payé " + s.fmt(Snap.n(cl[6])) + ")" : ""), rx, this.cy + 16, ACC);
            this.t(g, this.fit("Rachat par la banque : " + s.fmt(s.sellBack), this.cw - 116), rx, this.cy + 28, MUTED);
            if (!this.term()) {
               this.gateMiniText(g, rx, this.cy + 38, this.cw - 116);
            }
            this.t(g, "Inconnus peuvent :", rx, this.cy + 86, DIM);
            this.t(g, "Amis peuvent :", rx, this.cy + 116, DIM);
            if (cl != null) {
               this.t(g, this.fit("Amis : " + (cl[5].isEmpty() ? "aucun" : cl[5].replace(",", ", ")), this.cw - 116), rx, this.cy + 194, MUTED);
            }
         }
         case 'F' -> this.t(g, "Chunk d'un ami : vous y avez accès.", rx, this.cy + 16, BLUE);
         case 'O' -> {
            this.t(g, "Propriété d'un autre joueur.", rx, this.cy + 16, RED);
            if (this.selChunk.equals(this.cellKey(0, 0)) && !s.hereOwner.isEmpty()) {
               this.t(g, "Propriétaire : " + s.hereOwner, rx, this.cy + 28, TEXT);
            }
         }
         default -> this.t(g, "Chunk hors de la carte.", rx, this.cy + 16, MUTED);
      }
   }

   private void admin(GuiGraphicsExtractor g) {
      String[] a = this.snap.adminInfo;
      if (a == null) {
         this.t(g, "Accès refusé.", this.cx, this.cy + 20, RED);
         return;
      }

      Snap sn = this.snap;
      if (this.asub == 0) {
         this.card(g, this.cx, this.cy + 22, this.cw, 100);
         int x = this.cx + 10;
         int w = this.cw - 20;
         int y = this.cy + 29;
         this.kv(g, "Comptes joueurs", sn.fmt(Snap.n(a[1])), x, y, w, TEXT);
         this.kv(g, "Boutique", sn.fmt(Snap.n(a[2])), x, y + 11, w, TEXT);
         this.kv(g, "Trésor de la banque", sn.fmt(Snap.n(a[3])), x, y + 22, w, GOLD);
         this.kv(g, "Réserves physiques", a[4] + " émeraude(s)", x, y + 33, w, TEXT);
         this.kv(g, "Émeri émis au total", sn.fmt(Snap.n(a[5])), x, y + 44, w, TEXT);
         this.kv(g, "Prêts en cours / en retard", sn.fmt(Snap.n(a[6])) + " / " + a[7], x, y + 55, w, TEXT);
         this.kv(g, "Cohérence monétaire", a[8].equals("1") ? "OK" : "VIOLÉE", x, y + 66, w, a[8].equals("1") ? ACC : RED);
         this.kv(g, "État de la banque", STATES[Math.max(0, Math.min(2, sn.bankState))] + " · " + sn.coverage + " % · défauts " + sn.defaultPct + " %", x, y + 77, w,
            sn.bankState == 0 ? ACC : (sn.bankState == 1 ? ORANGE : RED));
         return;
      }

      this.t(g, "Joueur ciblé (molette pour défiler)", this.cx, this.cy + 24, MUTED);
      int rows = 3;

      for (int r = 0; r < rows && this.playerScroll + r < sn.players.size(); r++) {
         String[] p = sn.players.get(this.playerScroll + r);
         int py2 = this.cy + 38 + r * 22;
         g.fill(this.cx + 6, py2 + 8, this.cx + 10, py2 + 12, p[2].equals("1") ? ACC : DIM);
         this.t(g, p[1], this.cx + 16, py2 + 7, p[1].equals(this.selPlayer) ? ACC_HOT : TEXT);
      }

      if (sn.players.isEmpty()) {
         this.t(g, "Aucun autre joueur connu.", this.cx + 6, this.cy + 46, DIM);
      }

      int by = this.cy + 38 + rows * 22 + 6;
      this.t(g, "État imposé de la banque (actuel : " + STATES[Math.max(0, Math.min(2, sn.bankState))] + ")", this.cx, by + 30, MUTED);
      this.t(g, this.fit("Une faillite imposée efface les dettes, saisit les chunks si besoin et bloque le joueur.", this.cw), this.cx, by + 68, DIM);
      this.t(g, this.fit("Commandes : /emero admin faillite joueur|gracier|banque", this.cw), this.cx, by + 80, DIM);
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
      PinHud.hideNow();
      long now = System.currentTimeMillis();
      if (now - this.lastRefresh > 4000L) {
         this.lastRefresh = now;
         this.send("refresh", "", 0L, 0L);
      }
      double dt = this.lastFrameAt == 0L ? 0.016 : Math.min(0.1, (now - this.lastFrameAt) / 1000.0);
      this.lastFrameAt = now;
      double transition = easeOut((now - this.transitionAt) / 260.0);
      int accent = this.tabAccent();

      // Châssis Émero Reforgé : verre sombre, liserés lumineux et profondeur en couches.
      g.fill(this.px - 5, this.py - 5, this.px + this.W + 5, this.py + this.H + 5, 0x99000000);
      boolean fxOn = ClientPrefs.animations();
      if (fxOn) Fx.glow(g, this.px, this.py, this.W, this.H, accent, 0.4 + 0.3 * Fx.pulse(now, 2200.0, 0.0), 5);
      this.panel(g, this.px, this.py, this.W, this.H, WIN, Fx.mix(0xFF315064, accent, 0.5));
      Fx.gradV(g, this.px + 1, this.py + 40, this.W - 2, this.H - 41, 0xFF0C1828, 0xFF070A14);
      Fx.gradH(g, this.px + 1, this.py + 1, this.W - 2, 38, Fx.mix(0xFF0F3A44, accent, 0.2), 0xFF1B1646);
      if (fxOn) Fx.sheen(g, this.px + 1, this.py + 1, this.W - 2, 38, now, 5200.0, 0.8);
      g.fill(this.px + 1, this.py + 39, this.px + this.W - 1, this.py + 40, 0xFF263B45);
      Fx.gradV(g, this.px + 1, this.py + 40, 139, this.H - 41, 0xFF0B1E30, 0xFF080B18);
      g.fill(this.px + 140, this.py + 40, this.px + 141, this.py + this.H - 1, 0xFF263B45);
      // Liseré animé sous le bandeau.
      int sweep = (int)Math.round(this.W * transition);
      if (sweep > 0) g.fill(this.px + 1, this.py + 38, this.px + 1 + sweep, this.py + 40, EmeroHud.alpha(accent, 0.9));
      // Les widgets Minecraft sont rendus après les fonds pour préserver les champs de saisie.

      // Marque, état de connexion et portefeuille.
      this.rr(g, this.px + 12, this.py + 9, 24, 24, 0xFF123D35);
      this.ico(g, new ItemStack(Items.EMERALD), this.px + 16, this.py + 13);
      this.t(g, "ÉMERO", this.px + 44, this.py + 10, TEXT);
      int balW = Math.min(184, this.font.width(this.snap.fmt(this.snap.balance)) + 48);
      int balX = this.px + this.W - balW - 14;
      this.t(g, this.fit("REFORGÉ  ·  ÉCONOMIE", this.W - balW - 142), this.px + 116, this.py + 14, MUTED);
      this.rr(g, balX, this.py + 7, balW, 25, 0xFF193A37);
      this.t(g, "Ɇ", balX + 9, this.py + 15, GOLD);
      this.t(g, this.fit(this.snap.fmt(this.snap.balance), balW - 29), balX + 24, this.py + 15, GOLD);

      // Navigation latérale : chaque espace possède son accent, sa zone de respiration et son état actif.
      this.t(g, "NAVIGATION", this.px + 16, this.py + 48, 0xFF8297A3);
      for (int i = 1; i < TABS.length; i++) {
         if (i == 6 && !this.snap.admin) continue;
         int y = this.py + 58 + (i - 1) * this.navStep;
         int col = switch (i) {
            case 1 -> ORANGE;
            case 2 -> BLUE;
            case 3 -> 0xFF55DDB9;
            case 4 -> 0xFFB2D77B;
            case 5 -> 0xFFC6A1FF;
            case 6 -> RED;
            default -> ACC;
         };
         boolean selected = i == this.tab;
         if (selected) {
            Fx.gradH(g, this.px + 8, y, 128, this.navItemHeight, Fx.a(col, 0.38), Fx.a(col, 0.04));
            g.fill(this.px + 8, y + 4, this.px + 11, y + this.navItemHeight - 4, col);
            if (fxOn) Fx.sheen(g, this.px + 8, y, 128, this.navItemHeight, now, 3400.0, 0.6);
         } else if (mx >= this.px + 8 && mx < this.px + 136 && my >= y && my < y + this.navItemHeight) {
            Fx.gradH(g, this.px + 8, y, 128, this.navItemHeight, Fx.a(col, 0.22), Fx.a(col, 0.02));
         }
         this.t(g, TABS[i], this.px + 20, y + Math.max(5, (this.navItemHeight - 8) / 2), selected ? col : TEXT);
         if (selected) this.t(g, "•", this.px + 122, y + Math.max(4, (this.navItemHeight - 8) / 2), col);
      }
      if (this.H >= 350) {
         this.t(g, "ÉMERO REFORGÉ 1.0.0", this.px + 14, this.py + this.H - 30, 0xFF7392A3);
         this.t(g, "NEOFORGE 26.3", this.px + 14, this.py + this.H - 18, DIM);
      }

      // En-tête de page et repère de progression.
      this.t(g, TITLES[this.tab], this.cx, this.py + 49, TEXT);
      int levelW = 92;
      this.t(g, "NIVEAU " + this.snap.level, this.px + this.W - levelW - 14, this.py + 49, 0xFFC6A1FF);

      // Ligne de statut inférieure.
      int by = this.py + this.H - 17;
      g.fill(this.cx - 4, by - 5, this.px + this.W - 8, by - 4, BORDER);
      if (now < this.toastUntil) {
         boolean bad = this.toast.startsWith("✖");
         this.panel(g, this.cx - 4, by - 2, this.cw + 4, 14, bad ? 0xFF2A1C1E : 0xFF14281E, bad ? 0xFF5A2A2E : 0xFF245A3A);
         this.t(g, this.fit(this.toast, this.cw - 8), this.cx + 2, by + 1, bad ? RED : ACC);
      } else {
         boolean crisis = this.snap.inflationBps >= 500L;
         g.fill(this.cx, by + 2, this.cx + 4, by + 6, crisis ? RED : accent);
         String status = crisis
            ? "Prix gonflés de +" + this.snap.inflationBps / 100 + " % · banque " + (this.snap.bankState >= 2 ? "en crise" : "sous tension")
            : (this.snap.inTerminal ? "Terminal bancaire sécurisé" : "Accès mobile") + " · actualisation toutes les " + this.snap.refreshSec + " s";
         this.t(g, this.fit(status, this.cw - 12), this.cx + 9, by + 1, crisis ? RED : DIM);
      }

      // Zone de travail mate et dégagée : aucun quadrillage ni cadre imbriqué.
      int bodyBottom = this.py + this.H - 31;
      Fx.gradV(g, this.cx - 6, this.cy - 5, this.px + this.W - 10 - (this.cx - 6), bodyBottom - (this.cy - 5), 0xFF0E1B2B, 0xFF0A111C);
      super.extractRenderState(g, mx, my, pt);
      for (EmeroScreen.Btn b : this.btns) this.drawBtn(g, b, mx, my);
      // Les zones de clic sont rendues par Minecraft après le fond. Redessiner les libellés
      // par-dessus garantit que le bouton actif ne masque jamais le nom de l'onglet.
      for (int i = 1; i < TABS.length; i++) {
         if (i == 6 && !this.snap.admin) continue;
         int y = this.py + 58 + (i - 1) * this.navStep;
         int col = switch (i) {
            case 1 -> ORANGE;
            case 2 -> BLUE;
            case 3 -> 0xFF55DDB9;
            case 4 -> 0xFFB2D77B;
            case 5 -> 0xFFC6A1FF;
            case 6 -> RED;
            default -> ACC;
         };
         boolean selected = i == this.tab;
         this.t(g, TABS[i], this.px + 20, y + Math.max(5, (this.navItemHeight - 8) / 2), selected ? col : TEXT);
         if (selected) this.t(g, "•", this.px + 122, y + Math.max(4, (this.navItemHeight - 8) / 2), col);
      }

      // Contenu principal avec arrivée douce au changement d'onglet.
      if (transition < 1.0) {
         int h = (int)Math.round(2 * (1.0 - transition));
         if (h > 0) g.fill(this.cx, this.cy - 3, this.cx + (int)(this.cw * transition), this.cy - 3 + h, accent);
      }
      switch (this.tab) {
         case 0 -> this.home(g);
         case 1 -> {
            if (this.msub == 0) {
               int sv = this.cy;
               this.cy += 22;
               this.market(g);
               this.cy = sv;
            } else {
               int sv = this.cy;
               int sh = this.ch;
               this.cy += 22;
               this.ch -= 22;
               this.chart(g, mx, my, now);
               this.cy = sv;
               this.ch = sh;
            }
         }
         case 2 -> this.bank(g, mx, my, now);
         case 3 -> this.company(g, now);
         case 4 -> this.land(g);
         case 5 -> this.level(g);
         case 6 -> this.admin(g);
         default -> { }
      }
      // Révélation générale à l'ouverture : un voile court et doux laisse apparaître l'écran entier.
      double entrance = easeOut((now - this.openedAt) / 240.0);
      if (entrance < 1.0) {
         int shade = EmeroHud.alpha(0xFF080B10, (1.0 - entrance) * 0.42);
         g.fill(this.px + 1, this.py + 1, this.px + this.W - 1, this.py + this.H - 1, shade);
      }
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


      EmeroScreen.Btn when(BooleanSupplier c) {
         this.on = c;
         return this;
      }

      EmeroScreen.Btn selected(BooleanSupplier c) {
         this.sel = c;
         return this;
      }
   }
}
