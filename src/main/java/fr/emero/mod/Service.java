package fr.emero.mod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.loading.FMLPaths;

public final class Service {
   public static emero.Economy eco;
   public static emero.Reforged reforged;
   private static Path reforgedFile;
   static Path file;
   static Path dir;
   static final String SEP = "\u001f";
   private static final long DAY = 86400000L;

   /** Session de terminal bancaire (en mémoire, côté serveur uniquement : le client ne peut pas la falsifier). */
   static final class Session {
      final BlockPos pos;
      final String dim;
      boolean unlocked;
      long last;

      Session(BlockPos pos, String dim, long now) {
         this.pos = pos;
         this.dim = dim;
         this.last = now;
      }
   }

   static final Map<UUID, Session> SESSIONS = new HashMap<>();

   private Service() {
   }

   static void start(MinecraftServer server) {
      dir = FMLPaths.CONFIGDIR.get();
      emero.Config cfg = ConfigIO.load(dir);
      file = server.getWorldPath(LevelResource.ROOT).resolve("emero").resolve("economy.dat");
      reforgedFile = server.getWorldPath(LevelResource.ROOT).resolve("emero").resolve("reforged.dat");
      SESSIONS.clear();

      try {
         Files.createDirectories(file.getParent());
         eco = Files.exists(file) ? emero.Economy.load(file, cfg) : new emero.Economy(cfg);
         ConfigIO.loadCatalog(eco, dir);
         Path reforgedBackup = reforgedFile.resolveSibling("reforged.pre-v2.bak");
         if (Files.exists(reforgedFile) && !Files.exists(reforgedBackup)) Files.copy(reforgedFile, reforgedBackup); // migration v1 → v2 réversible
         reforged = Files.exists(reforgedFile) ? emero.Reforged.load(reforgedFile)
            : new emero.Reforged(emero.Reforged.Season.create("saison-1", "Saison 1", System.currentTimeMillis(), emero.Reforged.DEFAULT_SEASON_DAYS));
         ReforgedBridge.initialize(System.currentTimeMillis());
         save();
      } catch (IOException e) {
         throw new IllegalStateException("Impossible de charger l'économie Émero : " + e.getMessage(), e);
      }
   }

   static void save() {
      try {
         // Reforgé d'abord : en cas de coupure entre les deux écritures, une récompense peut au pire
         // être non versée (réclamable à nouveau après correction), jamais versée deux fois.
         if (reforged != null && reforgedFile != null) reforged.save(reforgedFile);
         eco.save(file);
      } catch (IOException e) {
         EmeroMod.LOGGER.error("Sauvegarde Émero impossible", e);
      }
   }

   static Path backup() throws IOException {
      save();
      Path b = file.resolveSibling("backup-" + System.currentTimeMillis() + ".dat");
      Files.copy(file, b);
      return b;
   }

   private static int announced = -1;

   static void periodic(long now) {
      eco.periodic(now);
   }

   /** Annonce dans le chat les changements d'état de la banque (faillite = hyperinflation). */
   static void announceBank(MinecraftServer server) {
      if (eco == null) {
         return;
      }

      int st = eco.bankState;
      if (announced < 0) {
         announced = st;
         return;
      }

      if (st != announced) {
         announced = st;
         String msg = st >= 2
            ? "⚠ [Émero] LA BANQUE EST EN FAILLITE : les prix explosent, prêts et achats de terrain gelés, primes suspendues !"
            : st == 1 ? "[Émero] La banque est sous tension : liquidité faible, primes réduites." : "[Émero] La banque est rétablie : les prix redescendent progressivement.";
         server.getPlayerList().broadcastSystemMessage(Component.literal(msg), false);
      }
   }

   static void announceEvents(MinecraftServer server) {
      if (eco == null) {
         return;
      }

      for (String m : eco.drainBroadcasts()) {
         server.getPlayerList().broadcastSystemMessage(Component.literal(m), false);
      }
   }

   public static boolean isAdmin(ServerPlayer p) {
      return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(p.createCommandSourceStack());
   }

   // ------------------------------------------------------------------ terminal bancaire

   static void openTerminal(ServerPlayer p, BlockPos pos) {
      if (eco == null) {
         return;
      }

      synchronized (Service.class) {
         SESSIONS.put(p.getUUID(), new Session(pos.immutable(), Keys.dim(p.level()), System.currentTimeMillis()));
      }

      Net.open(p, 2);
   }

   static void onLogout(ServerPlayer p) {
      synchronized (Service.class) {
         SESSIONS.remove(p.getUUID());
      }
   }

   /** Session de terminal valide (même dimension, à portée, bloc toujours présent, non expirée) ou null. */
   private static Session session(ServerPlayer p, long now) {
      Session s = SESSIONS.get(p.getUUID());
      if (s == null) {
         return null;
      }

      boolean ok = now - s.last <= eco.cfg.bankSessionSec * 1000L
         && Keys.dim(p.level()).equals(s.dim)
         && p.distanceToSqr(s.pos.getX() + 0.5, s.pos.getY() + 0.5, s.pos.getZ() + 0.5) <= 64.0
         && EmeroBlocks.isTerminal(p.level().getBlockState(s.pos).getBlock());
      if (!ok) {
         SESSIONS.remove(p.getUUID());
         return null;
      }

      return s;
   }

   /** Exige une session de terminal déverrouillée par mot de passe. */
   private static void requireBank(ServerPlayer p, long now) {
      Session s = session(p, now);
      if (s == null) {
         throw new emero.EmeroException("Cette opération nécessite un terminal bancaire : approchez-vous d'un terminal et ouvrez-le.");
      }

      if (!s.unlocked) {
         throw new emero.EmeroException("Déverrouillez d'abord votre compte avec votre mot de passe.");
      }

      s.last = now;
   }

   private static emero.Claim.Key target(String s) {
      try {
         return emero.Claim.Key.decode(s);
      } catch (RuntimeException e) {
         throw new emero.EmeroException("Chunk invalide.");
      }
   }

   // ------------------------------------------------------------------ actions

   static synchronized String act(ServerPlayer p, String[] r) {
      long now = System.currentTimeMillis();
      UUID id = p.getUUID();
      String action = r[0];
      String s = r[1];
      String req = r[4];
      String x = r[7];
      String y = r[8];
      long a = num(r[2]);
      long b = num(r[3]);
      emero.Config c = eco.cfg;

      try {
         switch (action) {
            case "open":
            case "refresh":
               return "";
            case "unlock": {
               Session ss = session(p, now);
               if (ss == null) {
                  throw new emero.EmeroException("Terminal hors de portée ou session expirée : rouvrez le terminal.");
               }

               eco.checkPassword(id, x, now);
               ss.unlocked = true;
               ss.last = now;
               return "Compte déverrouillé.";
            }
            case "lock": {
               Session ss = SESSIONS.get(id);
               if (ss != null) {
                  ss.unlocked = false;
               }

               return "Compte verrouillé.";
            }
            case "setpass": {
               Session ss = session(p, now);
               if (ss == null) {
                  throw new emero.EmeroException("Le mot de passe se définit depuis un terminal bancaire.");
               }

               boolean had = eco.profile(id).hasPassword();
               if (had && !ss.unlocked) {
                  throw new emero.EmeroException("Déverrouillez d'abord votre compte.");
               }

               eco.setPassword(id, x, y, now);
               ss.unlocked = true;
               ss.last = now;
               save();
               return had ? "Mot de passe modifié." : "Mot de passe créé : compte déverrouillé.";
            }
            case "pay":
               return pay(p, s, a, req, now);
            case "deposit":
               requireBank(p, now);
               if (Inv.count(p, Items.EMERALD) < a) {
                  throw new emero.EmeroException("Vous n'avez pas assez d'émeraudes simples.");
               }
               if (c.minedEmeraldsOnly != 0L && eco.minedEmeraldsAvailable(id) < a) {
                  throw new emero.EmeroException("Dépôt refusé : seules les émeraudes réellement minées sont éligibles (" + eco.minedEmeraldsAvailable(id) + " disponible(s)).");
               }

               Inv.remove(p, Items.EMERALD, a);
               try {
                  long before = eco.balance(id);
                  eco.deposit(req, id, a, now);
                  return "Dépôt de " + a + " émeraude(s) : +" + fmt(eco.balance(id) - before) + ".";
               } catch (RuntimeException e) {
                  Inv.give(p, Items.EMERALD, a);
                  throw e;
               }
            case "withdraw": {
               requireBank(p, now);
               long before = eco.balance(id);
               eco.withdraw(req, id, a, now);
               Inv.give(p, Items.EMERALD, a);
               return "Retrait de " + a + " émeraude(s) : -" + fmt(before - eco.balance(id)) + ".";
            }
            case "buy": {
               net.minecraft.world.item.Item it = Inv.item(s);
               if (it == null) {
                  throw new emero.EmeroException("Objet inconnu : " + s);
               }

               long cost = eco.buy(req, id, s, a, now);
               Inv.give(p, it, a);
               return "Acheté " + a + "x " + eco.items.get(s).name + " pour " + fmt(cost) + ".";
            }
            case "sell": {
               net.minecraft.world.item.Item it = Inv.item(s);
               if (it == null) {
                  throw new emero.EmeroException("Objet inconnu : " + s);
               } else if (!eco.items.containsKey(s)) {
                  throw new emero.EmeroException("Objet non configuré : " + s);
               } else if (Inv.count(p, it) < a) {
                  throw new emero.EmeroException("Vous n'avez pas assez de cet objet (objets renommés/enchantés/abîmés exclus).");
               }

               Inv.remove(p, it, a);
               try {
                  long g = eco.sell(req, id, s, a, now);
                  return "Vendu " + a + "x " + eco.items.get(s).name + " pour " + fmt(g) + " (taxe de vente incluse).";
               } catch (RuntimeException e) {
                  Inv.give(p, it, a);
                  throw e;
               }
            }
            case "loan": {
               requireBank(p, now);
               emero.Loan l = eco.requestLoan(req, id, a, (int)b, now);
               return "Prêt #" + l.id + " accordé : " + fmt(a) + ", à rembourser " + fmt(l.owed()) + ".";
            }
            case "repay":
               requireBank(p, now);
               eco.repay(req, id, a, b, now);
               return "Remboursement de " + fmt(b) + " effectué.";
            case "landbuy": {
               requireBank(p, now);
               emero.Claim.Key k = target(s);
               int pcx = p.blockPosition().getX() >> 4;
               int pcz = p.blockPosition().getZ() >> 4;
               if (!k.dim().equals(Keys.dim(p.level())) || Math.abs(k.x() - pcx) > c.landBuyRadius || Math.abs(k.z() - pcz) > c.landBuyRadius) {
                  throw new emero.EmeroException("Ce chunk est trop loin de vous (rayon " + c.landBuyRadius + " chunks).");
               }

               long before = eco.balance(id);
               EmeroMod.LOGGER.debug("achat de chunk {} par {}", s, p.getName().getString());
               emero.Land.buy(eco, req, id, k.dim(), k.x(), k.z(), now);
               save();
               return "Chunk " + k.x() + ", " + k.z() + " acheté pour " + fmt(before - eco.balance(id)) + ".";
            }
            case "landsell": {
               requireBank(p, now);
               emero.Claim.Key k = target(s);
               long v = emero.Land.sell(eco, req, id, k.dim(), k.x(), k.z(), now);
               return "Chunk revendu à la banque pour " + fmt(v) + ".";
            }
            case "landabandon": {
               requireBank(p, now);
               emero.Claim.Key k = target(s);
               emero.Land.abandon(eco, req, id, k.dim(), k.x(), k.z(), now);
               return "Chunk abandonné.";
            }
            case "paytax": {
               requireBank(p, now);
               long v = emero.Land.payArrears(eco, req, id, now);
               return "Arriérés de taxes payés : " + fmt(v) + ".";
            }
            case "bankrupt": {
               requireBank(p, now);
               emero.Bankruptcy.declare(eco, id, now, true);
               save();
               return "Faillite prononcée : dettes effacées, vous êtes interdit bancaire temporairement.";
            }
            case "insure": {
               if (c.expInsureOn == 0L) throw new emero.EmeroException("L'assurance est désactivée par l'administrateur.");
               eco.extras.insure(eco, id, (int)Math.max(0L, Math.min(3L, a)));
               save();
               int plan = eco.extras.insurancePlan(id);
               return plan == 0 ? "Assurance résiliée." : "Formule " + List.of("", "STANDARD", "PLUS", "PREMIUM").get(plan)
                  + " activée : " + fmt(eco.extras.insuranceCost(eco, id)) + "/période · couverture " + eco.extras.insurancePayoutPct(eco, id) + " % .";
            }
            case "company":
               return companyAction(p, s, a, b, x, now, req);
            case "rules": {
               emero.Claim.Key k = target(s);
               int n = emero.Land.setRules(eco, id, k.dim(), k.x(), k.z(), (int)a, (int)b, "ALL".equals(x));
               return "Règles mises à jour (" + n + " chunk(s)).";
            }
            case "expl": {
               emero.Claim.Key k = target(s);
               emero.Land.setExplosions(eco, id, k.dim(), k.x(), k.z(), a == 1L, "ALL".equals(x));
               return a == 1L ? "Explosions autorisées dans le chunk." : "Explosions bloquées dans le chunk.";
            }
            case "trust": {
               emero.Claim.Key k = target(s);
               UUID friend = eco.findByName(x);
               if (friend == null) {
                  throw new emero.EmeroException("Joueur inconnu : « " + x + " ».");
               }

               emero.Land.trust(eco, id, friend, k.dim(), k.x(), k.z(), a == 1L, "ALL".equals(y));
               return (a == 1L ? "Ami ajouté : " : "Ami retiré : ") + eco.nameOf(friend) + ".";
            }
            case "admin":
               return admin(p, s, now);
            default:
               throw new emero.EmeroException("Action inconnue.");
         }
      } catch (emero.EmeroException e) {
         return "✖ " + e.getMessage();
      } catch (ArithmeticException e) {
         return "✖ Montant trop élevé.";
      }
   }

   static synchronized String pay(ServerPlayer from, String toName, long amt, String req, long now) {
      UUID to = eco.findByName(toName);
      if (to == null) {
         throw new emero.EmeroException("Joueur inconnu : « " + toName + " » (il doit s'être connecté au moins une fois depuis l'installation d'Émero).");
      }

      boolean terminal = false;
      Session s = session(from, now);
      if (s != null && s.unlocked) {
         terminal = true;
         s.last = now;
      }

      eco.transfer(req, from.getUUID(), to, amt, now, !terminal);
      ServerPlayer online = from.level().getServer().getPlayerList().getPlayer(to);
      if (online != null) {
         notifyPending(online);
         return "Envoyé " + fmt(amt) + " à " + eco.nameOf(to) + ".";
      }

      save();
      return "Envoyé " + fmt(amt) + " à " + eco.nameOf(to) + " (hors ligne : il le verra à sa reconnexion).";
   }

   static synchronized void notifyPending(ServerPlayer p) {
      for (String m : eco.takeNotices(p.getUUID())) {
         p.sendSystemMessage(Component.literal("[Émero] " + m));
      }
   }

   static synchronized void onLogin(ServerPlayer p) {
      if (eco != null) {
         eco.registerName(p.getUUID(), p.getName().getString());
         List<String> pending = eco.notices.get(p.getUUID());
         if (pending != null && !pending.isEmpty()) {
            p.sendSystemMessage(Component.literal("[Émero] Pendant votre absence — solde actuel : " + fmt(eco.balance(p.getUUID()))));
            notifyPending(p);
         }

         save();
      }
   }

   /** Actions des sociétés depuis l'interface graphique. Les autorisations restent vérifiées par Extras. */
   private static String companyAction(ServerPlayer p, String command, long a, long b, String x, long now, String req) {
      if (eco.cfg.companiesOn == 0L) throw new emero.EmeroException("Les entreprises sont désactivées par l'administrateur.");
      String[] parts = command.split(":", 2);
      String verb = parts[0];
      long companyId = parts.length > 1 ? num(parts[1]) : 0L;
      UUID player = p.getUUID();
      String result;
      switch (verb) {
         case "create":
            if (x == null || x.isBlank()) throw new emero.EmeroException("Donnez un nom à votre entreprise.");
            emero.Extras.Company created = eco.extras.createCompany(eco, player, x.trim(), now);
            result = "Entreprise créée : #" + created.id + " « " + created.name + " » · 10 000 parts émises.";
            break;
         case "deposit":
            result = eco.extras.depositCompany(eco, player, companyId, a, now);
            break;
         case "withdraw":
            result = eco.extras.withdrawCompany(eco, player, companyId, a, now);
            break;
         case "offer":
            result = eco.extras.offerCompanyShares(eco, player, companyId, a, b);
            break;
         case "invest":
            result = eco.extras.buyCompanyShares(eco, player, companyId, a, now);
            break;
         case "hire": {
            UUID target = eco.findByName(x);
            if (target == null) throw new emero.EmeroException("Joueur inconnu : « " + x + " ».");
            result = eco.extras.hire(eco, player, companyId, target, a, now);
            break;
         }
         case "salary": {
            UUID target = eco.findByName(x);
            if (target == null) throw new emero.EmeroException("Joueur inconnu : « " + x + " ».");
            result = eco.extras.setWage(eco, player, companyId, target, a, now);
            break;
         }
         case "fire": {
            UUID target = eco.findByName(x);
            if (target == null) throw new emero.EmeroException("Joueur inconnu : « " + x + " ».");
            result = eco.extras.fire(eco, player, companyId, target, now);
            break;
         }
         case "dividends":
            result = eco.extras.distributeDividends(eco, player, companyId, a, now);
            break;
         case "sell": {
            String itemId = x == null ? "" : x.trim();
            if (!itemId.contains(":")) itemId = "minecraft:" + itemId;
            net.minecraft.world.item.Item item = Inv.item(itemId);
            if (item == null || a <= 0L || Inv.count(p, item) < a) throw new emero.EmeroException("Objet inconnu ou quantité insuffisante dans l'inventaire.");
            Inv.remove(p, item, a);
            try {
               long gain = eco.sellToCompany(req, player, companyId, itemId, a, now);
               result = "Vente pour l'entreprise : +" + fmt(gain) + " dans sa trésorerie.";
            } catch (RuntimeException ex) {
               Inv.give(p, item, a);
               throw ex;
            }
            break;
         }
         default:
            throw new emero.EmeroException("Action d'entreprise inconnue.");
      }
      save();
      return result;
   }

   private static String admin(ServerPlayer p, String sub, long now) {
      if (!isAdmin(p)) {
         EmeroMod.LOGGER.warn("Action admin refusée pour {}", p.getName().getString());
         throw new emero.EmeroException("Permission refusée.");
      }

      EmeroMod.LOGGER.info("[ADMIN] {} -> {}", p.getName().getString(), sub);
      int colon = sub.indexOf(':');
      if (colon > 0) {
         String verb = sub.substring(0, colon);
         String arg = sub.substring(colon + 1);
         switch (verb) {
            case "bankrupt": {
               UUID t = eco.findByName(arg);
               if (t == null) {
                  throw new emero.EmeroException("Joueur inconnu : " + arg);
               }

               emero.Bankruptcy.declare(eco, t, now, false, true);
               save();
               return "Faillite imposée à " + eco.nameOf(t) + ".";
            }
            case "pardon": {
               UUID t = eco.findByName(arg);
               if (t == null) {
                  throw new emero.EmeroException("Joueur inconnu : " + arg);
               }

               boolean was = emero.Bankruptcy.pardon(eco, t, now);
               save();
               return was ? "Interdit bancaire levé pour " + eco.nameOf(t) + "." : eco.nameOf(t) + " n'est pas en faillite.";
            }
            case "bankstate": {
               eco.bankOverride = arg.equals("auto") ? -1 : (int)Math.max(0L, Math.min(2L, num(arg)));
               emero.Bankruptcy.updateState(eco);
               save();
               return eco.bankOverride < 0 ? "État de la banque : automatique." : "État de la banque imposé : " + eco.bankOverride + " (0 stable, 1 tension, 2 crise).";
            }
            default:
               throw new emero.EmeroException("Action admin inconnue.");
         }
      }

      switch (sub) {
         case "prices":
            eco.updatePrices(now);
            return "Prix actualisés.";
         case "loans":
            eco.processLoans(now);
            return "Échéances traitées.";
         case "taxes":
            eco.lastTaxMs = now - eco.cfg.taxIntervalMs;
            eco.processTaxes(now);
            return "Période de taxes foncières prélevée.";
         case "state":
            emero.Bankruptcy.updateState(eco);
            return "État de la banque recalculé.";
         case "save":
            save();
            return "Économie sauvegardée.";
         case "backup":
            try {
               return "Sauvegarde : " + backup().getFileName();
            } catch (IOException e) {
               throw new emero.EmeroException("Sauvegarde impossible : " + e.getMessage());
            }
         default:
            throw new emero.EmeroException("Action admin inconnue.");
      }
   }

   static long num(String v) {
      try {
         return Long.parseLong(v.trim());
      } catch (NumberFormatException e) {
         return 0L;
      }
   }

   public static String fmt(long amount) {
      return emero.Money.format(amount, eco.cfg.symbol);
   }

   static String clean(String s) {
      return s == null ? "" : s.replace('\t', ' ').replace('\n', ' ');
   }

   static long period(int idx) {
      return idx == 0 ? DAY : (idx == 1 ? 604800000L : 2592000000L);
   }

   // ------------------------------------------------------------------ instantané envoyé au client

   private static StringBuilder line(StringBuilder o, Object... f) {
      for (int i = 0; i < f.length; i++) {
         if (i > 0) {
            o.append('\t');
         }

         o.append(f[i]);
      }

      return o.append('\n');
   }

   static synchronized String snapshot(ServerPlayer p, String[] r, String msg) {
      UUID id = p.getUUID();
      long now = System.currentTimeMillis();
      emero.Config c = eco.cfg;
      String graph = r.length > 5 ? r[5] : "index";
      int per = (int)Math.max(0L, Math.min(2L, num(r.length > 6 ? r[6] : "0")));
      boolean admin = isAdmin(p);
      StringBuilder o = new StringBuilder();
      long idxNow = eco.priceIndex();
      long idxChange = 0L;

      for (long[] h : eco.indexHist) {
         if (h[0] >= now - DAY) {
            idxChange = (idxNow - h[1]) * 10000L / Math.max(1L, h[1]);
            break;
         }
      }

      line(o, "H", eco.balance(id), admin ? 1 : 0, clean(c.currencySingular), clean(c.currencyPlural), clean(c.symbol), c.parity,
         eco.effectiveLoanRateBps(), c.maxInstallments, eco.loanCapacity(id), idxNow, idxChange, clean(msg), Math.max(1L, c.priceIntervalTicks / 20L));
      long[] t = eco.totals(id);
      line(o, "S", t[0], t[1], t[2], t[3]);

      // cours de l'émeraude et santé de la banque
      long rateChange = 0L;

      for (long[] h : eco.rateHist) {
         if (h[0] >= now - DAY) {
            rateChange = (eco.emeraldMid() - h[1]) * 10000L / Math.max(1L, h[1]);
            break;
         }
      }

      line(o, "E", eco.emeraldSell(), eco.emeraldBuy(), eco.emeraldMid(), rateChange, c.saleFeeBps, c.mobileTransferCap, eco.mobileLeft(id, now),
         eco.bankState, emero.Bankruptcy.coveragePct(eco), emero.Bankruptcy.defaultPct(eco), eco.bankFunds, c.crisisWithdrawLimit, eco.inflationBps);
      line(o, "V", eco.minedEmeraldsAvailable(id), eco.profile(id).minedEmeraldsTotal, c.minedEmeraldsOnly);

      // Assurance : mêmes paramètres que les commandes serveur, désormais exposés au panneau client.
      line(o, "I", c.expInsureOn, eco.extras.insurancePlan(id),
         c.expInsureCost, c.expInsurePayoutPct,
         c.expInsurePlusCost, c.expInsurePlusPayoutPct,
         c.expInsurePremiumCost, c.expInsurePremiumPayoutPct);
      line(o, "YC", c.companiesOn, c.companyMaxEmployees, c.companyMaxPerOwner, c.companyCreateFee);
      for (emero.Extras.Company company : eco.extras.companies.values()) {
         emero.Extras.Employee ownEmployment = company.employees.get(id);
         boolean owner = company.owner.equals(id);
         boolean member = owner || ownEmployment != null;
         line(o, "Y", company.id, clean(company.name), clean(eco.nameOf(company.owner)), company.treasury,
            company.employees.size(), company.sharesForSale, company.sharePrice, company.lifetimeRevenue,
            company.lifetimePayroll, company.lifetimeDividends, company.shares.getOrDefault(id, 0L), owner ? 1 : 0,
            member ? 1 : 0, ownEmployment == null ? 0L : ownEmployment.wage, ownEmployment == null ? 0L : ownEmployment.arrears, admin ? 1 : 0);
         // Salary details are private: founders and administrators can audit the full team;
         // ordinary employees receive only their own contract and arrears.
         if (owner || admin) {
            for (Entry<UUID, emero.Extras.Employee> employee : company.employees.entrySet()) {
               line(o, "EY", company.id, employee.getKey(), clean(eco.nameOf(employee.getKey())), employee.getValue().wage, employee.getValue().arrears);
            }
         } else if (ownEmployment != null) {
            line(o, "EY", company.id, id, clean(eco.nameOf(id)), ownEmployment.wage, ownEmployment.arrears);
         }
      }

      // session de terminal
      emero.Profile pr = eco.profile(id);
      Session ss = session(p, now);
      long lock = Math.max(0L, (pr.lockedUntil - now + 999L) / 1000L);
      long left = ss == null ? 0L : Math.max(0L, c.bankSessionSec - (now - ss.last) / 1000L);
      line(o, "B", ss != null ? 1 : 0, pr.hasPassword() ? 1 : 0, ss != null && ss.unlocked ? 1 : 0, lock, Math.max(0L, c.bankMaxAttempts - pr.failedAttempts), left,
         c.passMinLen);

      // niveau
      long[] xi = emero.Xp.info(eco, id);
      line(o, "X", xi[0], xi[1], xi[2], xi[3], xi[4], xi[5], emero.Xp.rewardFactorBps(eco), pr.xpCenti);

      // propriété
      int owned = emero.Land.owned(eco, id);
      long nextTotal = owned + 1;
      line(o, "Q", emero.Land.purchasePrice(eco, id), emero.Land.marketLand(eco), emero.Land.taxPerChunk(eco, (int)nextTotal), emero.Land.taxDue(eco, id),
         eco.lastTaxMs + c.taxIntervalMs, owned, c.landMaxPerPlayer, pr.taxArrears, pr.missedPeriods, eco.landDemandBps, Math.min(4L, c.landBuyRadius),
         emero.Land.sellBackValue(eco), c.taxSeizeAfter, emero.Land.requiredLevel(eco, id));
      line(o, "R", pr.bankrupt(now) ? 1 : 0, pr.bankruptUntil, eco.playerOwed(id), emero.Bankruptcy.netWorth(eco, id), pr.bankruptCount, eco.writtenOff);

      for (emero.Claim cl : emero.Land.claimsOf(eco, id)) {
         StringBuilder names = new StringBuilder();

         for (UUID u : cl.trusted) {
            if (names.length() > 0) {
               names.append(',');
            }

            names.append(clean(eco.nameOf(u)));
         }

         line(o, "C", cl.key.encode(), cl.publicFlags, cl.trustedFlags, cl.explosions ? 1 : 0, names, cl.paid);
      }

      String dim = Keys.dim(p.level());
      int pcx = p.blockPosition().getX() >> 4;
      int pcz = p.blockPosition().getZ() >> 4;
      StringBuilder grid = new StringBuilder();

      for (int dz = -4; dz <= 4; dz++) {
         for (int dx = -4; dx <= 4; dx++) {
            emero.Claim cl = emero.Land.at(eco, dim, pcx + dx, pcz + dz);
            grid.append(cl == null ? '.' : cl.owner.equals(id) ? 'M' : cl.trusted.contains(id) ? 'F' : 'O');
         }
      }

      emero.Claim here = emero.Land.at(eco, dim, pcx, pcz);
      line(o, "M", dim, pcx, pcz, grid, here == null ? "" : clean(eco.nameOf(here.owner)));

      PlayerList srv = p.level().getServer().getPlayerList();

      for (Entry<UUID, String> e : eco.names.entrySet()) {
         if (!e.getKey().equals(id)) {
            line(o, "N", clean(e.getValue()), srv.getPlayer(e.getKey()) != null ? 1 : 0);
         }
      }

      for (emero.Tx x : eco.history(id, 15)) {
         int d = emero.Economy.direction(x.type(), id.equals(x.a()));
         line(o, "T", x.time(), x.type(), x.amount(), clean(x.note()), clean(other(p, x)), d < 0 ? "-" : d > 0 ? "+" : "=");
      }

      for (emero.Loan l : eco.loans.values()) {
         if (l.owner.equals(id)) {
            int k = (int)Math.min((long)l.installments, (now - l.startMs) / Math.max(1L, l.intervalMs)) + 1;
            line(o, "L", l.id, l.status, l.principalRemaining, l.owed(), l.installmentAmt, l.paidTotal, l.startMs + Math.min(k, l.installments) * l.intervalMs);
         }
      }

      for (emero.Item i : eco.items.values()) {
         long buy = eco.buyPrice(i);
         long chg = 0L;

         for (long[] hx : i.hist) {
            if (hx[0] >= now - DAY) {
               chg = (buy - hx[1]) * 10000L / Math.max(1L, hx[1]);
               break;
            }
         }

         String[] rq = emero.Jobs.requirement(eco, i.id);
         line(o, "P", i.id, clean(i.name), clean(i.category), buy, eco.sellPrice(i), i.stock, chg, rq == null ? "" : rq[0], rq == null ? "0" : rq[1]);
      }

      for (String job : emero.Jobs.NAMES.keySet()) {
         long[] ji = emero.Jobs.info(eco, id, job);
         line(o, "J", job, emero.Jobs.name(job), ji[0], ji[1], ji[2], ji[3], ji[4], ji[5]);
      }

      for (Entry<String, String> rq : eco.itemReq.entrySet()) {
         emero.Item it = eco.items.get(rq.getKey());
         String[] sp = rq.getValue().split(":");
         if (it != null && sp.length == 2) {
            line(o, "U", it.id, clean(it.name), sp[0], sp[1]);
         }
      }

      graph(o, graph, per, now, admin);
      if (admin) {
         line(o, "A", eco.circulating(), eco.shopFunds, eco.bankFunds, eco.emeralds, eco.issued, eco.outstandingPrincipal(), eco.lateLoans().size(),
            eco.invariantOk() ? 1 : 0, clean(c.villagerMode), clean(c.blockedVillagerResults), eco.writtenOff);
      }

      return o.toString();
   }

   private static String other(ServerPlayer p, emero.Tx x) {
      UUID o = p.getUUID().equals(x.a()) ? x.b() : x.a();
      return o != null && x.type().equals("TRANSFER") ? eco.nameOf(o) : "";
   }

   private static void graph(StringBuilder o, String key, int per, long now, boolean admin) {
      long from = now - period(per);
      List<long[]> s1 = new ArrayList<>();
      List<long[]> s2 = new ArrayList<>();
      String l1 = key;
      String l2 = "";
      if (!key.startsWith("price:") && !key.startsWith("stock:")) {
         switch (key) {
            case "index":
               l1 = "Indice des prix (x100)";
               copy(eco.indexHist, s1, from);
               break;
            case "rate":
               l1 = "Cours moyen de l'émeraude (Émeri)";
               copy(eco.rateHist, s1, from);
               break;
            case "supply":
               l1 = "Monnaie sur les comptes joueurs";
               copy(eco.supplyHist, s1, from);
               break;
            case "loans":
               l1 = "Encours de prêts (principal)";
               l2 = "Remboursements (volume)";
               copy(eco.loanHist, s1, from);
               buckets(s2, per, now, "REPAY", "AUTO_REPAY");
               break;
            case "volume":
               l1 = "Volume des transactions";
               buckets(s1, per, now, "TRANSFER", "BUY", "SELL", "DEPOSIT", "WITHDRAW");
               break;
            case "mvolume":
               l1 = "Marché : achats (volume)";
               l2 = "Marché : ventes (volume)";
               buckets(s1, per, now, "BUY");
               buckets(s2, per, now, "SELL");
               break;
            case "cvolume":
               l1 = "Banque : dépôts (volume)";
               l2 = "Banque : retraits (volume)";
               buckets(s1, per, now, "DEPOSIT");
               buckets(s2, per, now, "WITHDRAW");
               break;
            case "reserves":
               l1 = "Réserves physiques (émeraudes)";
               if (admin) {
                  copy(eco.reserveHist, s1, from);
               }
         }
      } else {
         emero.Item i = eco.items.get(key.substring(6));
         if (i != null) {
            boolean price = key.startsWith("price:");
            l1 = i.name + (price ? " : prix d'achat" : " : stock");
            l2 = price ? "prix de vente" : "";

            for (long[] h : i.hist) {
               if (h[0] >= from) {
                  s1.add(new long[]{h[0], price ? h[1] : h[3]});
                  if (price) {
                     s2.add(new long[]{h[0], h[2]});
                  }
               }
            }
         }
      }

      line(o, "G", clean(l1), pts(s1), clean(l2), pts(s2));
   }

   private static void copy(List<long[]> src, List<long[]> dst, long from) {
      for (long[] h : src) {
         if (h[0] >= from) {
            dst.add(new long[]{h[0], h[1]});
         }
      }
   }

   private static void buckets(List<long[]> dst, int per, long now, String... types) {
      int n = per == 0 ? 24 : (per == 1 ? 28 : 30);
      long size = period(per) / n;
      long[] v = new long[n];
      long start = now - period(per);

      for (emero.Tx t : eco.log) {
         if (t.time() >= start) {
            for (String ty : types) {
               if (t.type().equals(ty)) {
                  int k = (int)Math.min((long)(n - 1), (t.time() - start) / size);
                  v[k] += t.amount();
                  break;
               }
            }
         }
      }

      for (int k = 0; k < n; k++) {
         dst.add(new long[]{start + k * size, v[k]});
      }
   }

   private static String pts(List<long[]> s) {
      StringBuilder b = new StringBuilder();
      int step = Math.max(1, s.size() / 90);

      for (int i = 0; i < s.size(); i += step) {
         b.append(s.get(i)[0]).append(',').append(s.get(i)[1]).append(';');
      }

      if (!s.isEmpty() && (s.size() - 1) % step != 0) {
         b.append(s.get(s.size() - 1)[0]).append(',').append(s.get(s.size() - 1)[1]).append(';');
      }

      return b.toString();
   }
}
