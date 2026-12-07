package emero;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;

public class EconomyTests {
    static int ok = 0, ko = 0;
    static final UUID A = UUID.nameUUIDFromBytes("a".getBytes()), B = UUID.nameUUIDFromBytes("b".getBytes());
    static final long H = 3600_000L, D = 24 * H;
    static void t(String name, Runnable r) {
        try { r.run(); ok++; System.out.println("OK   " + name); }
        catch (Throwable e) { ko++; System.out.println("FAIL " + name + " -> " + e); }
    }
    static void check(boolean c, String m) { if (!c) throw new AssertionError(m); }
    static void refused(String m, Runnable r) { try { r.run(); } catch (EmeroException e) { return; } throw new AssertionError("aurait dû être refusé : " + m); }
    static Economy eco() { Config c = new Config(); c.minedEmeraldsOnly = 0L; c.jobRequirements = 0L; c.emeraldSpreadBps = 0L; Economy e = new Economy(c); Catalog.defaults(e); return e; }

    public static void main(String[] a) throws Exception {
        t("dépôt crédite 100 Émeri/émeraude", () -> { Economy e = eco(); e.deposit("r1", A, 5, 0); check(e.balance(A) == 500 && e.emeralds == 5, "solde"); check(e.invariantOk(), "inv"); });
        t("dépôt double (même requête) refusé", () -> { Economy e = eco(); e.deposit("r1", A, 5, 0); refused("doublon", () -> e.deposit("r1", A, 5, 0)); check(e.balance(A) == 500, "solde"); });
        t("retrait refusé si réserves insuffisantes", () -> { Economy e = eco(); e.deposit("d", A, 2, 0); e.adminIssue(B, 100000, "test", 0); refused("réserves", () -> e.withdraw("w", B, 5, 0)); check(e.balance(B) == 100000 && e.emeralds == 2, "inchangé"); });
        t("retrait OK et réserves décrémentées", () -> { Economy e = eco(); e.deposit("d", A, 3, 0); e.withdraw("w", A, 2, 1); check(e.balance(A) == 100 && e.emeralds == 1 && e.invariantOk(), "état"); });
        t("pas de solde négatif", () -> { Economy e = eco(); refused("solde", () -> e.transfer("t", A, B, 1, 0)); refused("montant<=0", () -> e.transfer("t2", A, B, -5, 0)); });
        t("virement conserve la masse monétaire", () -> { Economy e = eco(); e.deposit("d", A, 10, 0); long m = e.totalMoney(); e.transfer("t", A, B, 300, 1); check(e.balance(A) == 700 && e.balance(B) == 300 && e.totalMoney() == m, "masse"); });
        t("virement doublon refusé", () -> { Economy e = eco(); e.deposit("d", A, 10, 0); e.transfer("t", A, B, 300, 1); refused("doublon", () -> e.transfer("t", A, B, 300, 2)); check(e.balance(B) == 300, "B"); });
        t("débordement refusé", () -> { Economy e = eco(); try { e.deposit("x", A, Long.MAX_VALUE, 0); throw new AssertionError("overflow"); } catch (ArithmeticException ex) { } });
        t("boutique : achat/vente atomiques", () -> { Economy e = eco(); e.deposit("d", A, 10, 0); long s0 = e.items.get("minecraft:iron_ingot").stock; long cost = e.buy("b", A, "minecraft:iron_ingot", 10, 1);
            check(e.items.get("minecraft:iron_ingot").stock == s0 - 10 && e.balance(A) == 1000 - cost && e.invariantOk(), "achat"); long gain = e.sell("s", A, "minecraft:iron_ingot", 10, 2); check(gain < cost && e.invariantOk(), "écart achat/vente"); });
        t("boutique : stock insuffisant refusé", () -> { Economy e = eco(); e.adminIssue(A, 1_000_000, "t", 0); refused("stock", () -> e.buy("b", A, "minecraft:diamond", 33, 0)); });
        t("boutique : budget insuffisant refusé", () -> { Economy e = eco(); e.shopFunds = 5; e.issued = e.totalMoney(); refused("budget", () -> e.sell("s", A, "minecraft:diamond", 10, 0)); });
        t("objet non configuré refusé (pas de valeur arbitraire)", () -> { Economy e = eco(); refused("inconnu", () -> e.buy("b", A, "mod:truc", 1, 0)); });
        t("prix : planchers/plafonds et pas max 5 %", () -> { Economy e = eco(); Item i = e.items.get("minecraft:diamond"); e.adminIssue(A, 1_000_000, "t", 0); e.buy("b", A, "minecraft:diamond", 32, 0);
            long prev = i.mid; for (int k = 1; k <= 100; k++) { e.updatePrices(k * H); check(Math.abs(i.mid - prev) <= prev * 500 / 10000 + 1, "pas trop grand (à l'arrondi près)"); check(i.mid >= i.min && i.mid <= i.max, "bornes"); prev = i.mid; } check(i.mid > i.base, "hausse si stock vide"); });
        t("prix : surplus fait baisser, achat/vente cohérents", () -> { Economy e = eco(); Item i = e.items.get("minecraft:iron_ingot"); i.stock = 1000; for (int k = 1; k <= 50; k++) e.updatePrices(k * H); check(i.mid < i.base, "baisse"); check(e.sellPrice(i) <= e.buyPrice(i), "écart"); });
        t("prix : une transaction isolée limitée", () -> { Economy e = eco(); Item i = e.items.get("minecraft:coal"); e.adminIssue(A, 1_000_000, "t", 0); e.buy("b", A, "minecraft:coal", 256, 0); e.updatePrices(H); check(i.midMilli <= i.base * 1080, "achat (+2 %) puis actualisation (+5 %) : borné"); });
        t("prix : monnaie en circulation influence", () -> { Economy e = eco(); Economy f = eco(); f.adminIssue(A, 3_000_000, "t", 0); for (int k = 1; k <= 30; k++) { e.updatePrices(k * H); f.updatePrices(k * H); } check(f.items.get("minecraft:iron_ingot").mid > e.items.get("minecraft:iron_ingot").mid, "inflation"); });
        t("dépôt d'émeraudes sans effet uniforme disproportionné", () -> { Economy e = eco(); e.deposit("d", A, 100, 0); long before = e.priceIndex(); e.updatePrices(H); check(e.priceIndex() - before <= 100, "indice quasi stable (≤1 point)"); });
        t("indice : base 100 et variation", () -> { Economy e = eco(); check(e.priceIndex() == 10000, "100,00"); e.items.get("minecraft:coal").setMid(e.items.get("minecraft:coal").mid * 2); check(e.priceIndex() > 10000, "hausse"); });
        t("cours indexé : suit le panier sans saut brutal", () -> { Economy e = eco(); long before = e.rateMilli; Item i = e.items.get("minecraft:diamond"); i.setMid(i.mid * 2); e.updatePrices(H); check(e.rateMilli > before, "le cours suit la hausse du panier"); check(e.rateMilli <= before + before * e.cfg.emeraldMaxStepBps / 10000 + 1, "variation lissée"); check(e.rateHist.size() == 1 && e.rateHist.get(0)[1] == e.emeraldMid(), "historique du cours"); });
        t("cours indexé : amplitude maximale respectée", () -> { Economy e = eco(); e.cfg.emeraldMaxStepBps = 10000L; e.cfg.emeraldMaxSwingBps = 1000L; for (Item i : e.items.values()) i.setMid(i.base * 10L); e.updatePrices(H); check(e.emeraldMid() <= e.cfg.parity * 110L / 100L + 1L, "plafond +10 % : " + e.emeraldMid()); });
        t("provenance : dépôt réservé aux émeraudes minées", () -> { Config c = new Config(); c.emeraldSpreadBps = 0L; Economy e = new Economy(c); Catalog.defaults(e); refused("émeraudes non minées", () -> e.deposit("nonmine", A, 1, 0)); e.recordMinedEmeralds(A, 3, 1); e.deposit("mine", A, 2, 2); check(e.minedEmeraldsAvailable(A) == 1 && e.profile(A).minedEmeraldsTotal == 3 && e.balance(A) == 200, "crédit miné consommé une seule fois"); refused("crédit épuisé", () -> e.deposit("again", A, 2, 3)); });
        t("provenance : compteur disponible persistant", () -> { try { Config c = new Config(); c.emeraldSpreadBps = 0L; Economy e = new Economy(c); Catalog.defaults(e); e.recordMinedEmeralds(A, 7, 1); e.deposit("dep", A, 4, 2); Path f = Files.createTempFile("emero-mine", ".dat"); e.save(f); Economy g = Economy.load(f, new Config()); check(g.minedEmeraldsAvailable(A) == 3 && g.profile(A).minedEmeraldsTotal == 7, "compteur après redémarrage"); } catch (java.io.IOException ex) { throw new RuntimeException(ex); } });
        t("historiques réels, élagage de rétention", () -> { Economy e = eco(); e.cfg.historyRetentionMs = 5 * H; for (int k = 1; k <= 20; k++) e.updatePrices(k * H); check(e.items.get("minecraft:coal").hist.size() <= 6 && e.indexHist.size() <= 6 && !e.indexHist.isEmpty(), "taille"); });
        t("prêt : crée des Émeri dans les plafonds", () -> { Economy e = eco(); e.deposit("d", A, 100, 0); long cap = e.loanCapacity(B);
            check(cap == Math.min(50_000, 100 * 100 * 100 / 20 - 0), "capacité " + cap); long m = e.totalMoney(); Loan l = e.requestLoan("l", B, 1000, 5, 0);
            check(e.balance(B) == 1000 && e.totalMoney() == m + 1000 && e.invariantOk() && l.installmentAmt == 220, "prêt " + l.installmentAmt); refused("dépasse", () -> e.requestLoan("l2", B, 60_000, 5, 0)); });
        t("prêt : refus sans réserves (ratio)", () -> { Economy e = eco(); refused("pas de réserves", () -> e.requestLoan("l", B, 1, 3, 0)); });
        t("prêt : remboursement intérêts d'abord, trésorerie banque", () -> { Economy e = eco(); e.deposit("d", A, 100, 0); Loan l = e.requestLoan("l", B, 1000, 5, 0); e.adminIssue(B, 500, "t", 0);
            e.repay("r1", B, l.id, 100, 1); check(l.interestPaid == 100 && l.principalRemaining == 1000 && e.bankFunds == 100, "intérêts d'abord");
            e.repay("r2", B, l.id, 1000, 2); check(l.status == Loan.Status.PAID && e.bankFunds == 1100 && e.invariantOk(), "soldé"); check(e.loanCapacity(B) == 50_000 - 0 || e.loanCapacity(B) > 0, "capacité libérée"); });
        t("prêt : échéance auto-prélevée si fonds", () -> { Economy e = eco(); e.deposit("d", A, 100, 0); Loan l = e.requestLoan("l", B, 1000, 5, 0); e.processLoans(D); check(l.paidTotal == 220 && l.status == Loan.Status.ACTIVE, "échéance 1"); });
        t("prêt : retard, pénalités plafonnées, statut", () -> { Economy e = eco(); e.deposit("d", A, 100, 0); Loan l = e.requestLoan("l", B, 1000, 5, 0); e.accounts.put(B, 0L); e.issued -= 1000;
            for (int k = 1; k <= 40; k++) e.processLoans(k * D); check(l.status == Loan.Status.LATE && !e.lateLoans().isEmpty(), "late"); check(l.penalties > 0 && l.penalties <= 1000 * 2000 / 10000, "plafond " + l.penalties); });
        t("prêt : rattrapage lève le retard", () -> { Economy e = eco(); e.deposit("d", A, 100, 0); Loan l = e.requestLoan("l", B, 1000, 5, 0); e.accounts.put(B, 0L); e.issued -= 1000; e.processLoans(3 * D); check(l.status == Loan.Status.LATE, "late");
            e.adminIssue(B, 5000, "t", 3 * D); e.repay("r", B, l.id, 5000, 3 * D); check(l.status == Loan.Status.PAID, "payé"); });
        t("persistance : redémarrage fidèle (comptes, prêts, prix, doublons)", () -> { try { Economy e = eco(); e.deposit("d", A, 100, 0); Loan l = e.requestLoan("l", B, 1000, 5, 0); e.buy("b", B, "minecraft:coal", 10, 1); e.updatePrices(H);
            Path f = Files.createTempFile("emero", ".dat"); e.save(f); Economy g = Economy.load(f, new Config());
            check(g.balance(A) == e.balance(A) && g.balance(B) == e.balance(B) && g.emeralds == e.emeralds && g.invariantOk(), "comptes");
            check(g.loans.get(l.id).owed() == l.owed() && g.items.get("minecraft:coal").mid == e.items.get("minecraft:coal").mid && g.items.get("minecraft:coal").hist.size() == 1, "prêt/prix/hist");
            check(g.log.size() == e.log.size() && g.indexHist.size() == 1, "journal"); refused("doublon après redémarrage", () -> g.deposit("d", A, 1, 5)); } catch (java.io.IOException ex) { throw new RuntimeException(ex); } });
        t("virement vers un joueur HORS LIGNE : payeur débité, destinataire crédité, notice conservée", () -> { Economy e = eco(); e.registerName(A, "Alexis"); e.registerName(B, "Lamice"); e.deposit("d", A, 10, 0);
            UUID dest = e.findByName("lAmIcE"); check(B.equals(dest), "recherche insensible à la casse"); e.transfer("t", A, dest, 250, 1);
            check(e.balance(A) == 750 && e.balance(B) == 250 && e.invariantOk(), "soldes"); check(e.notices.get(B).size() == 1 && e.notices.get(B).get(0).contains("Alexis"), "notice"); });
        t("reconnexion : notices livrées une seule fois", () -> { Economy e = eco(); e.registerName(A, "Alexis"); e.registerName(B, "Lamice"); e.deposit("d", A, 1, 0); e.transfer("t", A, B, 10, 1); e.transfer("t2", A, B, 20, 2);
            check(e.takeNotices(B).size() == 2, "2 notices"); check(e.takeNotices(B).isEmpty(), "vidées"); });
        t("joueur inconnu non trouvé (jamais connecté)", () -> { Economy e = eco(); check(e.findByName("Fantome") == null, "inconnu"); });
        t("persistance : annuaire, notices et soldes hors ligne après redémarrage", () -> { try { Economy e = eco(); e.registerName(A, "Alexis"); e.registerName(B, "Lamice"); e.deposit("d", A, 2, 0); e.transfer("t", A, B, 70, 1);
            Path f = Files.createTempFile("emero", ".dat"); e.save(f); Economy g = Economy.load(f, new Config());
            check(g.balance(B) == 70 && g.balance(A) == 130 && g.findByName("lamice").equals(B) && g.takeNotices(B).size() == 1 && g.invariantOk(), "état rechargé"); } catch (java.io.IOException ex) { throw new RuntimeException(ex); } });
        t("marché : un achat fait monter le prix IMMÉDIATEMENT (max 2 %), une vente le fait baisser", () -> { Economy e = eco(); Item i = e.items.get("minecraft:iron_ingot"); e.adminIssue(A, 1_000_000, "t", 0);
            long p0 = e.buyPrice(i); e.buy("b1", A, "minecraft:iron_ingot", 200, 1); long p1 = e.buyPrice(i); check(p1 > p0 && i.mid <= i.base * 1020 / 1000 + 1, "hausse immédiate bornée " + p0 + "->" + p1);
            e.sell("s1", A, "minecraft:iron_ingot", 100, 2); check(e.buyPrice(i) <= p1, "un surplus de stock fait baisser"); });
        t("marché : échec d'achat par overflow sans mutation ni consommation du jeton", () -> {
            Economy e = eco(); Item i = e.items.get("minecraft:coal"); e.accounts.put(A, 100000L); e.shopFunds = Long.MAX_VALUE;
            long balance = e.balance(A), stock = i.stock, flow = i.flow;
            try { e.buy("atomic-buy", A, i.id, 1, 0); throw new AssertionError("overflow attendu"); } catch (ArithmeticException expected) { }
            check(e.balance(A) == balance && e.shopFunds == Long.MAX_VALUE && i.stock == stock && i.flow == flow, "achat partiel");
            e.shopFunds = 0L; e.buy("atomic-buy", A, i.id, 1, 1); check(i.stock == stock - 1, "jeton consommé trop tôt");
        });
        t("marché : échec de vente par overflow sans caisse ni stock partiellement modifiés", () -> {
            Economy e = eco(); Item i = e.items.get("minecraft:coal"); i.stock = 10L; e.accounts.put(A, Long.MAX_VALUE);
            e.shopFunds = 100000L; e.bankFunds = 250L;
            long shop = e.shopFunds, bank = e.bankFunds, stock = i.stock, flow = i.flow;
            try { e.sell("atomic-sell", A, i.id, 1, 0); throw new AssertionError("overflow attendu"); } catch (ArithmeticException expected) { }
            check(e.shopFunds == shop && e.bankFunds == bank && i.stock == stock && i.flow == flow, "vente partielle");
            check(!e.seen.contains("atomic-sell"), "jeton consommé avant validation");
        });
        t("titres de progression aux paliers et niveau maximum", () -> {
            check(Levels.title(0).equals("Recrue"), "titre initial");
            check(Levels.title(10).equals("Aventurier"), "titre 10");
            check(Levels.title(50).equals("Maître"), "titre 50");
            check(Levels.title(100).equals("Mythique"), "titre max");
            check(Levels.nextTitleLevel(50, 100) == 60, "prochain palier");
            check(Levels.nextTitleLevel(100, 100) == 0, "palier max");
        });
        t("prêt : overflow du remboursement total refusé avant création", () -> {
            Config c = new Config(); c.minedEmeraldsOnly = 0L; c.jobRequirements = 0L;
            c.reserveRatioPct = 1L; c.globalLoanCap = Long.MAX_VALUE; c.playerLoanCap = Long.MAX_VALUE; c.loanRateBps = 10000L;
            Economy e = new Economy(c); Catalog.defaults(e); e.emeralds = Long.MAX_VALUE;
            long issued = e.issued;
            try { e.requestLoan("loan-overflow", A, Long.MAX_VALUE, 1, 0); throw new AssertionError("overflow attendu"); }
            catch (ArithmeticException expected) { }
            check(e.loans.isEmpty() && e.balance(A) == 0L && e.issued == issued && !e.seen.contains("loan-overflow"), "prêt partiellement créé");
        });
        t("audit monétaire : une somme de soldes qui déborde est invalide", () -> {
            Economy e = eco(); e.accounts.put(A, Long.MAX_VALUE); e.accounts.put(B, 1L);
            check(!e.invariantOk(), "un overflow ne doit pas valider l'invariant");
        });
        t("marché : la demande récente s'estompe à chaque actualisation", () -> { Economy e = eco(); Item i = e.items.get("minecraft:coal"); i.flow = 100; e.updatePrices(H); check(i.flow == 50, "50 %"); e.updatePrices(2 * H); check(i.flow == 25, "25 %"); });
        t("historique : un point toutes les 10 min au plus, même si les prix se recalculent chaque minute", () -> { Economy e = eco(); for (int k = 0; k < 60; k++) e.updatePrices(k * 60_000L);
            check(e.indexHist.size() == 6 && e.items.get("minecraft:coal").hist.size() == 6, "6 points pour 1 h, obtenu " + e.indexHist.size()); });
        t("marché automatique : sans transaction, le prix revient vers sa base quand le stock est normal", () -> { Economy e = eco(); Item i = e.items.get("minecraft:coal"); i.setMid(i.base * 2); for (int k = 1; k <= 40; k++) e.updatePrices(k * 60_000L);
            check(i.mid < i.base * 2 && i.mid >= i.base, "retour vers la base : " + i.mid); });
        t("concurrence : 8 threads, masse conservée", () -> { Economy e = eco(); e.deposit("d", A, 1000, 0); Thread[] th = new Thread[8];
            for (int k = 0; k < 8; k++) { final int n = k; th[k] = new Thread(() -> { for (int j = 0; j < 500; j++) try { e.transfer("t" + n + "_" + j, A, B, 1, j); e.transfer("u" + n + "_" + j, B, A, 1, j); } catch (EmeroException ex) { } }); th[k].start(); }
            for (Thread x : th) try { x.join(); } catch (InterruptedException ex) { } check(e.balance(A) + e.balance(B) == 100_000 && e.invariantOk(), "masse"); });
        t("entreprise : création, frais et invariant monétaire", () -> {
            Economy e = eco(); e.cfg.companyCreateFee = 5000L; e.adminIssue(A, 100_000L, "capital", 0L);
            Extras.Company c = e.extras.createCompany(e, A, "Atelier Titan", 1L);
            check(c.id > 0L && c.shares.get(A) == 10_000L && c.name.equals("Atelier Titan"), "société et capital");
            check(e.balance(A) == 95_000L && e.bankFunds == 5_000L && e.invariantOk(), "frais et invariant");
            refused("nom dupliqué", () -> e.extras.createCompany(e, B, "atelier titan", 2L));
        });
        t("entreprise : apports et retraits déplacent les fonds sans créer de monnaie", () -> {
            Economy e = eco(); e.cfg.companyCreateFee = 0L; e.adminIssue(A, 20_000L, "capital", 0L);
            Extras.Company c = e.extras.createCompany(e, A, "Forge", 1L); long before = e.totalMoney();
            e.extras.depositCompany(e, A, c.id, 5_000L, 2L);
            check(c.treasury == 5_000L && e.extras.escrow == 5_000L && e.invariantOk(), "apport");
            e.extras.withdrawCompany(e, A, c.id, 2_000L, 3L);
            check(c.treasury == 3_000L && e.balance(A) == 17_000L && e.totalMoney() == before && e.invariantOk(), "retrait");
        });
        t("entreprise : investissement en parts et dividendes proportionnels", () -> {
            Economy e = eco(); e.cfg.companyCreateFee = 0L; e.adminIssue(A, 100_000L, "fondateur", 0L); e.adminIssue(B, 300_000L, "investisseur", 0L);
            Extras.Company c = e.extras.createCompany(e, A, "Mine du Nord", 1L);
            e.extras.offerCompanyShares(e, A, c.id, 2_000L, 100L);
            e.extras.buyCompanyShares(e, B, c.id, 2_000L, 2L);
            check(c.shares.get(A) == 8_000L && c.shares.get(B) == 2_000L && c.treasury == 200_000L, "parts et capital investi");
            e.extras.distributeDividends(e, A, c.id, 10_000L, 3L);
            check(e.balance(A) == 108_000L && e.balance(B) == 102_000L, "80/20 des dividendes");
            check(c.treasury == 190_000L && c.lifetimeDividends == 10_000L && e.invariantOk(), "caisse et invariant");
        });
        t("entreprise : salaire en arriéré réglé automatiquement au prochain apport", () -> {
            Economy e = eco(); e.cfg.companyCreateFee = 0L; e.cfg.companyPayrollEveryMs = 1_000L; e.adminIssue(A, 20_000L, "fondateur", 0L);
            e.registerName(A, "Alexis"); e.registerName(B, "Lamice"); Extras.Company c = e.extras.createCompany(e, A, "Atelier", 1L);
            e.extras.hire(e, A, c.id, B, 1_000L, 10L);
            e.extras.tick(e, 1_010L, new Random(1L));
            check(c.employees.get(B).arrears == 1_000L && e.balance(B) == 0L, "arriéré enregistré si caisse vide");
            e.extras.depositCompany(e, A, c.id, 1_000L, 1_011L);
            check(c.employees.get(B).arrears == 0L && e.balance(B) == 1_000L && c.treasury == 0L, "règlement immédiat à l'apport");
            check(e.invariantOk() && e.notices.get(B).size() >= 2, "invariant et notification hors ligne");
        });
        t("entreprise : vente au marché créditée à la trésorerie sociale", () -> {
            Economy e = eco(); e.cfg.companyCreateFee = 0L; e.shopFunds = 500_000L; e.issued = e.totalMoney();
            Extras.Company c = e.extras.createCompany(e, A, "Comptoir", 1L);
            long gain = e.sellToCompany("company-sale-1", A, c.id, "minecraft:iron_ingot", 10L, 2L);
            check(gain > 0L && c.treasury == gain && c.lifetimeRevenue == gain, "recettes en caisse");
            check(e.invariantOk(), "invariant monétaire");
            refused("non-membre", () -> e.sellToCompany("company-sale-2", B, c.id, "minecraft:iron_ingot", 1L, 3L));
        });
        t("entreprise : sauvegarde des actionnaires, salariés, caisse et statistiques", () -> {
            try {
                Economy e = eco(); e.cfg.companyCreateFee = 0L; e.adminIssue(A, 20_000L, "a", 0L); e.adminIssue(B, 200_000L, "b", 0L);
                Extras.Company c = e.extras.createCompany(e, A, "Société Persistante", 1L);
                e.extras.depositCompany(e, A, c.id, 2_000L, 2L); e.extras.offerCompanyShares(e, A, c.id, 1_000L, 200L);
                e.extras.buyCompanyShares(e, B, c.id, 500L, 3L); e.extras.hire(e, A, c.id, B, 300L, 4L);
                e.cfg.expInsureOn = 1L; e.extras.insure(e, B, 2);
                Path f = Files.createTempFile("emero-company", ".dat"); e.save(f); Economy g = Economy.load(f, new Config());
                Extras.Company loaded = g.extras.company(c.id);
                check(loaded.name.equals(c.name) && loaded.treasury == c.treasury && loaded.shares.get(B) == 500L, "société et parts");
                check(loaded.employees.get(B).wage == 300L && g.extras.insurancePlan(B) == 2, "contrat et assurance");
                check(g.extras.escrow == e.extras.escrow && g.invariantOk(), "séquestre et invariant après redémarrage");
            } catch (java.io.IOException ex) { throw new RuntimeException(ex); }
        });
        t("entreprise : licenciement bloqué tant que les salaires dus ne sont pas payés", () -> {
            Economy e = eco(); e.cfg.companyCreateFee = 0L; e.cfg.companyPayrollEveryMs = 1_000L; e.adminIssue(A, 5_000L, "fondateur", 0L);
            Extras.Company c = e.extras.createCompany(e, A, "Atelier libre", 1L); e.extras.hire(e, A, c.id, B, 100L, 10L);
            e.extras.tick(e, 1_010L, new Random(2L));
            refused("salaires impayés", () -> e.extras.fire(e, A, c.id, B, 1_011L));
            e.extras.depositCompany(e, A, c.id, 100L, 1_012L);
            e.extras.fire(e, A, c.id, B, 1_013L);
            check(!c.employees.containsKey(B) && e.balance(B) == 100L && e.invariantOk(), "contrat terminé après règlement");
        });
        t("entreprise : le fondateur conserve au moins 10 % du capital", () -> {
            Economy e = eco(); e.cfg.companyCreateFee = 0L; Extras.Company c = e.extras.createCompany(e, A, "Capital", 1L);
            refused("dilution excessive", () -> e.extras.offerCompanyShares(e, A, c.id, 9_001L, 100L));
            e.extras.offerCompanyShares(e, A, c.id, 9_000L, 100L);
            check(c.sharesForSale == 9_000L, "offre max");
        });
        t("assurance : formules tarifées et couverture distincte", () -> {
            Economy e = eco(); e.cfg.expInsureOn = 1L; e.cfg.expInsureCost = 100L; e.cfg.expInsurePlusCost = 200L; e.cfg.expInsurePremiumCost = 300L;
            e.cfg.expInsurePayoutPct = 50L; e.cfg.expInsurePlusPayoutPct = 75L; e.cfg.expInsurePremiumPayoutPct = 100L;
            e.extras.insure(e, A, 3); check(e.extras.insuranceCost(e, A) == 300L && e.extras.insurancePayoutPct(e, A) == 100L, "premium");
            e.extras.insure(e, A, 2); check(e.extras.insuranceCost(e, A) == 200L && e.extras.insurancePayoutPct(e, A) == 75L, "plus");
            e.extras.insure(e, A, 0); check(e.extras.insurancePlan(A) == 0, "résiliation");
        });
        t("assurance : prime périodique et remboursement de formule premium", () -> {
            Economy e = eco(); e.cfg.expInsureOn = 1L; e.cfg.expInsureEveryMs = 1_000L; e.cfg.expInsurePremiumCost = 300L; e.cfg.expInsurePremiumPayoutPct = 100L;
            e.adminIssue(A, 2_000L, "assuré", 0L); e.bankFunds = 5_000L; e.issued = e.totalMoney(); e.extras.insure(e, A, 3);
            e.extras.tick(e, 1_000L, new Random(3L)); e.extras.tick(e, 2_000L, new Random(3L));
            check(e.balance(A) == 1_700L && e.bankFunds == 5_300L, "prime premium prélevée");
            Claim cl = new Claim(new Claim.Key("minecraft:overworld", 0, 0), A, 0L, 1_000L);
            long refund = e.extras.onSeize(e, A, cl, 2_001L);
            check(refund == 1_000L && e.balance(A) == 2_700L && e.bankFunds == 4_300L && e.invariantOk(), "remboursement 100 %");
        });
        t("entreprise : les salaires échus sont réglés avant retraits et dividendes", () -> {
            Economy e = eco(); e.cfg.companyCreateFee = 0L; e.cfg.companyPayrollEveryMs = 1_000L; e.adminIssue(A, 50_000L, "capital", 0L);
            Extras.Company c = e.extras.createCompany(e, A, "Employeur", 1L);
            e.extras.hire(e, A, c.id, B, 500L, 10L); e.extras.depositCompany(e, A, c.id, 5_000L, 11L);
            e.extras.withdrawCompany(e, A, c.id, 1_000L, 1_011L);
            check(e.balance(B) == 500L && c.treasury == 3_500L, "salaire payé avant le retrait");
            e.extras.distributeDividends(e, A, c.id, 1_000L, 1_012L);
            check(e.balance(A) == 47_000L && e.balance(B) == 500L, "retrait puis dividende après la paie");
            check(c.treasury == 2_500L && c.employees.get(B).arrears == 0L && e.invariantOk(), "arriéré soldé et invariant respecté");
        });
        t("migration : ancienne souscription d'assurance conservée en Standard", () -> {
            Extras x = new Extras(); x.load(("ESC\t0\nI\t" + A + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
            check(x.insurancePlan(A) == 1 && x.insured.contains(A), "migration standard");
        });

        System.out.println("\nRésultat : " + ok + " réussis, " + ko + " échoués");
        System.exit(ko == 0 ? 0 : 1);
    }
}
