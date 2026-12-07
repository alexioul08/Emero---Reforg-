package emero;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Fonctions expérimentales 2.2 (toutes désactivées par défaut) : salaires, bourse, classements, impôt sur la fortune,
 * assurance, enchères, commandes du marché, loyers de terrains, chèques. La monnaie bloquée (enchères, chèques, parts)
 * est comptée dans {@code escrow} pour que l'invariant monétaire reste exact.
 */
public final class Extras {
   public static final long SHARE_PAR = 1000L;
   public static final String[] CATS = {"Pierres", "Construction", "Cultures", "Nourriture", "Rare", "Utile"};

   public long escrow;
   public long nextId = 1L;
   public final Map<String, Long> timers = new LinkedHashMap<>();
   public final Set<UUID> insured = new LinkedHashSet<>();
   /** 1 = standard, 2 = plus, 3 = premium. Les anciennes assurances migrent en formule standard. */
   public final Map<UUID, Integer> insurancePlans = new LinkedHashMap<>();
   public final Map<Long, Company> companies = new TreeMap<>();
   /** joueur -> catégorie -> {parts, coût de base}. */
   public final Map<UUID, Map<String, long[]>> holdings = new LinkedHashMap<>();
   public final Map<UUID, List<String>> deliveries = new LinkedHashMap<>();
   public final Map<Long, Order> orders = new TreeMap<>();
   public final Map<Long, Auction> auctions = new TreeMap<>();
   public final Map<String, Rent> rents = new LinkedHashMap<>();
   public final Map<String, Cheque> cheques = new LinkedHashMap<>();
   private final Map<UUID, Long> lastXp = new LinkedHashMap<>();

   public static final long COMPANY_SHARES = 10000L;

   public static final class Employee {
      public long wage;
      public long lastPayroll;
      public long arrears;
   }

   public static final class Company {
      public long id;
      public UUID owner;
      public String name;
      public long createdAt;
      /** Les avoirs de la société sont comptés dans Extras.escrow pour préserver l'invariant monétaire. */
      public long treasury;
      public long sharesForSale;
      public long sharePrice;
      public long lifetimeRevenue;
      public long lifetimePayroll;
      public long lifetimeDividends;
      public final Map<UUID, Long> shares = new LinkedHashMap<>();
      public final Map<UUID, Employee> employees = new LinkedHashMap<>();
   }

   public static final class Order {
      public long id;
      public String item;
      public long qty;
      public long remaining;
      public long bonusBps;
      public long expires;
   }

   public static final class Auction {
      public long id;
      public UUID seller;
      public String item;
      public long qty;
      public long start;
      public long end;
      public long top;
      public UUID bidder;
   }

   public static final class Rent {
      public String key;
      public UUID owner;
      public long price;
      public UUID tenant;
      public long next;
   }

   public static final class Cheque {
      public String code;
      public long amount;
      public UUID issuer;
   }

   // ------------------------------------------------------------------ outils

   private static void need(boolean on, String what) {
      if (!on) {
         throw new EmeroException(what + " : fonction expérimentale désactivée par l'administrateur.");
      }
   }

   private long due(String name, long now, long every) {
      long last = this.timers.getOrDefault(name, 0L);
      if (last == 0L) {
         this.timers.put(name, now);
         return 0L;
      }

      long iv = Math.max(1000L, every);
      long n = (now - last) / iv;
      if (n <= 0L) {
         return 0L;
      }

      this.timers.put(name, n > 24L ? now : last + n * iv);
      return Math.min(24L, n);
   }

   private static long fromBank(Economy e, long want) {
      long v = Math.max(0L, Math.min(want, e.bankFunds / 2L));
      e.bankFunds -= v;
      return v;
   }

   private static long emeroMulPct(long amount, long pct) {
      return Economy.mulDiv(Math.max(0L, amount), Math.max(0L, Math.min(100L, pct)), 100L);
   }

   private static String name(Economy e, UUID u) {
      String n = u == null ? null : e.names.get(u);
      return n == null ? "?" : n;
   }

   // ------------------------------------------------------------------ boucle périodique

   public synchronized List<String> tick(Economy e, long now, Random rnd) {
      List<String> out = new ArrayList<>();
      Config c = e.cfg;
      if (c.expSalaryOn != 0L) {
         long n = this.due("salary", now, c.expSalaryEveryMs);
         if (n > 0L && e.bankState == 0) {
            this.salary(e, now);
         }
      }

      if (c.expWealthOn != 0L) {
         long n = this.due("wealth", now, c.expWealthEveryMs);
         for (long k = 0; k < n; k++) {
            for (UUID p : new ArrayList<>(e.accounts.keySet())) {
               long over = e.balance(p) - c.expWealthThreshold;
               long tax = over > 0L ? over * Math.max(0L, c.expWealthBps) / 10000L : 0L;
               if (tax > 0L) {
                  e.debit(p, tax);
                  e.bankFunds += tax;
                  e.rec(now, "WEALTH_TAX", p, null, tax, "impôt sur la fortune");
               }
            }
         }
      }

      if (c.expInsureOn != 0L) {
         long n = this.due("insure", now, c.expInsureEveryMs);
         for (long k = 0; k < n; k++) {
            for (UUID p : new ArrayList<>(this.insured)) {
               long premium = this.insuranceCost(e, p);
               if (e.balance(p) >= premium) {
                  long nextBank = Math.addExact(e.bankFunds, premium);
                  e.debit(p, premium);
                  e.bankFunds = nextBank;
                  e.rec(now, "INSURANCE", p, null, premium, "prime d'assurance formule " + this.insurancePlan(p));
               } else {
                  this.insured.remove(p);
                  this.insurancePlans.remove(p);
                  e.notice(p, "Assurance résiliée : solde insuffisant pour la prime.");
               }
            }
         }
      }

      if (c.expRankOn != 0L) {
         long n = this.due("rank", now, c.expRankEveryMs);
         if (n > 0L) {
            this.prizes(e, now, out);
         }
      }

      if (c.expOrdersOn != 0L) {
         this.orders.values().removeIf(o -> now >= o.expires || o.remaining <= 0L);
         long n = this.due("orders", now, c.expOrderEveryMs);
         for (long k = 0; k < Math.min(n, 3L); k++) {
            if (this.orders.size() < 5) {
               Order o = this.newOrder(e, now, rnd);
               if (o != null) {
                  out.add("[Émero] COMMANDE DU MARCHÉ #" + o.id + " : " + o.qty + "x " + e.items.get(o.item).name + " avec prime de " + o.bonusBps / 100 + " % (/emero commandes).");
               }
            }
         }
      }

      if (c.expAuctionOn != 0L) {
         this.settleAuctions(e, now, out);
      }

      if (c.expRentOn != 0L) {
         this.processRents(e, now);
      }

      if (c.companiesOn != 0L) {
         this.processCompanyPayroll(e, now, out);
      }

      return out;
   }

   // ------------------------------------------------------------------ 1. salaires

   private void salary(Economy e, long now) {
      Config c = e.cfg;
      for (Map.Entry<UUID, Profile> en : e.profiles.entrySet()) {
         UUID p = en.getKey();
         long xp = 0L;
         long lv = 0L;
         for (String j : Jobs.NAMES.keySet()) {
            xp += en.getValue().jobXp.getOrDefault(j, 0L);
            lv += Jobs.level(e, p, j);
         }

         long before = this.lastXp.getOrDefault(p, xp);
         this.lastXp.put(p, xp);
         if (xp <= before || lv <= 0L) {
            continue;
         }

         long pay = fromBank(e, lv * c.expSalaryPerLevel);
         if (pay > 0L) {
            e.credit(p, pay, now);
            e.rec(now, "SALARY", p, null, pay, "salaire de métier");
            e.notice(p, "Salaire de vos métiers : +" + Money.format(pay, c.symbol) + ".");
         }
      }
   }

   // ------------------------------------------------------------------ 2. assurance

   public synchronized void insure(Economy e, UUID p, boolean on) {
      this.insure(e, p, on ? 1 : 0);
   }

   /** Souscrit à une formule : 1 standard, 2 plus, 3 premium ; 0 résilie. */
   public synchronized void insure(Economy e, UUID p, int plan) {
      need(e.cfg.expInsureOn != 0L, "Assurance");
      if (plan < 0 || plan > 3) throw new EmeroException("Formule inconnue : choisissez standard, plus ou premium.");
      if (plan == 0) {
         this.insured.remove(p);
         this.insurancePlans.remove(p);
         return;
      }
      this.insured.add(p);
      this.insurancePlans.put(p, plan);
   }

   public synchronized int insurancePlan(UUID p) {
      return this.insurancePlans.getOrDefault(p, this.insured.contains(p) ? 1 : 0);
   }

   public synchronized long insuranceCost(Economy e, UUID p) {
      return switch (this.insurancePlan(p)) {
         case 2 -> Math.max(0L, e.cfg.expInsurePlusCost);
         case 3 -> Math.max(0L, e.cfg.expInsurePremiumCost);
         default -> Math.max(0L, e.cfg.expInsureCost);
      };
   }

   public synchronized long insurancePayoutPct(Economy e, UUID p) {
      return switch (this.insurancePlan(p)) {
         case 2 -> Math.max(0L, Math.min(100L, e.cfg.expInsurePlusPayoutPct));
         case 3 -> Math.max(0L, Math.min(100L, e.cfg.expInsurePremiumPayoutPct));
         default -> Math.max(0L, Math.min(100L, e.cfg.expInsurePayoutPct));
      };
   }

   /** Appelé quand un terrain est saisi. Renvoie le remboursement versé. */
   public synchronized long onSeize(Economy e, UUID owner, Claim cl, long now) {
      if (e.cfg.expInsureOn == 0L || !this.insured.contains(owner)) {
         return 0L;
      }

      long pct = this.insurancePayoutPct(e, owner);
      long pay = fromBank(e, emeroMulPct(cl.paid, pct));
      if (pay > 0L) {
         e.credit(owner, pay, now);
         e.rec(now, "INSURANCE_PAYOUT", owner, null, pay, "terrain saisi");
         e.notice(owner, "Assurance : remboursement de " + Money.format(pay, e.cfg.symbol) + " pour votre terrain saisi.");
      }

      return pay;
   }

   // ------------------------------------------------------------------ 3. entreprises de joueurs

   private static void needCompanies(Economy e) {
      need(e.cfg.companiesOn != 0L, "Entreprises");
   }

   public synchronized Company company(long id) {
      Company c = this.companies.get(id);
      if (c == null) throw new EmeroException("Entreprise inconnue : #" + id + ".");
      return c;
   }

   public synchronized boolean isMember(Company c, UUID player) {
      return c.owner.equals(player) || c.employees.containsKey(player);
   }

   public synchronized void requireCompanyMember(Economy e, long id, UUID player) {
      needCompanies(e);
      if (!this.isMember(this.company(id), player)) throw new EmeroException("Vous ne travaillez pas pour cette entreprise.");
   }

   private static void requireOwner(Company c, UUID player) {
      if (!c.owner.equals(player)) throw new EmeroException("Seul le fondateur peut gérer cette entreprise.");
   }

   public synchronized Company createCompany(Economy e, UUID owner, String rawName, long now) {
      needCompanies(e);
      String clean = rawName == null ? "" : rawName.trim().replaceAll("\\s+", " ");
      if (clean.length() < 3 || clean.length() > 24 || clean.matches(".*[\\p{Cntrl}\\t\\n].*")) {
         throw new EmeroException("Le nom doit contenir 3 à 24 caractères et ne pas contenir de contrôle.");
      }
      if (this.companies.values().stream().anyMatch(c -> c.name.equalsIgnoreCase(clean))) {
         throw new EmeroException("Ce nom d'entreprise est déjà utilisé.");
      }
      long owned = this.companies.values().stream().filter(c -> c.owner.equals(owner)).count();
      if (owned >= Math.max(1L, e.cfg.companyMaxPerOwner)) {
         throw new EmeroException("Vous avez atteint la limite de " + e.cfg.companyMaxPerOwner + " entreprise(s).");
      }
      long fee = Math.max(0L, e.cfg.companyCreateFee);
      if (e.balance(owner) < fee) throw new EmeroException("Création impossible : frais de " + Money.format(fee, e.cfg.symbol) + ".");
      long nextBank = Math.addExact(e.bankFunds, fee);
      e.debit(owner, fee);
      e.bankFunds = nextBank;

      Company c = new Company();
      c.id = this.nextId++;
      c.owner = owner;
      c.name = clean;
      c.createdAt = now;
      c.shares.put(owner, COMPANY_SHARES);
      this.companies.put(c.id, c);
      e.rec(now, "COMPANY_CREATE", owner, null, fee, "création de " + clean + " (#" + c.id + ")");
      return c;
   }

   public synchronized List<String> companyList(Economy e) {
      List<String> out = new ArrayList<>();
      for (Company c : this.companies.values()) {
         out.add("§6#" + c.id + " " + c.name + "§r — " + name(e, c.owner) + " · caisse " + Money.format(c.treasury, e.cfg.symbol)
            + " · " + c.employees.size() + "/" + e.cfg.companyMaxEmployees + " salarié(s)");
      }
      if (out.isEmpty()) out.add("Aucune entreprise créée pour le moment.");
      return out;
   }

   public synchronized List<String> companyInfo(Economy e, long id) {
      Company c = this.company(id);
      long ownedShares = c.shares.values().stream().mapToLong(Long::longValue).sum();
      List<String> out = new ArrayList<>();
      out.add("§6Entreprise #" + c.id + " — " + c.name + "§r");
      out.add("Fondateur : " + name(e, c.owner) + " · Trésorerie : " + Money.format(c.treasury, e.cfg.symbol));
      out.add("Actionnariat : " + ownedShares + "/" + COMPANY_SHARES + " parts émises · Offre : " + c.sharesForSale + " part(s) à " + Money.format(c.sharePrice, e.cfg.symbol) + "/part");
      out.add("Salariés : " + c.employees.size() + " · Chiffre d'affaires cumulé : " + Money.format(c.lifetimeRevenue, e.cfg.symbol));
      out.add("Salaires versés : " + Money.format(c.lifetimePayroll, e.cfg.symbol) + " · Dividendes distribués : " + Money.format(c.lifetimeDividends, e.cfg.symbol));
      for (Map.Entry<UUID, Long> sh : c.shares.entrySet()) {
         out.add("Actionnaire : " + name(e, sh.getKey()) + " · " + sh.getValue() + " parts (" + (sh.getValue() / 100) + " %)");
      }
      if (!c.employees.isEmpty()) {
         for (Map.Entry<UUID, Employee> en : c.employees.entrySet()) {
            Employee emp = en.getValue();
            out.add("  • " + name(e, en.getKey()) + " — " + Money.format(emp.wage, e.cfg.symbol) + "/période · arriérés " + Money.format(emp.arrears, e.cfg.symbol));
         }
      }
      return out;
   }

   public synchronized String depositCompany(Economy e, UUID owner, long id, long amount, long now) {
      needCompanies(e);
      Company c = this.company(id);
      requireOwner(c, owner);
      if (amount <= 0L || e.balance(owner) < amount) throw new EmeroException("Montant invalide ou solde personnel insuffisant.");
      this.accrueCompanyPayroll(e, c, now);
      long nextTreasury = Math.addExact(c.treasury, amount);
      long nextEscrow = Math.addExact(this.escrow, amount);
      e.debit(owner, amount);
      c.treasury = nextTreasury;
      this.escrow = nextEscrow;
      e.rec(now, "COMPANY_DEPOSIT", owner, null, amount, "apport à " + c.name);
      long payroll = this.settleCompanyPayroll(e, c, now);
      return "Apport de " + Money.format(amount, e.cfg.symbol) + " à " + c.name + (payroll > 0L ? " · salaires en retard réglés : " + Money.format(payroll, e.cfg.symbol) : "") + ".";
   }

   public synchronized String withdrawCompany(Economy e, UUID owner, long id, long amount, long now) {
      needCompanies(e);
      Company c = this.company(id);
      requireOwner(c, owner);
      this.accrueCompanyPayroll(e, c, now);
      this.settleCompanyPayroll(e, c, now);
      if (c.employees.values().stream().anyMatch(emp -> emp.arrears > 0L)) {
         throw new EmeroException("Retrait bloqué : l'entreprise doit encore régler des salaires.");
      }
      if (amount <= 0L || c.treasury < amount) throw new EmeroException("Montant invalide ou trésorerie insuffisante.");
      long nextPlayer = Math.addExact(e.balance(owner), amount);
      long nextTreasury = Math.subtractExact(c.treasury, amount);
      long nextEscrow = Math.subtractExact(this.escrow, amount);
      e.ensure(owner, now);
      e.accounts.put(owner, nextPlayer);
      c.treasury = nextTreasury;
      this.escrow = nextEscrow;
      e.rec(now, "COMPANY_WITHDRAW", owner, null, amount, "retrait de " + c.name);
      return "Retrait de " + Money.format(amount, e.cfg.symbol) + " depuis " + c.name + ".";
   }

   public synchronized String offerCompanyShares(Economy e, UUID owner, long id, long shares, long price) {
      needCompanies(e);
      Company c = this.company(id);
      requireOwner(c, owner);
      long owned = c.shares.getOrDefault(owner, 0L);
      if (shares < 0L || shares > owned - 1000L) throw new EmeroException("Vous devez conserver au moins 10 % du capital.");
      if (shares == 0L) {
         c.sharesForSale = 0L;
         c.sharePrice = 0L;
         return "Offre de parts retirée.";
      }
      if (price < Math.max(1L, e.cfg.companyMinSharePrice)) throw new EmeroException("Prix de part trop faible.");
      c.sharesForSale = shares;
      c.sharePrice = price;
      return shares + " part(s) mises en vente à " + Money.format(price, e.cfg.symbol) + " l'unité.";
   }

   public synchronized String buyCompanyShares(Economy e, UUID buyer, long id, long shares, long now) {
      needCompanies(e);
      Company c = this.company(id);
      if (buyer.equals(c.owner)) throw new EmeroException("Le fondateur ne peut pas investir dans sa propre offre.");
      if (shares <= 0L || shares > c.sharesForSale || c.sharePrice <= 0L) throw new EmeroException("Nombre de parts invalide ou offre insuffisante.");
      long cost = Math.multiplyExact(shares, c.sharePrice);
      if (e.balance(buyer) < cost) throw new EmeroException("Solde insuffisant : il faut " + Money.format(cost, e.cfg.symbol) + ".");
      long nextTreasury = Math.addExact(c.treasury, cost);
      long nextEscrow = Math.addExact(this.escrow, cost);
      long nextBuyerShares = Math.addExact(c.shares.getOrDefault(buyer, 0L), shares);
      long nextOwnerShares = Math.subtractExact(c.shares.getOrDefault(c.owner, 0L), shares);
      if (nextOwnerShares < 1000L) throw new EmeroException("Le fondateur doit conserver au moins 10 % du capital.");
      e.debit(buyer, cost);
      c.treasury = nextTreasury;
      this.escrow = nextEscrow;
      c.shares.put(buyer, nextBuyerShares);
      c.shares.put(c.owner, nextOwnerShares);
      c.sharesForSale -= shares;
      if (c.sharesForSale == 0L) c.sharePrice = 0L;
      e.rec(now, "COMPANY_INVEST", buyer, c.owner, cost, shares + " part(s) de " + c.name);
      return "Investissement effectué : " + shares + " part(s) de " + c.name + " pour " + Money.format(cost, e.cfg.symbol) + ".";
   }

   public synchronized String hire(Economy e, UUID owner, long id, UUID employee, long wage, long now) {
      needCompanies(e);
      Company c = this.company(id);
      requireOwner(c, owner);
      if (employee.equals(owner) || c.employees.containsKey(employee)) throw new EmeroException("Ce joueur ne peut pas être embauché ici.");
      if (c.employees.size() >= Math.max(1L, e.cfg.companyMaxEmployees)) throw new EmeroException("L'entreprise a atteint sa limite de salariés.");
      if (wage < Math.max(1L, e.cfg.companyMinSalary)) throw new EmeroException("Salaire inférieur au minimum autorisé.");
      for (Company other : this.companies.values()) {
         if (other.employees.containsKey(employee)) throw new EmeroException("Ce joueur travaille déjà pour une autre entreprise.");
      }
      Employee emp = new Employee();
      emp.wage = wage;
      emp.lastPayroll = now;
      c.employees.put(employee, emp);
      e.rec(now, "COMPANY_HIRE", owner, employee, wage, "embauche chez " + c.name);
      e.notice(employee, "Vous avez été embauché par " + c.name + " : salaire " + Money.format(wage, e.cfg.symbol) + " par période.");
      return name(e, employee) + " a rejoint " + c.name + " avec un salaire de " + Money.format(wage, e.cfg.symbol) + "/période.";
   }

   public synchronized String setWage(Economy e, UUID owner, long id, UUID employee, long wage, long now) {
      needCompanies(e);
      Company c = this.company(id);
      requireOwner(c, owner);
      Employee emp = c.employees.get(employee);
      if (emp == null || wage < Math.max(1L, e.cfg.companyMinSalary)) throw new EmeroException("Salarié inconnu ou salaire invalide.");
      long previous = emp.wage;
      emp.wage = wage;
      e.rec(now, "COMPANY_WAGE", owner, employee, wage, "ancien salaire " + previous + " · " + c.name);
      return "Salaire de " + name(e, employee) + " modifié : " + Money.format(wage, e.cfg.symbol) + "/période.";
   }

   public synchronized String fire(Economy e, UUID owner, long id, UUID employee, long now) {
      needCompanies(e);
      Company c = this.company(id);
      requireOwner(c, owner);
      Employee emp = c.employees.get(employee);
      if (emp == null) throw new EmeroException("Salarié inconnu.");
      this.accrueEmployee(e, emp, now);
      long accountRoom = Long.MAX_VALUE - e.balance(employee);
      if (emp.arrears > c.treasury || emp.arrears > Math.max(0L, accountRoom)) {
         throw new EmeroException("Licenciement bloqué : la trésorerie ne peut pas régler les " + Money.format(emp.arrears, e.cfg.symbol) + " de salaires dus.");
      }
      this.settleOneEmployee(e, c, employee, emp, now);
      c.employees.remove(employee);
      e.rec(now, "COMPANY_FIRE", owner, employee, 0L, "fin du contrat chez " + c.name);
      e.notice(employee, "Votre contrat chez " + c.name + " a pris fin.");
      return name(e, employee) + " a quitté " + c.name + ".";
   }

   public synchronized String distributeDividends(Economy e, UUID owner, long id, long amount, long now) {
      needCompanies(e);
      Company c = this.company(id);
      requireOwner(c, owner);
      this.accrueCompanyPayroll(e, c, now);
      this.settleCompanyPayroll(e, c, now);
      if (c.employees.values().stream().anyMatch(emp -> emp.arrears > 0L)) {
         throw new EmeroException("Dividendes bloqués : les salaires dus doivent être réglés en priorité.");
      }
      if (amount <= 0L || c.treasury < amount) throw new EmeroException("Montant invalide ou trésorerie insuffisante.");
      Map<UUID, Long> payouts = new LinkedHashMap<>();
      long distributed = 0L;
      for (Map.Entry<UUID, Long> sh : c.shares.entrySet()) {
         long pay = Economy.mulDiv(amount, sh.getValue(), COMPANY_SHARES);
         if (pay > 0L) {
            payouts.put(sh.getKey(), pay);
            distributed = Math.addExact(distributed, pay);
         }
      }
      long remainder = amount - distributed;
      payouts.merge(owner, remainder, Math::addExact);
      for (Map.Entry<UUID, Long> pay : payouts.entrySet()) Math.addExact(e.balance(pay.getKey()), pay.getValue());
      long nextTreasury = Math.subtractExact(c.treasury, amount);
      long nextEscrow = Math.subtractExact(this.escrow, amount);
      for (Map.Entry<UUID, Long> pay : payouts.entrySet()) {
         e.credit(pay.getKey(), pay.getValue(), now);
         e.rec(now, "COMPANY_DIVIDEND", owner, pay.getKey(), pay.getValue(), c.name);
      }
      c.treasury = nextTreasury;
      this.escrow = nextEscrow;
      c.lifetimeDividends = Math.addExact(c.lifetimeDividends, amount);
      return "Dividendes de " + Money.format(amount, e.cfg.symbol) + " distribués à " + payouts.size() + " actionnaire(s).";
   }

   private long settleCompanyPayroll(Economy e, Company c, long now) {
      long total = 0L;
      for (Map.Entry<UUID, Employee> en : new ArrayList<>(c.employees.entrySet())) {
         long paid = this.settleOneEmployee(e, c, en.getKey(), en.getValue(), now);
         total = paid > Long.MAX_VALUE - total ? Long.MAX_VALUE : total + paid;
      }
      return total;
   }

   private long settleOneEmployee(Economy e, Company c, UUID player, Employee emp, long now) {
      long accountRoom = Long.MAX_VALUE - e.balance(player);
      long pay = Math.min(emp.arrears, Math.min(c.treasury, Math.max(0L, accountRoom)));
      if (pay <= 0L) return 0L;
      long nextTreasury = Math.subtractExact(c.treasury, pay);
      long nextEscrow = Math.subtractExact(this.escrow, pay);
      long nextArrears = Math.subtractExact(emp.arrears, pay);
      long nextPayroll = Math.addExact(c.lifetimePayroll, pay);
      e.credit(player, pay, now);
      c.treasury = nextTreasury;
      this.escrow = nextEscrow;
      emp.arrears = nextArrears;
      c.lifetimePayroll = nextPayroll;
      e.rec(now, "COMPANY_SALARY", c.owner, player, pay, c.name);
      e.notice(player, "Salaire reçu de " + c.name + " : +" + Money.format(pay, e.cfg.symbol) + (emp.arrears > 0L ? " · reste dû " + Money.format(emp.arrears, e.cfg.symbol) : ""));
      return pay;
   }

   private void accrueEmployee(Economy e, Employee emp, long now) {
      long interval = Math.max(1000L, e.cfg.companyPayrollEveryMs);
      long elapsed = Math.max(0L, now - emp.lastPayroll);
      long periods = elapsed / interval;
      if (periods <= 0L) return;
      long creditedPeriods = Math.min(24L, periods);
      long due;
      try { due = Math.multiplyExact(emp.wage, creditedPeriods); }
      catch (ArithmeticException overflow) { due = Long.MAX_VALUE; }
      emp.arrears = due > Long.MAX_VALUE - emp.arrears ? Long.MAX_VALUE : emp.arrears + due;
      emp.lastPayroll = periods > 24L ? now : emp.lastPayroll + periods * interval;
   }

   private void accrueCompanyPayroll(Economy e, Company c, long now) {
      for (Employee emp : c.employees.values()) this.accrueEmployee(e, emp, now);
   }

   private void processCompanyPayroll(Economy e, long now, List<String> out) {
      for (Company c : this.companies.values()) {
         this.accrueCompanyPayroll(e, c, now);
         long paid = this.settleCompanyPayroll(e, c, now);
         if (paid > 0L) out.add("[Émero] " + c.name + " a versé " + Money.format(paid, e.cfg.symbol) + " de salaires.");
      }
   }

   // ------------------------------------------------------------------ 4. classements

   public synchronized List<String> leaderboard(Economy e, String kind, int n) {
      Map<UUID, Long> score = new LinkedHashMap<>();
      for (UUID p : e.names.keySet()) {
         long s;
         switch (kind) {
            case "niveau" -> s = e.profile(p).level;
            case "metiers" -> {
               s = 0L;
               for (String j : Jobs.NAMES.keySet()) {
                  s += Jobs.level(e, p, j);
               }
            }
            default -> s = e.balance(p);
         }

         score.put(p, s);
      }

      List<Map.Entry<UUID, Long>> l = new ArrayList<>(score.entrySet());
      l.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
      List<String> r = new ArrayList<>();
      for (int i = 0; i < Math.min(n, l.size()); i++) {
         long v = l.get(i).getValue();
         r.add((i + 1) + ". " + name(e, l.get(i).getKey()) + " — " + (kind.equals("fortune") ? Money.format(v, e.cfg.symbol) : v));
      }

      return r;
   }

   private void prizes(Economy e, long now, List<String> out) {
      List<UUID> top = new ArrayList<>();
      List<Map.Entry<UUID, Long>> l = new ArrayList<>();
      for (UUID p : e.names.keySet()) {
         l.add(Map.entry(p, e.balance(p)));
      }

      l.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
      long[] mult = {3L, 2L, 1L};
      StringBuilder sb = new StringBuilder("[Émero] Classement de la semaine :");
      for (int i = 0; i < Math.min(3, l.size()); i++) {
         if (l.get(i).getValue() <= 0L) {
            break;
         }

         UUID p = l.get(i).getKey();
         long pay = fromBank(e, e.cfg.expRankPrize * mult[i]);
         if (pay > 0L) {
            e.credit(p, pay, now);
            e.rec(now, "RANK_PRIZE", p, null, pay, "classement #" + (i + 1));
         }

         sb.append(" #").append(i + 1).append(' ').append(name(e, p)).append(" (+").append(Money.number(pay)).append(')');
         top.add(p);
      }

      if (!top.isEmpty()) {
         out.add(sb.toString());
      }
   }

   // ------------------------------------------------------------------ 4. bourse

   public synchronized long sharePrice(Economy e, String cat) {
      long cur = 0L;
      long base = 0L;
      Item any = null;
      for (Item i : e.items.values()) {
         if (i.category.equalsIgnoreCase(cat) && !i.id.equals(Catalog.EMERALD)) {
            cur += i.midMilli;
            base += i.base * 1000L;
            any = i;
         }
      }

      if (any == null || base <= 0L) {
         throw new EmeroException("Catégorie inconnue : " + cat + " (" + String.join(", ", CATS) + ").");
      }

      long p = SHARE_PAR * cur / base;
      if (e.event != null && e.cfg.expEvents()) {
         p = p * Experimental.eventBps(e, any) / 10000L;
      }

      return Math.max(1L, p);
   }

   public synchronized String buyShares(Economy e, UUID p, String cat, long n, long now) {
      need(e.cfg.expStocksOn != 0L, "Bourse");
      if (n <= 0L) {
         throw new EmeroException("Quantité invalide.");
      }

      if (e.bankState == 2) {
         throw new EmeroException("Bourse fermée : la banque est en faillite.");
      }

      long price = this.sharePrice(e, cat);
      long basis = Math.multiplyExact(n, price);
      long pay = basis + (basis * 100L + 9999L) / 10000L;
      if (e.balance(p) < pay) {
         throw new EmeroException("Solde insuffisant : il faut " + Money.format(pay, e.cfg.symbol) + ".");
      }

      e.debit(p, pay);
      this.escrow += basis;
      e.bankFunds += pay - basis;
      long[] h = this.holdings.computeIfAbsent(p, k -> new LinkedHashMap<>()).computeIfAbsent(cat, k -> new long[2]);
      h[0] += n;
      h[1] += basis;
      e.rec(now, "STOCK_BUY", p, null, pay, n + " part(s) " + cat);
      return n + " part(s) « " + cat + " » achetée(s) pour " + Money.format(pay, e.cfg.symbol) + ".";
   }

   public synchronized String sellShares(Economy e, UUID p, String cat, long n, long now) {
      need(e.cfg.expStocksOn != 0L, "Bourse");
      long[] h = this.holdings.getOrDefault(p, Map.of()).get(cat);
      if (n <= 0L || h == null || h[0] < n) {
         throw new EmeroException("Vous ne possédez pas autant de parts.");
      }

      long price = this.sharePrice(e, cat);
      long gross = n * price;
      long proceeds = gross - gross / 100L;
      long basisPart = h[1] * n / h[0];
      long delta = proceeds - basisPart;
      if (delta > 0L) {
         long got = fromBank(e, delta);
         proceeds = basisPart + got;
      } else {
         e.bankFunds += -delta;
      }

      this.escrow -= basisPart;
      h[0] -= n;
      h[1] -= basisPart;
      if (h[0] == 0L) {
         this.holdings.get(p).remove(cat);
      }

      e.credit(p, proceeds, now);
      e.rec(now, "STOCK_SELL", p, null, proceeds, n + " part(s) " + cat);
      return n + " part(s) « " + cat + " » vendue(s) pour " + Money.format(proceeds, e.cfg.symbol) + " (" + (proceeds >= basisPart ? "gain " : "perte ") + Money.format(Math.abs(proceeds - basisPart), e.cfg.symbol) + ").";
   }

   public synchronized List<String> portfolio(Economy e, UUID p) {
      List<String> r = new ArrayList<>();
      for (String cat : CATS) {
         long price;
         try {
            price = this.sharePrice(e, cat);
         } catch (EmeroException ex) {
            continue;
         }

         long[] h = this.holdings.getOrDefault(p, Map.of()).get(cat);
         r.add(cat + " : cours " + Money.format(price, e.cfg.symbol) + (h == null ? "" : " · vous avez " + h[0] + " part(s) (valeur " + Money.format(h[0] * price, e.cfg.symbol) + ")"));
      }

      return r;
   }

   // ------------------------------------------------------------------ 5. enchères

   public synchronized Auction createAuction(Economy e, UUID seller, String item, long qty, long start, long durMs, long now) {
      need(e.cfg.expAuctionOn != 0L, "Enchères");
      if (qty <= 0L || start <= 0L || !e.items.containsKey(item) || item.equals(Catalog.EMERALD)) {
         throw new EmeroException("Enchère invalide (objet du catalogue, quantité et mise de départ positives).");
      }

      if (this.auctions.values().stream().filter(a -> a.seller.equals(seller)).count() >= 3L) {
         throw new EmeroException("3 enchères actives maximum par joueur.");
      }

      Auction a = new Auction();
      a.id = this.nextId++;
      a.seller = seller;
      a.item = item;
      a.qty = qty;
      a.start = start;
      a.end = now + Math.max(60000L, Math.min(durMs, e.cfg.expAuctionMaxMs));
      this.auctions.put(a.id, a);
      return a;
   }

   public synchronized String bid(Economy e, UUID p, long id, long amt, long now) {
      need(e.cfg.expAuctionOn != 0L, "Enchères");
      Auction a = this.auctions.get(id);
      if (a == null || now >= a.end) {
         throw new EmeroException("Enchère terminée ou inconnue.");
      }

      if (a.seller.equals(p)) {
         throw new EmeroException("Vous ne pouvez pas miser sur votre propre enchère.");
      }

      long min = a.bidder == null ? a.start : a.top + Math.max(1L, a.top / 20L);
      if (amt < min) {
         throw new EmeroException("Mise minimale : " + Money.format(min, e.cfg.symbol) + ".");
      }

      if (e.balance(p) < amt) {
         throw new EmeroException("Solde insuffisant.");
      }

      e.debit(p, amt);
      this.escrow += amt;
      if (a.bidder != null) {
         this.escrow -= a.top;
         e.credit(a.bidder, a.top, now);
         e.notice(a.bidder, "Vous êtes surenchéri sur l'enchère #" + id + " : mise remboursée.");
      }

      a.bidder = p;
      a.top = amt;
      if (a.end - now < 30000L) {
         a.end = now + 30000L;
      }

      e.rec(now, "AUCTION_BID", p, null, amt, "enchère #" + id);
      return "Mise de " + Money.format(amt, e.cfg.symbol) + " sur l'enchère #" + id + ".";
   }

   private void settleAuctions(Economy e, long now, List<String> out) {
      for (Auction a : new ArrayList<>(this.auctions.values())) {
         if (now < a.end) {
            continue;
         }

         this.auctions.remove(a.id);
         if (a.bidder == null) {
            this.deliver(a.seller, a.item, a.qty);
            e.notice(a.seller, "Enchère #" + a.id + " sans mise : objets rendus (/emero enchere reclamer).");
         } else {
            long fee = a.top * Math.max(0L, e.cfg.expAuctionFeeBps) / 10000L;
            this.escrow -= a.top;
            e.bankFunds += fee;
            e.credit(a.seller, a.top - fee, now);
            this.deliver(a.bidder, a.item, a.qty);
            e.rec(now, "AUCTION_SALE", a.seller, a.bidder, a.top, "enchère #" + a.id);
            e.notice(a.seller, "Enchère #" + a.id + " vendue " + Money.format(a.top, e.cfg.symbol) + " (frais " + Money.format(fee, e.cfg.symbol) + ").");
            e.notice(a.bidder, "Enchère #" + a.id + " remportée : /emero enchere reclamer.");
            out.add("[Émero] Enchère #" + a.id + " : " + a.qty + "x " + e.items.get(a.item).name + " adjugé à " + name(e, a.bidder) + " pour " + Money.format(a.top, e.cfg.symbol) + ".");
         }
      }
   }

   private void deliver(UUID p, String item, long qty) {
      this.deliveries.computeIfAbsent(p, k -> new ArrayList<>()).add(item + "|" + qty);
   }

   /** Retire et renvoie les livraisons en attente ("objet|quantité"). */
   public synchronized List<String> takeDeliveries(UUID p) {
      List<String> l = this.deliveries.remove(p);
      return l == null ? new ArrayList<>() : l;
   }

   // ------------------------------------------------------------------ 7. commandes du marché

   private Order newOrder(Economy e, long now, Random rnd) {
      List<Item> pool = new ArrayList<>();
      for (Item i : e.items.values()) {
         if (!i.id.equals(Catalog.EMERALD) && e.sellPrice(i) > 0L) {
            pool.add(i);
         }
      }

      if (pool.isEmpty()) {
         return null;
      }

      Item i = pool.get(rnd.nextInt(pool.size()));
      Order o = new Order();
      o.id = this.nextId++;
      o.item = i.id;
      long unit = Math.max(1L, e.sellPrice(i));
      o.qty = Math.max(1L, Math.min(64L, 50000L / unit));
      o.remaining = o.qty;
      o.bonusBps = 1000L + rnd.nextInt(2001);
      o.expires = now + e.cfg.expOrderEveryMs * 4L;
      this.orders.put(o.id, o);
      return o;
   }

   public synchronized Order order(long id) {
      Order o = this.orders.get(id);
      if (o == null) {
         throw new EmeroException("Commande inconnue ou expirée.");
      }

      return o;
   }

   /** Livraison : les objets ont déjà été retirés de l'inventaire par le calque Minecraft. */
   public synchronized long fulfill(Economy e, UUID p, long id, long qty, long now) {
      need(e.cfg.expOrdersOn != 0L, "Commandes");
      Order o = this.order(id);
      if (qty <= 0L || qty > o.remaining) {
         throw new EmeroException("Quantité invalide (reste " + o.remaining + ").");
      }

      long gain = e.sell("order" + id + "-" + now, p, o.item, qty, now);
      long bonus = fromBank(e, gain * o.bonusBps / 10000L);
      if (bonus > 0L) {
         e.credit(p, bonus, now);
         e.rec(now, "ORDER_BONUS", p, null, bonus, "commande #" + id);
      }

      o.remaining -= qty;
      return gain + bonus;
   }

   // ------------------------------------------------------------------ 8. loyers

   public synchronized String offerRent(Economy e, UUID owner, String dim, int x, int z, long price) {
      need(e.cfg.expRentOn != 0L, "Loyers");
      Claim cl = Land.at(e, dim, x, z);
      if (cl == null || !cl.owner.equals(owner)) {
         throw new EmeroException("Ce terrain ne vous appartient pas.");
      }

      if (price <= 0L) {
         this.rents.remove(cl.key.encode());
         return "Offre de location retirée.";
      }

      Rent r = this.rents.computeIfAbsent(cl.key.encode(), k -> new Rent());
      r.key = cl.key.encode();
      r.owner = owner;
      r.price = price;
      return "Terrain proposé à " + Money.format(price, e.cfg.symbol) + " par période de loyer.";
   }

   public synchronized String takeRent(Economy e, UUID tenant, String dim, int x, int z, long now) {
      need(e.cfg.expRentOn != 0L, "Loyers");
      Claim cl = Land.at(e, dim, x, z);
      Rent r = cl == null ? null : this.rents.get(cl.key.encode());
      if (r == null || r.tenant != null || !cl.owner.equals(r.owner)) {
         throw new EmeroException("Ce terrain n'est pas disponible à la location.");
      }

      if (r.owner.equals(tenant) || e.balance(tenant) < r.price) {
         throw new EmeroException("Location impossible (solde insuffisant ou terrain à vous).");
      }

      e.debit(tenant, r.price);
      e.credit(r.owner, r.price, now);
      e.rec(now, "RENT", tenant, r.owner, r.price, "loyer " + cl.key.encode());
      r.tenant = tenant;
      r.next = now + e.cfg.expRentEveryMs;
      cl.tenant = tenant;
      return "Terrain loué : accès complet pendant que vous payez " + Money.format(r.price, e.cfg.symbol) + " par période.";
   }

   public synchronized String endRent(Economy e, UUID who, String dim, int x, int z) {
      Claim cl = Land.at(e, dim, x, z);
      Rent r = cl == null ? null : this.rents.get(cl.key.encode());
      if (r == null || r.tenant == null || !(who.equals(r.owner) || who.equals(r.tenant))) {
         throw new EmeroException("Aucune location à terminer ici.");
      }

      r.tenant = null;
      cl.tenant = null;
      return "Location terminée.";
   }

   private void processRents(Economy e, long now) {
      for (Rent r : new ArrayList<>(this.rents.values())) {
         Claim cl = e.claims.get(Claim.Key.decode(r.key));
         if (cl == null || !cl.owner.equals(r.owner)) {
            this.rents.remove(r.key);
            if (cl != null) {
               cl.tenant = null;
            }

            continue;
         }

         if (r.tenant != null) {
            cl.tenant = r.tenant;
            if (now >= r.next) {
               if (e.balance(r.tenant) >= r.price) {
                  e.debit(r.tenant, r.price);
                  e.credit(r.owner, r.price, now);
                  e.rec(now, "RENT", r.tenant, r.owner, r.price, "loyer " + r.key);
                  r.next += Math.max(1000L, e.cfg.expRentEveryMs);
               } else {
                  e.notice(r.tenant, "Loyer impayé : location terminée.");
                  e.notice(r.owner, "Votre locataire n'a pas payé : location terminée.");
                  r.tenant = null;
                  cl.tenant = null;
               }
            }
         }
      }
   }

   // ------------------------------------------------------------------ 9. chèques

   public synchronized String issueCheque(Economy e, UUID p, long amt, long now, Random rnd) {
      need(e.cfg.expChequeOn != 0L, "Chèques");
      if (amt <= 0L || e.balance(p) < amt) {
         throw new EmeroException("Montant invalide ou solde insuffisant.");
      }

      String code;
      do {
         StringBuilder sb = new StringBuilder();
         String al = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
         for (int i = 0; i < 8; i++) {
            sb.append(al.charAt(rnd.nextInt(al.length())));
         }

         code = sb.toString();
      } while (this.cheques.containsKey(code));

      e.debit(p, amt);
      this.escrow += amt;
      Cheque c = new Cheque();
      c.code = code;
      c.amount = amt;
      c.issuer = p;
      this.cheques.put(code, c);
      e.rec(now, "CHEQUE_ISSUE", p, null, amt, "chèque " + code);
      return code;
   }

   public synchronized long cashCheque(Economy e, UUID p, String code, long now) {
      need(e.cfg.expChequeOn != 0L, "Chèques");
      Cheque c = this.cheques.remove(code.trim().toUpperCase());
      if (c == null) {
         throw new EmeroException("Chèque inconnu ou déjà encaissé.");
      }

      this.escrow -= c.amount;
      e.credit(p, c.amount, now);
      e.rec(now, "CHEQUE_CASH", p, c.issuer, c.amount, "chèque " + c.code);
      return c.amount;
   }

   // ------------------------------------------------------------------ persistance

   public synchronized byte[] serialize() {
      StringBuilder s = new StringBuilder();
      s.append("ESC\t").append(this.escrow).append('\n').append("N\t").append(this.nextId).append('\n');
      this.timers.forEach((k, v) -> s.append("T\t").append(k).append('\t').append(v).append('\n'));
      this.insured.forEach(u -> s.append("I\t").append(u).append('\n'));
      this.insurancePlans.forEach((u, plan) -> s.append("IP\t").append(u).append('\t').append(plan).append('\n'));
      this.companies.values().forEach(c -> {
         String encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(c.name.getBytes(StandardCharsets.UTF_8));
         s.append("CO\t").append(c.id).append('\t').append(c.owner).append('\t').append(encoded).append('\t').append(c.createdAt).append('\t')
            .append(c.treasury).append('\t').append(c.sharesForSale).append('\t').append(c.sharePrice).append('\t').append(c.lifetimeRevenue).append('\t')
            .append(c.lifetimePayroll).append('\t').append(c.lifetimeDividends).append('\n');
         c.shares.forEach((u, shares) -> s.append("CS\t").append(c.id).append('\t').append(u).append('\t').append(shares).append('\n'));
         c.employees.forEach((u, emp) -> s.append("CE\t").append(c.id).append('\t').append(u).append('\t').append(emp.wage).append('\t').append(emp.lastPayroll).append('\t').append(emp.arrears).append('\n'));
      });
      this.holdings.forEach((u, m) -> m.forEach((c, h) -> s.append("H\t").append(u).append('\t').append(c).append('\t').append(h[0]).append('\t').append(h[1]).append('\n')));
      this.deliveries.forEach((u, l) -> l.forEach(d -> s.append("D\t").append(u).append('\t').append(d).append('\n')));
      this.orders.values().forEach(o -> s.append("O\t").append(o.id).append('\t').append(o.item).append('\t').append(o.qty).append('\t').append(o.remaining).append('\t').append(o.bonusBps).append('\t').append(o.expires).append('\n'));
      this.auctions.values().forEach(a -> s.append("A\t").append(a.id).append('\t').append(a.seller).append('\t').append(a.item).append('\t').append(a.qty).append('\t').append(a.start).append('\t').append(a.end).append('\t').append(a.top).append('\t').append(a.bidder == null ? "-" : a.bidder).append('\n'));
      this.rents.values().forEach(r -> s.append("R\t").append(r.key).append('\t').append(r.owner).append('\t').append(r.price).append('\t').append(r.tenant == null ? "-" : r.tenant).append('\t').append(r.next).append('\n'));
      this.cheques.values().forEach(c -> s.append("C\t").append(c.code).append('\t').append(c.amount).append('\t').append(c.issuer).append('\n'));
      this.lastXp.forEach((u, v) -> s.append("X\t").append(u).append('\t').append(v).append('\n'));
      return s.toString().getBytes(StandardCharsets.UTF_8);
   }

   public synchronized void load(byte[] data) {
      for (String line : new String(data, StandardCharsets.UTF_8).split("\n")) {
         String[] f = line.split("\t");
         switch (f[0]) {
            case "ESC" -> this.escrow = Long.parseLong(f[1]);
            case "N" -> this.nextId = Long.parseLong(f[1]);
            case "T" -> this.timers.put(f[1], Long.parseLong(f[2]));
            case "I" -> { UUID u = UUID.fromString(f[1]); this.insured.add(u); this.insurancePlans.putIfAbsent(u, 1); }
            case "IP" -> { UUID u = UUID.fromString(f[1]); int plan = Integer.parseInt(f[2]); if (plan >= 1 && plan <= 3) { this.insured.add(u); this.insurancePlans.put(u, plan); } }
            case "CO" -> {
               Company c = new Company();
               c.id = Long.parseLong(f[1]); c.owner = UUID.fromString(f[2]);
               c.name = new String(Base64.getUrlDecoder().decode(f[3]), StandardCharsets.UTF_8);
               c.createdAt = Long.parseLong(f[4]); c.treasury = Long.parseLong(f[5]);
               c.sharesForSale = Long.parseLong(f[6]); c.sharePrice = Long.parseLong(f[7]);
               c.lifetimeRevenue = Long.parseLong(f[8]); c.lifetimePayroll = Long.parseLong(f[9]); c.lifetimeDividends = Long.parseLong(f[10]);
               this.companies.put(c.id, c);
            }
            case "CS" -> { Company c = this.companies.get(Long.parseLong(f[1])); if (c != null) c.shares.put(UUID.fromString(f[2]), Long.parseLong(f[3])); }
            case "CE" -> {
               Company c = this.companies.get(Long.parseLong(f[1]));
               if (c != null) { Employee emp = new Employee(); emp.wage = Long.parseLong(f[3]); emp.lastPayroll = Long.parseLong(f[4]); emp.arrears = Long.parseLong(f[5]); c.employees.put(UUID.fromString(f[2]), emp); }
            }
            case "H" -> this.holdings.computeIfAbsent(UUID.fromString(f[1]), k -> new LinkedHashMap<>()).put(f[2], new long[]{Long.parseLong(f[3]), Long.parseLong(f[4])});
            case "D" -> this.deliveries.computeIfAbsent(UUID.fromString(f[1]), k -> new ArrayList<>()).add(f[2]);
            case "O" -> {
               Order o = new Order();
               o.id = Long.parseLong(f[1]);
               o.item = f[2];
               o.qty = Long.parseLong(f[3]);
               o.remaining = Long.parseLong(f[4]);
               o.bonusBps = Long.parseLong(f[5]);
               o.expires = Long.parseLong(f[6]);
               this.orders.put(o.id, o);
            }
            case "A" -> {
               Auction a = new Auction();
               a.id = Long.parseLong(f[1]);
               a.seller = UUID.fromString(f[2]);
               a.item = f[3];
               a.qty = Long.parseLong(f[4]);
               a.start = Long.parseLong(f[5]);
               a.end = Long.parseLong(f[6]);
               a.top = Long.parseLong(f[7]);
               a.bidder = f[8].equals("-") ? null : UUID.fromString(f[8]);
               this.auctions.put(a.id, a);
            }
            case "R" -> {
               Rent r = new Rent();
               r.key = f[1];
               r.owner = UUID.fromString(f[2]);
               r.price = Long.parseLong(f[3]);
               r.tenant = f[4].equals("-") ? null : UUID.fromString(f[4]);
               r.next = Long.parseLong(f[5]);
               this.rents.put(r.key, r);
            }
            case "C" -> {
               Cheque c = new Cheque();
               c.code = f[1];
               c.amount = Long.parseLong(f[2]);
               c.issuer = UUID.fromString(f[3]);
               this.cheques.put(c.code, c);
            }
            case "X" -> this.lastXp.put(UUID.fromString(f[1]), Long.parseLong(f[2]));
            default -> {
            }
         }
      }
   }
}
