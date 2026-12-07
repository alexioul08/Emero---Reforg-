package emero;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.UUID;

/**
 * État économique complet du serveur. Toute la logique est ici (ou dans Xp, Land, Bankruptcy) et
 * ne dépend pas de Minecraft : elle est testable seule.
 *
 * Invariant : circulating + shopFunds + bankFunds + escrow == issued.
 */
public final class Economy {
   public static final int SAVE_VERSION = 7;
   private static final int SEEN_MAX = 5000;

   public final Config cfg;
   public final Map<UUID, Long> accounts = new LinkedHashMap<>();
   public final Map<UUID, Long> created = new HashMap<>();
   public final Map<String, Item> items = new LinkedHashMap<>();
   public final Map<Long, Loan> loans = new LinkedHashMap<>();
   public final List<Tx> log = new ArrayList<>();
   public final List<long[]> indexHist = new ArrayList<>();
   public final List<long[]> supplyHist = new ArrayList<>();
   public final List<long[]> loanHist = new ArrayList<>();
   public final List<long[]> reserveHist = new ArrayList<>();
   public final List<long[]> rateHist = new ArrayList<>();
   final Set<String> seen = new LinkedHashSet<>();
   public final Map<UUID, String> names = new LinkedHashMap<>();
   public final Map<UUID, List<String>> notices = new LinkedHashMap<>();
   public final Map<UUID, Profile> profiles = new HashMap<>();
   public final Map<Claim.Key, Claim> claims = new LinkedHashMap<>();
   public long emeralds;
   public long shopFunds;
   /** Trésor de la banque : taxes, ventes de terrains, intérêts, commissions de vente. Démarre à 0. */
   public long bankFunds;
   public long issued;
   public long nextLoanId = 1L;
   /** Cours de l'émeraude en milli-centièmes d'Émero (100000 = 1,00 Ɇ). */
   public long rateMilli;
   public long landDemandBps;
   public long lastDemandMs;
   public long lastTaxMs;
   public long lastSavingsMs;
   public final Extras extras = new Extras();
   public Experimental.Event event;
   public long eventUntil;
   public long nextEventMs;
   public final java.util.List<String> broadcasts = new java.util.ArrayList<>();
   private final java.util.Random rnd = new java.util.Random();
   /** 0 stable, 1 sous tension, 2 crise. */
   public int bankState;
   /** Prérequis d'achat : objet -> "metier:niveau". */
   public final Map<String, String> itemReq = new java.util.LinkedHashMap<>();
   /** Hausse générale des prix (bps) causée par la faillite de la banque. */
   public long inflationBps;
   public long lastInflMs;
   /** -1 : automatique ; 0/1/2 : état imposé par un administrateur (non persisté). */
   public transient int bankOverride = -1;
   /** Dettes effacées par des faillites (information). */
   public long writtenOff;

   public Economy(Config cfg) {
      this.cfg = cfg;
      this.shopFunds = cfg.shopBudget;
      this.issued = cfg.shopBudget;
      this.rateMilli = Math.multiplyExact(cfg.parity, 1000L);
      if (cfg.shopBudget > 0L) {
         this.log.add(new Tx(0L, "ADMIN_ISSUE_SHOP", null, null, cfg.shopBudget, "budget initial"));
      }
   }

   // ------------------------------------------------------------------ utilitaires

   static long pos(long v, String what) {
      if (v <= 0L) {
         throw new EmeroException(what + " doit être positif.");
      }

      return v;
   }

   private void claim(String reqId) {
      if (reqId != null && !reqId.isEmpty()) {
         if (!this.seen.add(reqId)) {
            throw new EmeroException("Opération déjà traitée.");
         }

         if (this.seen.size() > SEEN_MAX) {
            Iterator<String> it = this.seen.iterator();
            it.next();
            it.remove();
         }
      }
   }

   void claimReq(String reqId) {
      this.claim(reqId);
   }

   void ensure(UUID p, long now) {
      if (this.accounts.putIfAbsent(p, 0L) == null) {
         this.created.put(p, now);
      }
   }

   public synchronized Profile profile(UUID p) {
      return this.profiles.computeIfAbsent(p, k -> new Profile());
   }

   public synchronized long balance(UUID p) {
      return this.accounts.getOrDefault(p, 0L);
   }

   public synchronized long minedEmeraldsAvailable(UUID p) {
      return this.profile(p).minedEmeraldsAvailable;
   }

   /** Enregistre uniquement les émeraudes effectivement présentes dans le butin d'un minerai miné. */
   public synchronized void recordMinedEmeralds(UUID p, long count, long now) {
      if (count <= 0L) return;
      Profile pr = this.profile(p);
      long available = Math.addExact(pr.minedEmeraldsAvailable, count);
      long total = Math.addExact(pr.minedEmeraldsTotal, count);
      pr.minedEmeraldsAvailable = available;
      pr.minedEmeraldsTotal = total;
      pr.lastSeen = Math.max(pr.lastSeen, now);
   }

   void credit(UUID p, long a, long now) {
      long next = Math.addExact(this.balance(p), a);
      this.ensure(p, now);
      this.accounts.put(p, next);
   }

   void debit(UUID p, long a) {
      long b = this.balance(p);
      if (b < a) {
         throw new EmeroException("Solde insuffisant (" + b + " < " + a + ").");
      }

      this.accounts.put(p, b - a);
   }

   public synchronized long circulating() {
      long s = 0L;

      for (long v : this.accounts.values()) {
         s = Math.addExact(s, v);
      }

      return s;
   }

   public synchronized long totalMoney() {
      long total = Math.addExact(this.circulating(), this.shopFunds);
      total = Math.addExact(total, this.bankFunds);
      return Math.addExact(total, this.extras.escrow);
   }

   public synchronized boolean invariantOk() {
      try {
         return this.totalMoney() == this.issued;
      } catch (ArithmeticException overflow) {
         return false;
      }
   }

   void rec(long now, String t, UUID a, UUID b, long amt, String n) {
      this.log.add(new Tx(now, t, a, b, amt, n));
   }

   static long clamp(long v, long lo, long hi) {
      return Math.max(lo, Math.min(hi, v));
   }

   static long ceilDiv(long a, long b) {
      if (b <= 0L || a < 0L) {
         throw new IllegalArgumentException("ceilDiv attend a >= 0 et b > 0");
      }
      return a / b + (a % b == 0L ? 0L : 1L);
   }

   /** Multiplication/division exacte avec saturation, pour les ratios monétaires configurables. */
   static long mulDiv(long a, long b, long divisor) {
      if (divisor == 0L) throw new ArithmeticException("division par zéro");
      BigInteger value = BigInteger.valueOf(a).multiply(BigInteger.valueOf(b)).divide(BigInteger.valueOf(divisor));
      if (value.compareTo(BigInteger.valueOf(Long.MAX_VALUE)) > 0) return Long.MAX_VALUE;
      if (value.compareTo(BigInteger.valueOf(Long.MIN_VALUE)) < 0) return Long.MIN_VALUE;
      return value.longValue();
   }

   public synchronized List<Tx> history(UUID p, int max) {
      List<Tx> out = new ArrayList<>();

      for (int i = this.log.size() - 1; i >= 0 && out.size() < max; i--) {
         Tx t = this.log.get(i);
         if (p.equals(t.a()) || p.equals(t.b())) {
            out.add(t);
         }
      }

      return out;
   }

   /** Sens d'une opération pour le joueur p : +1 entrée, -1 sortie, 0 neutre. */
   public static int direction(String type, boolean isA) {
      switch (type) {
         case "TRANSFER":
            return isA ? -1 : 1;
         case "DEPOSIT":
         case "SELL":
         case "LOAN":
         case "ADMIN_ISSUE":
         case "LEVEL_REWARD":
         case "LAND_SELL":
            return 1;
         case "WITHDRAW":
         case "BUY":
         case "REPAY":
         case "AUTO_REPAY":
         case "PENALTY":
         case "TAX":
         case "LAND_BUY":
            return -1;
         default:
            return 0;
      }
   }

   /** {entrées, sorties, dépôts, retraits} */
   public synchronized long[] totals(UUID p) {
      long in = 0L;
      long out = 0L;
      long dep = 0L;
      long wd = 0L;

      for (Tx t : this.log) {
         boolean a = p.equals(t.a());
         boolean b = p.equals(t.b());
         if (!a && !b) {
            continue;
         }

         String ty = t.type();
         if (ty.equals("TRANSFER")) {
            if (a) {
               out += t.amount();
            }

            if (b) {
               in += t.amount();
            }

            continue;
         }

         int d = direction(ty, a);
         if (d > 0) {
            in += t.amount();
            if (ty.equals("DEPOSIT")) {
               dep += t.amount();
            }
         } else if (d < 0) {
            out += t.amount();
            if (ty.equals("WITHDRAW")) {
               wd += t.amount();
            }
         }
      }

      return new long[]{in, out, dep, wd};
   }

   public synchronized void registerName(UUID p, String name) {
      this.names.put(p, name);
      this.ensure(p, System.currentTimeMillis());
      this.profile(p).lastSeen = System.currentTimeMillis();
   }

   public synchronized String nameOf(UUID p) {
      String n = this.names.get(p);
      return n != null ? n : p.toString().substring(0, 8);
   }

   public synchronized UUID findByName(String name) {
      for (Entry<UUID, String> e : this.names.entrySet()) {
         if (e.getValue().equalsIgnoreCase(name.trim())) {
            return e.getKey();
         }
      }

      return null;
   }

   public synchronized List<String> takeNotices(UUID p) {
      List<String> l = this.notices.remove(p);
      return l == null ? List.of() : l;
   }

   void notice(UUID p, String text) {
      List<String> l = this.notices.computeIfAbsent(p, k -> new ArrayList<>());
      l.add(text);
      if (l.size() > 50) {
         l.remove(0);
      }
   }

   // ------------------------------------------------------------------ accès : mobile / mot de passe

   private static final long DAY = 86400000L;

   public synchronized long mobileLeft(UUID p, long now) {
      Profile pr = this.profile(p);
      if (now - pr.mobileWindowStart >= DAY) {
         return this.cfg.mobileTransferCap;
      }

      return Math.max(0L, this.cfg.mobileTransferCap - pr.mobileSpent);
   }

   private void checkPasswordFormat(String pw) {
      if (pw == null || pw.length() < this.cfg.passMinLen) {
         throw new EmeroException("Le mot de passe doit faire au moins " + this.cfg.passMinLen + " caractères.");
      }

      if (pw.length() > 32) {
         throw new EmeroException("Le mot de passe est trop long (32 caractères maximum).");
      }

      for (int i = 0; i < pw.length(); i++) {
         if (Character.isISOControl(pw.charAt(i))) {
            throw new EmeroException("Le mot de passe contient un caractère interdit.");
         }
      }
   }

   /** Vérifie le mot de passe, avec verrouillage progressif après trop d'échecs. */
   public synchronized void checkPassword(UUID p, String pw, long now) {
      Profile pr = this.profile(p);
      if (!pr.hasPassword()) {
         throw new EmeroException("Aucun mot de passe défini : créez-en un.");
      }

      if (pr.lockedUntil > now) {
         throw new EmeroException("Compte verrouillé encore " + (pr.lockedUntil - now + 999L) / 1000L + " s après trop d'essais.");
      }

      if (Passwords.verify(pw == null ? "" : pw, pr.passSalt, pr.passHash)) {
         pr.failedAttempts = 0;
         return;
      }

      pr.failedAttempts++;
      if (pr.failedAttempts >= this.cfg.bankMaxAttempts) {
         pr.failedAttempts = 0;
         pr.lockedUntil = now + this.cfg.bankLockSec * 1000L;
         throw new EmeroException("Mot de passe incorrect : compte verrouillé " + this.cfg.bankLockSec + " s.");
      }

      throw new EmeroException("Mot de passe incorrect (" + (this.cfg.bankMaxAttempts - pr.failedAttempts) + " essai(s) restant(s)).");
   }

   /** Crée (ou change, si oldPw est fourni et correct) le mot de passe. */
   public synchronized void setPassword(UUID p, String oldPw, String newPw, long now) {
      Profile pr = this.profile(p);
      if (pr.hasPassword()) {
         this.checkPassword(p, oldPw, now);
      }

      this.checkPasswordFormat(newPw);
      pr.passSalt = Passwords.newSalt();
      pr.passHash = Passwords.hash(newPw, pr.passSalt);
      pr.failedAttempts = 0;
      pr.lockedUntil = 0L;
   }

   public synchronized void resetPassword(UUID p) {
      Profile pr = this.profile(p);
      pr.passSalt = "";
      pr.passHash = "";
      pr.failedAttempts = 0;
      pr.lockedUntil = 0L;
   }

   // ------------------------------------------------------------------ virements / dépôts / retraits

   public synchronized void transfer(String req, UUID from, UUID to, long amt, long now) {
      this.transfer(req, from, to, amt, now, false);
   }

   /** mobile = true : depuis la touche K, soumis au plafond sur 24 h. */
   public synchronized void transfer(String req, UUID from, UUID to, long amt, long now, boolean mobile) {
      pos(amt, "Le montant");
      if (from.equals(to)) {
         throw new EmeroException("Impossible de s'envoyer de l'argent à soi-même.");
      }

      if (this.balance(from) < amt) {
         throw new EmeroException("Solde insuffisant.");
      }
      // Vérifier le solde du destinataire avant de débiter l'émetteur : un overflow ne
      // doit jamais laisser un virement à moitié exécuté.
      Math.addExact(this.balance(to), amt);

      Profile pr = this.profile(from);
      long nextMobileSpent = pr.mobileSpent;
      if (mobile) {
         if (now - pr.mobileWindowStart >= DAY) {
            pr.mobileWindowStart = now;
            pr.mobileSpent = 0L;
         }

         long left = this.cfg.mobileTransferCap - pr.mobileSpent;
         nextMobileSpent = Math.addExact(pr.mobileSpent, amt);
         if (amt > left) {
            throw new EmeroException(
               "Plafond de virements mobile atteint (reste " + Money.format(Math.max(0L, left), this.cfg.symbol) + " sur 24 h) : utilisez un terminal bancaire."
            );
         }
      }

      this.claim(req);
      if (mobile) {
         pr.mobileSpent = nextMobileSpent;
      }

      this.debit(from, amt);
      this.credit(to, amt, now);
      this.rec(now, "TRANSFER", from, to, amt, "");
      this.notice(to, "Vous avez reçu " + Money.format(amt, this.cfg.symbol) + " de " + this.nameOf(from) + ".");
   }

   // --- cours de l'émeraude

   /** Valeur moyenne arrondie d'une émeraude, exprimée en Émeri entiers. */
   public synchronized long emeraldMid() {
      return Math.max(1L, (this.rateMilli + 500L) / 1000L);
   }

   /** Valeur créditée au joueur lorsqu'il vend une émeraude à la banque. */
   public synchronized long emeraldSell() {
      long spread = clamp(this.cfg.emeraldSpreadBps, 0L, 5000L);
      return Math.max(1L, mulDiv(this.rateMilli, 10000L - spread, 10000000L));
   }

   /** Coût payé par le joueur lorsqu'il achète une émeraude à la banque. */
   public synchronized long emeraldBuy() {
      long spread = clamp(this.cfg.emeraldSpreadBps, 0L, 5000L);
      // L'arrondi supérieur empêche un retrait de coûter moins que le cours vendeur.
      BigInteger raw = BigInteger.valueOf(this.rateMilli).multiply(BigInteger.valueOf(10000L + spread));
      BigInteger divisor = BigInteger.valueOf(10000000L);
      BigInteger buy = raw.add(divisor).subtract(BigInteger.ONE).divide(divisor);
      return Math.max(1L, buy.min(BigInteger.valueOf(Long.MAX_VALUE)).longValue());
   }

   public synchronized void deposit(String req, UUID p, long count, long now) {
      pos(count, "Le nombre d'émeraudes");
      Profile pr = this.profile(p);
      if (this.cfg.minedEmeraldsOnly != 0L && pr.minedEmeraldsAvailable < count) {
         throw new EmeroException("Dépôt refusé : seules les émeraudes réellement minées sont éligibles (" + pr.minedEmeraldsAvailable + " disponible(s)).");
      }

      long unit = this.emeraldSell();
      long m = Math.multiplyExact(count, unit);
      long nextEmeralds = Math.addExact(this.emeralds, count);
      long nextIssued = Math.addExact(this.issued, m);
      long nextBalance = Math.addExact(this.balance(p), m);
      this.claim(req);
      if (this.cfg.minedEmeraldsOnly != 0L) {
         pr.minedEmeraldsAvailable -= count;
      }
      this.emeralds = nextEmeralds;
      this.credit(p, m, now); // le solde a été prévalidé ci-dessus
      this.issued = nextIssued;
      this.rec(now, "DEPOSIT", p, null, m, count + " émeraude(s) à " + unit);
   }

   public synchronized void withdraw(String req, UUID p, long count, long now) {
      pos(count, "Le nombre d'émeraudes");
      long unit = this.emeraldBuy();
      long m = Math.multiplyExact(count, unit);
      if (this.balance(p) < m) {
         throw new EmeroException("Solde insuffisant (" + Money.format(m, this.cfg.symbol) + " nécessaires).");
      }

      if (this.emeralds < count) {
         throw new EmeroException("Réserves d'émeraudes insuffisantes (" + this.emeralds + " disponibles).");
      }

      Profile pr = this.profile(p);
      long nextWindowStart = pr.wdWindowStart;
      long nextWindowCount = pr.wdCount;
      if (this.bankState >= 2) {
         if (now - nextWindowStart >= DAY) {
            nextWindowStart = now;
            nextWindowCount = 0L;
         }

         nextWindowCount = Math.addExact(nextWindowCount, count);
         if (nextWindowCount > this.cfg.crisisWithdrawLimit) {
            throw new EmeroException(
               "Banque en crise : retraits limités à " + this.cfg.crisisWithdrawLimit + " émeraude(s) par 24 h (déjà " + pr.wdCount + ")."
            );
         }
      }

      long nextIssued = Math.subtractExact(this.issued, m);
      long nextEmeralds = Math.subtractExact(this.emeralds, count);
      long nextBalance = Math.subtractExact(this.balance(p), m);
      this.claim(req);
      if (this.bankState >= 2) {
         pr.wdWindowStart = nextWindowStart;
         pr.wdCount = nextWindowCount;
      }

      this.accounts.put(p, nextBalance);
      this.emeralds = nextEmeralds;
      this.issued = nextIssued;
      this.rec(now, "WITHDRAW", p, null, m, count + " émeraude(s) à " + unit);
   }

   public synchronized void adminIssue(UUID target, long amt, String reason, long now) {
      this.adminIssue(target, amt, reason, now, false);
   }

   /** toBank : crédite le trésor de la banque (sinon la caisse de la boutique si target == null). */
   public synchronized void adminIssue(UUID target, long amt, String reason, long now, boolean toBank) {
      pos(amt, "Le montant");
      long nextIssued = Math.addExact(this.issued, amt);
      if (target == null) {
         if (toBank) {
            this.bankFunds = Math.addExact(this.bankFunds, amt);
         } else {
            this.shopFunds = Math.addExact(this.shopFunds, amt);
         }
      } else {
         Math.addExact(this.balance(target), amt);
         this.credit(target, amt, now);
      }

      this.issued = nextIssued;
      this.rec(now, "ADMIN_ISSUE", target, null, amt, reason);
   }

   // ------------------------------------------------------------------ marché

   /** Facteur d'inflation en bps (10000 = prix normaux). */
   public synchronized long inflationFactor() {
      return 10000L + Math.max(0L, this.inflationBps);
   }

   private long marketMidMilli(Item i) {
      long inflation = this.inflationFactor();
      long event = Math.max(0L, Experimental.eventBps(this, i));
      return mulDiv(mulDiv(i.midMilli, inflation, 10000L), event, 10000L);
   }

   private static long ceilMulDiv(long a, long b, long divisor) {
      if (a < 0L || b < 0L || divisor <= 0L) throw new IllegalArgumentException("ratios positifs attendus");
      BigInteger product = BigInteger.valueOf(a).multiply(BigInteger.valueOf(b));
      BigInteger d = BigInteger.valueOf(divisor);
      BigInteger result = product.add(d).subtract(BigInteger.ONE).divide(d);
      return result.min(BigInteger.valueOf(Long.MAX_VALUE)).longValue();
   }

   public synchronized long buyPrice(Item i) {
      long spread = clamp(this.cfg.spreadBps, 0L, 5000L);
      return Math.max(1L, ceilMulDiv(this.marketMidMilli(i), 10000L + spread, 10000000L));
   }

   public synchronized long sellPrice(Item i) {
      long spread = clamp(this.cfg.spreadBps, 0L, 5000L);
      return Math.max(0L, mulDiv(this.marketMidMilli(i), 10000L - spread, 10000000L));
   }

   private Item item(String id) {
      if (id.equals(Catalog.EMERALD)) {
         throw new EmeroException("L'émeraude est la monnaie : utilisez le terminal bancaire.");
      }

      Item i = this.items.get(id);
      if (i == null) {
         throw new EmeroException("Objet non configuré : " + id);
      }

      return i;
   }

   public synchronized long buy(String req, UUID p, String id, long qty, long now) {
      Item i = this.item(id);
      pos(qty, "La quantité");
      Jobs.check(this, p, id);
      if (i.stock < qty) {
         throw new EmeroException("Stock insuffisant (" + i.stock + ").");
      }

      long total = Math.multiplyExact(this.buyPrice(i), qty);
      if (this.balance(p) < total) {
         throw new EmeroException("Solde insuffisant.");
      }

      // Prévalider tous les compteurs avant de consommer l'identifiant de requête ou
      // de modifier le moindre solde : l'achat est appliqué en bloc.
      long nextBalance = Math.subtractExact(this.balance(p), total);
      long nextShopFunds = Math.addExact(this.shopFunds, total);
      long nextStock = Math.subtractExact(i.stock, qty);
      long nextFlow = Math.addExact(i.flow, qty);
      this.claim(req);
      this.accounts.put(p, nextBalance);
      this.shopFunds = nextShopFunds;
      i.stock = nextStock;
      i.flow = nextFlow;
      this.reprice(i, this.cfg.tradeStepBps);
      this.rec(now, "BUY", p, null, total, qty + "x " + id);
      return total;
   }

   /** Montant net perçu par le joueur pour une vente (après taxe de vente). */
   public synchronized long sellNet(Item i, long qty) {
      pos(qty, "La quantité");
      long gross = Math.multiplyExact(this.sellPrice(i), qty);
      long fee = mulDiv(gross, clamp(this.cfg.saleFeeBps, 0L, 10000L), 10000L);
      return Math.subtractExact(gross, fee);
   }

   public synchronized long sell(String req, UUID p, String id, long qty, long now) {
      Item i = this.item(id);
      pos(qty, "La quantité");
      long gross = Math.multiplyExact(this.sellPrice(i), qty);
      long fee = mulDiv(gross, clamp(this.cfg.saleFeeBps, 0L, 10000L), 10000L);
      long net = Math.subtractExact(gross, fee);

      // Calculer les soldes finaux avant la mutation. Cela évite une vente partielle
      // si la trésorerie, le stock ou le compte du joueur atteint la limite d'un long.
      long nextPlayerBalance = Math.addExact(this.balance(p), net);
      long nextShopFunds = this.shopFunds;
      long nextBankFunds = this.bankFunds;
      if (nextShopFunds < gross) {
         long need = Math.subtractExact(gross, nextShopFunds);
         long available = mulDiv(nextBankFunds, clamp(this.cfg.shopRefinancePct, 0L, 100L), 100L);
         if (available < need) {
            throw new EmeroException("La boutique n'a pas le budget pour cet achat.");
         }
         nextBankFunds = Math.subtractExact(nextBankFunds, need);
         nextShopFunds = Math.addExact(nextShopFunds, need);
      }
      nextShopFunds = Math.subtractExact(nextShopFunds, gross);
      nextBankFunds = Math.addExact(nextBankFunds, fee);
      long nextStock = Math.addExact(i.stock, qty);
      long nextFlow = Math.subtractExact(i.flow, qty);

      this.claim(req);
      this.ensure(p, now);
      this.accounts.put(p, nextPlayerBalance);
      this.shopFunds = nextShopFunds;
      this.bankFunds = nextBankFunds;
      i.stock = nextStock;
      i.flow = nextFlow;
      this.reprice(i, this.cfg.tradeStepBps);
      this.rec(now, "SELL", p, null, net, qty + "x " + id + (fee > 0L ? " (taxe " + fee + ")" : ""));
      return net;
   }

   /** Vente de ressources par un membre au nom de son entreprise : le produit va dans la trésorerie sociale. */
   public synchronized long sellToCompany(String req, UUID seller, long companyId, String id, long qty, long now) {
      Item i = this.item(id);
      pos(qty, "La quantité");
      this.extras.requireCompanyMember(this, companyId, seller);
      Extras.Company company = this.extras.company(companyId);

      long gross = Math.multiplyExact(this.sellPrice(i), qty);
      long fee = mulDiv(gross, clamp(this.cfg.saleFeeBps, 0L, 10000L), 10000L);
      long net = Math.subtractExact(gross, fee);
      long nextCompanyFunds = Math.addExact(company.treasury, net);
      long nextEscrow = Math.addExact(this.extras.escrow, net);
      long nextShopFunds = this.shopFunds;
      long nextBankFunds = this.bankFunds;
      if (nextShopFunds < gross) {
         long need = Math.subtractExact(gross, nextShopFunds);
         long available = mulDiv(nextBankFunds, clamp(this.cfg.shopRefinancePct, 0L, 100L), 100L);
         if (available < need) {
            throw new EmeroException("La boutique n'a pas le budget pour cet achat.");
         }
         nextBankFunds = Math.subtractExact(nextBankFunds, need);
         nextShopFunds = Math.addExact(nextShopFunds, need);
      }
      nextShopFunds = Math.subtractExact(nextShopFunds, gross);
      nextBankFunds = Math.addExact(nextBankFunds, fee);
      long nextStock = Math.addExact(i.stock, qty);
      long nextFlow = Math.subtractExact(i.flow, qty);
      long nextRevenue = Math.addExact(company.lifetimeRevenue, net);

      this.claim(req);
      company.treasury = nextCompanyFunds;
      company.lifetimeRevenue = nextRevenue;
      this.extras.escrow = nextEscrow;
      this.shopFunds = nextShopFunds;
      this.bankFunds = nextBankFunds;
      i.stock = nextStock;
      i.flow = nextFlow;
      this.reprice(i, this.cfg.tradeStepBps);
      this.rec(now, "COMPANY_SELL", seller, null, net, "entreprise #" + companyId + " · " + qty + "x " + id);
      return net;
   }

   public synchronized long targetMilli(Item i) {
      long stockAdj = clamp((i.target - i.stock) * 10000L / i.target, -10000L, 10000L) * i.stockSensBps / 10000L;
      long demandAdj = clamp(i.flow * 10000L / i.target, -10000L, 10000L) * i.demandSensBps / 10000L;
      long supplyAdj = clamp(
         (this.circulating() * 10000L / this.cfg.baselineSupply - 10000L) * this.cfg.supplySensBps / 10000L, 0L, this.cfg.maxSupplyAdjBps
      );
      return clamp(i.base * 1000L * (10000L + stockAdj + demandAdj + supplyAdj) / 10000L, i.min * 1000L, i.max * 1000L);
   }

   public synchronized long targetPrice(Item i) {
      return this.targetMilli(i) / 1000L;
   }

   private void reprice(Item i, long stepBps) {
      long diff = this.targetMilli(i) - i.midMilli;
      long step = Math.max(1L, i.midMilli * stepBps / 10000L);
      i.midMilli = clamp(i.midMilli + clamp(diff, -step, step), i.min * 1000L, i.max * 1000L);
      i.mid = (i.midMilli + 500L) / 1000L;
   }

   /**
    * Le cours suit l'indice pondéré du panier de marchandises. À l'indice 100, il vaut
    * la parité nominale ; il est borné et lissé pour éviter les variations brutales.
    */
   private void updateRate() {
      long index = this.priceIndex();
      long weight = clamp(this.cfg.emeraldIndexWeightBps, 0L, 30000L);
      long swing = clamp(this.cfg.emeraldMaxSwingBps, 0L, 8000L);
      long deviation = index - 10000L;
      long adjustment = mulDiv(deviation, weight, 10000L);
      adjustment = clamp(adjustment, -swing, swing);
      long factor = 10000L + adjustment;
      long baseMilli = Math.multiplyExact(Math.max(1L, this.cfg.parity), 1000L);
      long target = Math.max(1L, mulDiv(baseMilli, factor, 10000L));
      long stepBps = clamp(this.cfg.emeraldMaxStepBps, 1L, 10000L);
      long step = Math.max(1L, mulDiv(Math.max(1L, this.rateMilli), stepBps, 10000L));
      long diff = target - this.rateMilli;
      this.rateMilli = diff > 0L
         ? this.rateMilli + Math.min(diff, step)
         : this.rateMilli - Math.min(-diff, step);
   }

   public synchronized void updatePrices(long now) {
      boolean rec = this.indexHist.isEmpty() || now - this.indexHist.get(this.indexHist.size() - 1)[0] >= this.cfg.historyIntervalMs;

      for (Item i : this.items.values()) {
         this.reprice(i, this.cfg.maxStepBps);
         i.flow = i.flow * this.cfg.flowKeepPct / 100L;
         if (rec) {
            i.hist.add(new long[]{now, this.buyPrice(i), this.sellPrice(i), i.stock});
            i.hist.removeIf(h -> h[0] < now - this.cfg.historyRetentionMs);
         }
      }

      Bankruptcy.inflate(this, now);
      this.updateRate();
      Land.decayDemand(this, now);
      if (rec) {
         this.indexHist.add(new long[]{now, this.priceIndex()});
         this.supplyHist.add(new long[]{now, this.circulating()});
         this.loanHist.add(new long[]{now, this.outstandingPrincipal()});
         this.reserveHist.add(new long[]{now, this.emeralds});
         this.rateHist.add(new long[]{now, this.emeraldMid()});

         for (List<long[]> L : List.of(this.indexHist, this.supplyHist, this.loanHist, this.reserveHist, this.rateHist)) {
            L.removeIf(h -> h[0] < now - this.cfg.historyRetentionMs);
         }
      }
   }

   public synchronized long priceIndex() {
      BigInteger num = BigInteger.ZERO;
      BigInteger den = BigInteger.ZERO;

      for (Item i : this.items.values()) {
         if (i.weight > 0L && i.base > 0L && i.midMilli > 0L) {
            BigInteger w = BigInteger.valueOf(i.weight);
            num = num.add(w.multiply(BigInteger.valueOf(i.midMilli)));
            den = den.add(w.multiply(BigInteger.valueOf(i.base)).multiply(BigInteger.valueOf(1000L)));
         }
      }

      if (den.signum() == 0) return 10000L;
      BigInteger result = num.multiply(BigInteger.valueOf(this.inflationFactor())).divide(den);
      return result.compareTo(BigInteger.valueOf(Long.MAX_VALUE)) > 0 ? Long.MAX_VALUE : result.longValue();
   }

   // ------------------------------------------------------------------ prêts

   public synchronized long outstandingPrincipal() {
      long s = 0L;

      for (Loan l : this.loans.values()) {
         s += l.principalRemaining;
      }

      return s;
   }

   public synchronized long playerDebt(UUID p) {
      long s = 0L;

      for (Loan l : this.loans.values()) {
         if (l.owner.equals(p)) {
            s += l.principalRemaining;
         }
      }

      return s;
   }

   /** Montant total encore dû (principal + intérêts + pénalités) par le joueur. */
   public synchronized long playerOwed(UUID p) {
      long s = 0L;

      for (Loan l : this.loans.values()) {
         if (l.owner.equals(p) && l.status != Loan.Status.PAID) {
            s += l.owed();
         }
      }

      return s;
   }

   public synchronized long effectiveLoanRateBps() {
      return this.cfg.loanRateBps + (this.bankState >= 1 ? this.cfg.tensionRateAddBps : 0L);
   }

   public synchronized long loanCapacity(UUID p) {
      if (this.bankState >= 2 || this.profile(p).bankrupt(System.currentTimeMillis())) {
         return 0L;
      }

      long reserveValue = mulDiv(this.emeralds, this.emeraldMid(), 1L);
      long fractional = mulDiv(reserveValue, 100L, this.cfg.reserveRatioPct) - this.outstandingPrincipal();
      long global = this.cfg.globalLoanCap - this.outstandingPrincipal();
      long player = this.cfg.playerLoanCap - this.playerDebt(p);
      return Math.max(0L, Math.min(fractional, Math.min(global, player)));
   }

   public long totalToRepay(long principal) {
      return Math.addExact(principal, mulDiv(principal, this.effectiveLoanRateBps(), 10000L));
   }

   public synchronized Loan requestLoan(String req, UUID p, long principal, int n, long now) {
      pos(principal, "Le montant");
      if (this.bankState >= 2) {
         throw new EmeroException("Prêts suspendus : la banque est en crise de liquidités.");
      }

      if (this.profile(p).bankrupt(now)) {
         throw new EmeroException("Vous êtes en faillite : aucun prêt avant votre réhabilitation.");
      }

      if (n < 1 || n > this.cfg.maxInstallments) {
         throw new EmeroException("Durée invalide (1 à " + this.cfg.maxInstallments + " échéances).");
      }

      if (principal > this.loanCapacity(p)) {
         throw new EmeroException("Capacité de prêt insuffisante (max " + this.loanCapacity(p) + ").");
      }

      long interest = mulDiv(principal, this.effectiveLoanRateBps(), 10000L);
      long total = Math.addExact(principal, interest);
      long installment = ceilDiv(total, n);
      long nextIssued = Math.addExact(this.issued, principal);
      long nextBalance = Math.addExact(this.balance(p), principal);
      long loanId = this.nextLoanId;
      long nextLoanId = Math.addExact(loanId, 1L);
      this.claim(req);
      Loan l = new Loan();
      l.id = loanId;
      l.owner = p;
      l.principal = principal;
      l.principalRemaining = principal;
      l.interestRemaining = interest;
      l.installments = n;
      l.installmentAmt = installment;
      l.startMs = now;
      l.intervalMs = this.cfg.installmentIntervalMs;
      this.ensure(p, now);
      this.accounts.put(p, nextBalance);
      this.nextLoanId = nextLoanId;
      this.loans.put(l.id, l);
      this.issued = nextIssued;
      this.rec(now, "LOAN", p, null, principal, "prêt #" + l.id + " à rembourser " + (principal + interest));
      return l;
   }

   /** Impute un règlement sur le prêt (sans mouvement d'argent). */
   void settle(Loan l, long amt) {
      long pi = Math.min(amt, l.interestRemaining);
      long principalPaid = Math.min(Math.subtractExact(amt, pi), l.principalRemaining);
      long nextInterestRemaining = Math.subtractExact(l.interestRemaining, pi);
      long nextInterestPaid = Math.addExact(l.interestPaid, pi);
      long nextPrincipalRemaining = Math.subtractExact(l.principalRemaining, principalPaid);
      long nextPaidTotal = Math.addExact(l.paidTotal, amt);
      l.interestRemaining = nextInterestRemaining;
      l.interestPaid = nextInterestPaid;
      l.principalRemaining = nextPrincipalRemaining;
      l.paidTotal = nextPaidTotal;
      if (l.owed() == 0L) {
         l.status = Loan.Status.PAID;
         l.lateSince = 0L;
      }
   }

   void pay(Loan l, long amt, long now, String type) {
      long nextBankFunds = Math.addExact(this.bankFunds, amt);
      // Prévalider les champs mis à jour par settle() avant le débit du joueur.
      Math.addExact(l.interestPaid, Math.min(amt, l.interestRemaining));
      Math.addExact(l.paidTotal, amt);
      this.debit(l.owner, amt);
      this.bankFunds = nextBankFunds;
      this.settle(l, amt);
      this.rec(now, type, l.owner, null, amt, "prêt #" + l.id);
   }

   public synchronized void repay(String req, UUID p, long loanId, long amt, long now) {
      Loan l = this.loans.get(loanId);
      if (l == null || !l.owner.equals(p)) {
         throw new EmeroException("Prêt introuvable.");
      }

      if (l.status == Loan.Status.PAID) {
         throw new EmeroException("Prêt déjà remboursé.");
      }

      pos(amt, "Le montant");
      amt = Math.min(amt, l.owed());
      if (this.balance(p) < amt) {
         throw new EmeroException("Solde insuffisant.");
      }

      this.claim(req);
      this.pay(l, amt, now, "REPAY");
      if (l.status == Loan.Status.LATE && l.expected(this.dueCount(l, now)) <= l.paidTotal) {
         l.status = Loan.Status.ACTIVE;
         l.lateSince = 0L;
      }
   }

   private int dueCount(Loan l, long t) {
      return (int)clamp((t - l.startMs) / l.intervalMs, 0L, l.installments);
   }

   public synchronized void processLoans(long now) {
      for (Loan l : this.loans.values()) {
         if (l.status == Loan.Status.PAID) {
            continue;
         }

         long short1 = l.expected(this.dueCount(l, now)) - l.paidTotal;
         if (short1 > 0L) {
            long a = Math.min(Math.min(short1, this.balance(l.owner)), l.owed());
            if (a > 0L) {
               this.pay(l, a, now, "AUTO_REPAY");
            }
         }

         int kLate = (int)clamp((now - this.cfg.graceMs - l.startMs) / l.intervalMs, 0L, l.installments);
         if (l.status != Loan.Status.PAID && kLate > l.penalizedUpTo) {
            if (l.expected(kLate) > l.paidTotal) {
               long room = l.principal * this.cfg.maxPenaltyBps / 10000L - l.penalties;
               long pen = Math.max(0L, Math.min(room, l.installmentAmt * this.cfg.penaltyBps / 10000L));
               l.penalties += pen;
               l.interestRemaining += pen;
               l.status = Loan.Status.LATE;
               if (l.lateSince == 0L) {
                  l.lateSince = now;
               }

               if (pen > 0L) {
                  this.rec(now, "PENALTY", l.owner, null, pen, "prêt #" + l.id);
               }
            }

            l.penalizedUpTo = kLate;
         } else if (l.status == Loan.Status.LATE && l.expected(this.dueCount(l, now)) <= l.paidTotal) {
            l.status = Loan.Status.ACTIVE;
            l.lateSince = 0L;
         }

         if (l.status == Loan.Status.LATE && l.lateSince == 0L) {
            l.lateSince = now;
         }
      }
   }

   public synchronized List<Loan> lateLoans() {
      List<Loan> r = new ArrayList<>();

      for (Loan l : this.loans.values()) {
         if (l.status == Loan.Status.LATE) {
            r.add(l);
         }
      }

      return r;
   }

   // ------------------------------------------------------------------ sous-systèmes 1.1.0 (délégués)

   public synchronized void processTaxes(long now) {
      Land.processTaxes(this, now);
   }

   public synchronized void processBankruptcies(long now) {
      Bankruptcy.process(this, now);
   }

   /** Tâches périodiques complètes (prix, prêts, taxes, faillites). */
   public synchronized void periodic(long now) {
      this.updatePrices(now);
      this.processLoans(now);
      this.processTaxes(now);
      this.processBankruptcies(now);
      this.broadcasts.addAll(Experimental.tick(this, now, this.rnd));
      this.broadcasts.addAll(this.extras.tick(this, now, this.rnd));
   }

   /** Annonces expérimentales en attente (le calque Minecraft les diffuse). */
   public synchronized List<String> drainBroadcasts() {
      List<String> r = new ArrayList<>(this.broadcasts);
      this.broadcasts.clear();
      return r;
   }

   // ------------------------------------------------------------------ persistance

   private static void writeStrs(DataOutputStream o, Iterable<String> it, int n) throws IOException {
      o.writeInt(n);

      for (String s : it) {
         o.writeUTF(s);
      }
   }

   public synchronized void save(Path file) throws IOException {
      Path tmp = file.resolveSibling(file.getFileName() + ".tmp");

      try (DataOutputStream o = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))) {
         o.writeInt(SAVE_VERSION);
         o.writeLong(this.emeralds);
         o.writeLong(this.shopFunds);
         o.writeLong(this.bankFunds);
         o.writeLong(this.issued);
         o.writeLong(this.nextLoanId);
         o.writeInt(this.accounts.size());

         for (Entry<UUID, Long> e : this.accounts.entrySet()) {
            o.writeUTF(e.getKey().toString());
            o.writeLong(e.getValue());
            o.writeLong(this.created.getOrDefault(e.getKey(), 0L));
         }

         o.writeInt(this.items.size());

         for (Item i : this.items.values()) {
            o.writeUTF(i.id);
            o.writeUTF(i.name);
            o.writeUTF(i.category);

            for (long v : new long[]{i.base, i.min, i.max, i.target, i.stockSensBps, i.demandSensBps, i.weight, i.stock, i.mid, i.flow}) {
               o.writeLong(v);
            }

            o.writeInt(i.hist.size());

            for (long[] h : i.hist) {
               for (long v : h) {
                  o.writeLong(v);
               }
            }
         }

         o.writeInt(this.loans.size());

         for (Loan l : this.loans.values()) {
            o.writeUTF(l.owner.toString());
            o.writeInt(l.installments);
            o.writeInt(l.penalizedUpTo);
            o.writeUTF(l.status.name());

            for (long v : new long[]{
               l.id, l.principal, l.principalRemaining, l.interestRemaining, l.interestPaid, l.penalties, l.paidTotal, l.installmentAmt, l.startMs, l.intervalMs
            }) {
               o.writeLong(v);
            }
         }

         o.writeInt(this.log.size());

         for (Tx t : this.log) {
            o.writeLong(t.time());
            o.writeUTF(t.type());
            o.writeUTF(t.a() == null ? "" : t.a().toString());
            o.writeUTF(t.b() == null ? "" : t.b().toString());
            o.writeLong(t.amount());
            o.writeUTF(t.note());
         }

         for (List<long[]> L : List.of(this.indexHist, this.supplyHist, this.loanHist, this.reserveHist)) {
            o.writeInt(L.size());

            for (long[] h : L) {
               o.writeLong(h[0]);
               o.writeLong(h[1]);
            }
         }

         writeStrs(o, this.seen, this.seen.size());
         o.writeInt(this.names.size());

         for (Entry<UUID, String> e : this.names.entrySet()) {
            o.writeUTF(e.getKey().toString());
            o.writeUTF(e.getValue());
         }

         o.writeInt(this.notices.size());

         for (Entry<UUID, List<String>> e : this.notices.entrySet()) {
            o.writeUTF(e.getKey().toString());
            writeStrs(o, e.getValue(), e.getValue().size());
         }

         // ---- extension 1.1.0 ----
         o.writeLong(this.rateMilli);
         o.writeInt(this.rateHist.size());

         for (long[] h : this.rateHist) {
            o.writeLong(h[0]);
            o.writeLong(h[1]);
         }

         o.writeLong(this.landDemandBps);
         o.writeLong(this.lastDemandMs);
         o.writeLong(this.lastTaxMs);
         o.writeLong(this.writtenOff);
         o.writeInt(this.bankState);
         o.writeInt(this.loans.size());

         for (Loan l : this.loans.values()) {
            o.writeLong(l.id);
            o.writeLong(l.lateSince);
         }

         o.writeInt(this.profiles.size());

         for (Entry<UUID, Profile> e : this.profiles.entrySet()) {
            Profile p = e.getValue();
            o.writeUTF(e.getKey().toString());
            o.writeLong(p.xpCenti);
            o.writeInt(p.level);
            o.writeUTF(p.passSalt);
            o.writeUTF(p.passHash);
            o.writeInt(p.failedAttempts);

            for (long v : new long[]{p.lockedUntil, p.mobileWindowStart, p.mobileSpent, p.wdWindowStart, p.wdCount, p.taxArrears, p.bankruptUntil, p.lastSeen}) {
               o.writeLong(v);
            }

            o.writeInt(p.missedPeriods);
            o.writeInt(p.bankruptCount);
            writeStrs(o, p.discovered, p.discovered.size());
         }

         o.writeInt(this.claims.size());

         for (Claim c : this.claims.values()) {
            o.writeUTF(c.key.dim());
            o.writeInt(c.key.x());
            o.writeInt(c.key.z());
            o.writeUTF(c.owner.toString());
            o.writeLong(c.boughtMs);
            o.writeLong(c.paid);
            o.writeInt(c.publicFlags);
            o.writeInt(c.trustedFlags);
            o.writeBoolean(c.explosions);
            o.writeInt(c.trusted.size());

            for (UUID u : c.trusted) {
               o.writeUTF(u.toString());
            }
         }

         // ---- extension 1.2.0 ----
         o.writeLong(this.inflationBps);
         o.writeLong(this.lastInflMs);
         o.writeInt(this.itemReq.size());

         for (Entry<String, String> r : this.itemReq.entrySet()) {
            o.writeUTF(r.getKey());
            o.writeUTF(r.getValue());
         }

         int withJobs = 0;

         for (Profile p : this.profiles.values()) {
            if (!p.jobXp.isEmpty()) {
               withJobs++;
            }
         }

         o.writeInt(withJobs);

         for (Entry<UUID, Profile> en : this.profiles.entrySet()) {
            Profile p = en.getValue();
            if (!p.jobXp.isEmpty()) {
               o.writeUTF(en.getKey().toString());
               o.writeInt(p.jobXp.size());

               for (Entry<String, Long> j : p.jobXp.entrySet()) {
                  o.writeUTF(j.getKey());
                  o.writeLong(j.getValue());
                  o.writeInt(p.jobLevel.getOrDefault(j.getKey(), 0));
               }
            }
         }
         byte[] xb = this.extras.serialize();
         o.writeInt(xb.length);
         o.write(xb);

         // Extension 3.0 : compteur persistant des émeraudes issues du minage.
         int miners = 0;
         for (Profile p : this.profiles.values()) {
            if (p.minedEmeraldsTotal > 0L || p.minedEmeraldsAvailable > 0L) miners++;
         }
         o.writeInt(miners);
         for (Entry<UUID, Profile> en : this.profiles.entrySet()) {
            Profile p = en.getValue();
            if (p.minedEmeraldsTotal > 0L || p.minedEmeraldsAvailable > 0L) {
               o.writeUTF(en.getKey().toString());
               o.writeLong(p.minedEmeraldsTotal);
               o.writeLong(p.minedEmeraldsAvailable);
            }
         }
      }

      Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
   }

   public static Economy load(Path file, Config cfg) throws IOException {
      try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
         int version = in.readInt();
         if (version < 3 || version > SAVE_VERSION) {
            throw new IOException("Version de sauvegarde inconnue : " + version);
         }

         Economy e = new Economy(cfg);
         e.log.clear();
         e.emeralds = in.readLong();
         e.shopFunds = in.readLong();
         e.bankFunds = in.readLong();
         e.issued = in.readLong();
         e.nextLoanId = in.readLong();
         int n = in.readInt();

         while (n-- > 0) {
            UUID u = UUID.fromString(in.readUTF());
            e.accounts.put(u, in.readLong());
            e.created.put(u, in.readLong());
         }

         int nx = in.readInt();

         while (nx-- > 0) {
            Item i = new Item(in.readUTF(), in.readUTF(), in.readUTF(), 1L, 1L, 0L);
            i.base = in.readLong();
            i.min = in.readLong();
            i.max = in.readLong();
            i.target = in.readLong();
            i.stockSensBps = in.readLong();
            i.demandSensBps = in.readLong();
            i.weight = in.readLong();
            i.stock = in.readLong();
            i.mid = in.readLong();
            i.flow = in.readLong();
            i.midMilli = i.mid * 1000L;
            int h = in.readInt();

            while (h-- > 0) {
               i.hist.add(new long[]{in.readLong(), in.readLong(), in.readLong(), in.readLong()});
            }

            e.items.put(i.id, i);
         }

         // Migration 1.1.0 : l'émeraude n'est plus une marchandise.
         e.items.remove(Catalog.EMERALD);
         int nl = in.readInt();

         while (nl-- > 0) {
            Loan l = new Loan();
            l.owner = UUID.fromString(in.readUTF());
            l.installments = in.readInt();
            l.penalizedUpTo = in.readInt();
            l.status = Loan.Status.valueOf(in.readUTF());
            l.id = in.readLong();
            l.principal = in.readLong();
            l.principalRemaining = in.readLong();
            l.interestRemaining = in.readLong();
            l.interestPaid = in.readLong();
            l.penalties = in.readLong();
            l.paidTotal = in.readLong();
            l.installmentAmt = in.readLong();
            l.startMs = in.readLong();
            l.intervalMs = in.readLong();
            e.loans.put(l.id, l);
         }

         int nt = in.readInt();

         while (nt-- > 0) {
            long t = in.readLong();
            String ty = in.readUTF();
            String a = in.readUTF();
            String b = in.readUTF();
            long am = in.readLong();
            String no = in.readUTF();
            e.log.add(new Tx(t, ty, a.isEmpty() ? null : UUID.fromString(a), b.isEmpty() ? null : UUID.fromString(b), am, no));
         }

         for (List<long[]> L : List.of(e.indexHist, e.supplyHist, e.loanHist, e.reserveHist)) {
            int k = in.readInt();

            while (k-- > 0) {
               L.add(new long[]{in.readLong(), in.readLong()});
            }
         }

         int ns = in.readInt();

         while (ns-- > 0) {
            e.seen.add(in.readUTF());
         }

         int nn = in.readInt();

         while (nn-- > 0) {
            e.names.put(UUID.fromString(in.readUTF()), in.readUTF());
         }

         int nq = in.readInt();

         while (nq-- > 0) {
            UUID u = UUID.fromString(in.readUTF());
            List<String> l = new ArrayList<>();
            int k = in.readInt();

            while (k-- > 0) {
               l.add(in.readUTF());
            }

            e.notices.put(u, l);
         }

         if (version >= 4) {
            e.rateMilli = in.readLong();
            int k = in.readInt();

            while (k-- > 0) {
               e.rateHist.add(new long[]{in.readLong(), in.readLong()});
            }

            e.landDemandBps = in.readLong();
            e.lastDemandMs = in.readLong();
            e.lastTaxMs = in.readLong();
            e.writtenOff = in.readLong();
            e.bankState = in.readInt();
            int nlate = in.readInt();

            while (nlate-- > 0) {
               long id = in.readLong();
               long ls = in.readLong();
               Loan l = e.loans.get(id);
               if (l != null) {
                  l.lateSince = ls;
               }
            }

            int np = in.readInt();

            while (np-- > 0) {
               UUID u = UUID.fromString(in.readUTF());
               Profile p = new Profile();
               p.xpCenti = in.readLong();
               p.level = in.readInt();
               p.passSalt = in.readUTF();
               p.passHash = in.readUTF();
               p.failedAttempts = in.readInt();
               p.lockedUntil = in.readLong();
               p.mobileWindowStart = in.readLong();
               p.mobileSpent = in.readLong();
               p.wdWindowStart = in.readLong();
               p.wdCount = in.readLong();
               p.taxArrears = in.readLong();
               p.bankruptUntil = in.readLong();
               p.lastSeen = in.readLong();
               p.missedPeriods = in.readInt();
               p.bankruptCount = in.readInt();
               int nd = in.readInt();

               while (nd-- > 0) {
                  p.discovered.add(in.readUTF());
               }

               e.profiles.put(u, p);
            }

            int nc = in.readInt();

            while (nc-- > 0) {
               String dim = in.readUTF();
               int x = in.readInt();
               int z = in.readInt();
               UUID owner = UUID.fromString(in.readUTF());
               Claim c = new Claim(new Claim.Key(dim, x, z), owner, in.readLong(), in.readLong());
               c.publicFlags = in.readInt();
               c.trustedFlags = in.readInt();
               c.explosions = in.readBoolean();
               int nt2 = in.readInt();

               while (nt2-- > 0) {
                  c.trusted.add(UUID.fromString(in.readUTF()));
               }

               e.claims.put(c.key, c);
            }
         } else {
            e.rateMilli = cfg.parity * 1000L;
         }

         if (version >= 5) {
            e.inflationBps = in.readLong();
            e.lastInflMs = in.readLong();
            int nr = in.readInt();

            while (nr-- > 0) {
               String k = in.readUTF();
               e.itemReq.put(k, in.readUTF());
            }

            int nj = in.readInt();

            while (nj-- > 0) {
               Profile p = e.profile(UUID.fromString(in.readUTF()));
               int m = in.readInt();

               while (m-- > 0) {
                  String job = in.readUTF();
                  p.jobXp.put(job, in.readLong());
                  p.jobLevel.put(job, in.readInt());
               }
            }
         } else {
            Jobs.defaults(e);
         }

         if (version >= 6) {
            byte[] xb = new byte[in.readInt()];
            in.readFully(xb);
            e.extras.load(xb);
         }

         if (version >= 7) {
            int miners = in.readInt();
            if (miners < 0 || miners > 100000) throw new IOException("Nombre de profils de minage invalide : " + miners);
            while (miners-- > 0) {
               UUID player = UUID.fromString(in.readUTF());
               Profile profile = e.profile(player);
               profile.minedEmeraldsTotal = Math.max(0L, in.readLong());
               profile.minedEmeraldsAvailable = Math.max(0L, in.readLong());
               if (profile.minedEmeraldsAvailable > profile.minedEmeraldsTotal) {
                  profile.minedEmeraldsAvailable = profile.minedEmeraldsTotal;
               }
            }
         }

         return e;
      }
   }
}
