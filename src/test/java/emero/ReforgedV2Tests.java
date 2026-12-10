package emero;

import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Tests Reforgé v2 : paliers, saisons, cosmétiques, quêtes enrichies, réseau (instantané) et administration. */
public final class ReforgedV2Tests {
    private static int passed;
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError("ÉCHEC : " + message); passed++; }

    private static Economy economy() { Config c = new Config(); c.minedEmeraldsOnly = 0; c.jobRequirements = 0; return new Economy(c); }
    private static final long NOW = 1_800_000_000_000L;

    public static void run() throws Exception {
        v100();
        trackAndTierClaims();
        tierClaimIsAtomicUnderConcurrency();
        seasonRolloverKeepsCosmetics();
        questFeatures();
        rollbackOnEconomyFailure();
        persistenceAndMigration();
        snapshotRoundTrip();
        adminSecurity();
        System.out.println("OK ReforgedV2Tests — " + passed + " vérifications");
    }

    private static void trackAndTierClaims() {
        Reforged r = new Reforged(Reforged.Season.create("s1", "Saison 1", NOW, 56));
        check(r.track().size() == 50, "50 paliers générés");
        Set<String> ids = new HashSet<>();
        for (var e : r.track().entrySet()) ids.add(e.getValue().id());
        check(ids.size() == 50, "chaque niveau a sa propre récompense (identifiants distincts)");
        check(r.track().get(50).type() == Reforged.RewardType.TROPHY, "le niveau 50 offre le trophée de saison");
        Economy eco = economy(); UUID p = UUID.randomUUID();
        boolean refused = false;
        try { r.claimTier(p, 1, NOW, eco); } catch (EmeroException ex) { refused = true; }
        check(refused, "palier 1 refusé sans le niveau requis");
        r.grantSeasonXp(p, 100 * 5); // niveau 5
        check(r.level(p) == 5 && r.unclaimedTiers(p) == 5, "niveau 5 : 5 paliers à récupérer");
        var c1 = r.claimTier(p, 1, NOW, eco);
        check(c1.ok() && eco.balance(p) == r.track().get(1).amount(), "palier 1 payé au montant exact");
        check(!r.claimTier(p, 1, NOW, eco).ok() && eco.balance(p) == r.track().get(1).amount(), "double réclamation du palier : aucun paiement");
        var got = r.claimAllTiers(p, NOW, eco);
        check(got.size() == 4, "claimAll ne prend que les 4 paliers restants");
        check(r.claimAllTiers(p, NOW, eco).isEmpty(), "claimAll idempotent");
        Reforged.Reward title = r.track().get(5);
        check(title.type() == Reforged.RewardType.TITLE && r.player(p).owned.contains(title.id()), "le palier 5 débloque un titre possédé");
        check(r.titleOf(p).equals(title.name()), "premier titre équipé automatiquement");
        r.equipTitle(p, "");
        check(r.titleOf(p).isEmpty(), "titre retiré");
        boolean bad = false;
        try { r.equipTitle(p, "s1:title-15"); } catch (EmeroException ex) { bad = true; }
        check(bad, "impossible d'équiper un titre non débloqué");
    }

    private static void tierClaimIsAtomicUnderConcurrency() throws Exception {
        Reforged r = new Reforged(Reforged.Season.create("s1", "S", NOW, 10));
        Economy eco = economy(); UUID p = UUID.randomUUID();
        r.grantSeasonXp(p, 100);
        ExecutorService ex = Executors.newFixedThreadPool(8);
        AtomicInteger ok = new AtomicInteger();
        List<Future<?>> fs = new ArrayList<>();
        for (int i = 0; i < 64; i++) fs.add(ex.submit(() -> { if (r.claimTier(p, 1, NOW, eco).ok()) ok.incrementAndGet(); }));
        for (Future<?> f : fs) f.get();
        ex.shutdown();
        check(ok.get() == 1, "64 clics simultanés : une seule réclamation réussie");
        check(eco.balance(p) == r.track().get(1).amount(), "solde exact après 64 clics simultanés");
    }

    private static void seasonRolloverKeepsCosmetics() {
        Reforged r = new Reforged(Reforged.Season.create("s1", "Saison 1", NOW, 5));
        Economy eco = economy(); UUID p = UUID.randomUUID();
        r.grantSeasonXp(p, 100 * 7);
        r.claimAllTiers(p, NOW, eco);
        int ownedBefore = r.player(p).owned.size();
        check(ownedBefore > 0, "cosmétiques obtenus pendant la saison");
        long end = r.season().endsAt();
        check(r.season().state(end) == Reforged.SeasonState.ENDED, "saison terminée à la date de fin");
        check(r.record(p, Reforged.Activity.MINE, "x", 1, end + 1).isEmpty(), "plus de progression après la fin");
        check(r.rollover(end + 1), "rotation automatique de saison");
        check(r.season().id().equals("s2") && r.season().name().equals("Saison 2"), "saison suivante nommée automatiquement");
        check(r.player(p).seasonXp == 0 && r.player(p).tiersClaimed.isEmpty(), "Pass remis à zéro pour la nouvelle saison");
        check(r.player(p).owned.size() == ownedBefore, "récompenses conservées après la fin de la saison");
        check(r.player(p).history.size() == 1 && r.player(p).history.get(0).level() == 7, "historique de saison archivé (niveau 7)");
        boolean locked = false;
        try { r.claimTier(p, 1, end + 2, eco); } catch (EmeroException ex) { locked = true; }
        check(locked, "nouvelle saison : le palier 1 redevient verrouillé jusqu'au niveau 1");
        r.grantSeasonXp(p, 100);
        check(r.claimTier(p, 1, end + 3, eco).ok(), "nouvelle saison : le palier 1 est récupérable à nouveau");
        boolean dup = false;
        try { r.setSeason(Reforged.Season.create("s1", "Rejouée", end, 5)); } catch (IllegalArgumentException ex) { dup = true; }
        check(dup, "identifiant de saison passée non réutilisable");
        r.setFeature("autoseason", false);
        check(!r.rollover(end * 3), "rotation auto désactivable");
    }

    private static void questFeatures() {
        Reforged r = new Reforged(Reforged.Season.create("s1", "S", NOW, 30));
        Economy eco = economy(); UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        r.seedDefaults(); r.seedDefaults();
        long count = r.quests().stream().filter(q -> q.category() == Reforged.Category.STORY).count();
        check(count == 3, "scénario semé une seule fois");
        // scénario : l'étape 2 exige la récupération de l'étape 1
        check(r.record(a, Reforged.Activity.CRAFT, "x", 50, NOW).isEmpty(), "étape 2 verrouillée tant que l'étape 1 n'est pas récupérée");
        check(r.record(a, Reforged.Activity.MINE, "x", 40, NOW).stream().anyMatch(q -> q.id().equals("story-1-pierre")), "étape 1 terminée");
        check(r.record(a, Reforged.Activity.CRAFT, "x", 50, NOW).isEmpty(), "étape 2 toujours verrouillée avant réclamation");
        r.claimQuest(a, "story-1-pierre", NOW, eco);
        check(r.record(a, Reforged.Activity.CRAFT, "x", 20, NOW).stream().anyMatch(q -> q.id().equals("story-2-atelier")), "étape 2 débloquée après réclamation");
        // communautaire
        r.record(a, Reforged.Activity.MINE, "x", 4000, NOW);
        check(r.communityProgress("community-chantier") == 4040, "progression communautaire partagée (40 blocs de l'étape 1 inclus)");
        r.record(b, Reforged.Activity.MINE, "x", 3000, NOW);
        check(r.communityProgress("community-chantier") == 5000, "objectif communautaire plafonné");
        check(r.claimQuest(a, "community-chantier", NOW, eco).ok() && r.claimQuest(b, "community-chantier", NOW, eco).ok(), "les deux contributeurs récupèrent la récompense");
        UUID c = UUID.randomUUID();
        boolean refused = !r.claimQuest(c, "community-chantier", NOW, eco).ok();
        check(refused, "un non-contributeur ne peut pas réclamer");
        // expiration et élagage
        r.addQuest(new Reforged.Quest("daily-old", "Vieille", Reforged.Category.DAILY, Reforged.Activity.FISH, "*", 1, 10, 10, false, null, null, NOW + 1000, ""));
        check(r.record(a, Reforged.Activity.FISH, "x", 1, NOW + 2000).isEmpty(), "une quête expirée ne progresse plus");
        r.addQuest(new Reforged.Quest("daily-keep", "Terminée", Reforged.Category.DAILY, Reforged.Activity.FISH, "*", 1, 10, 10, false));
        r.record(a, Reforged.Activity.FISH, "x", 1, NOW + 2000);
        int pruned = r.pruneRotation(Set.of());
        check(r.quest("daily-old") == null && r.quest("daily-keep") != null && pruned == 1, "élagage : récompense en attente conservée, quête périmée retirée");
        check(r.claimQuest(a, "daily-keep", NOW, eco).ok(), "récompense en attente encore récupérable après élagage");
        // fonctionnalités désactivables
        r.setFeature("quests", false);
        check(r.record(a, Reforged.Activity.KILL, "x", 99, NOW).isEmpty(), "quêtes désactivées : aucune progression");
        check(r.player(a).stats.getOrDefault("KILL", 0L) == 99, "les statistiques restent comptées");
        // description / difficulté dérivées
        Reforged.Quest d = new Reforged.Quest("d", "T", Reforged.Category.DAILY, Reforged.Activity.MINE, "minecraft:coal_ore", 12, 1, 200, false);
        check(d.difficulty() == Reforged.Difficulty.EPIC && d.description().contains("12") && d.description().contains("coal ore"), "description et difficulté déduites");
    }

    private static void rollbackOnEconomyFailure() {
        Reforged r = new Reforged(Reforged.Season.create("s1", "S", NOW, 30));
        Economy eco = economy(); UUID p = UUID.randomUUID();
        r.addQuest(new Reforged.Quest("q", "Q", Reforged.Category.DAILY, Reforged.Activity.MINE, "*", 1, 100, 40, false));
        r.record(p, Reforged.Activity.MINE, "x", 1, NOW);
        eco.issued = Long.MAX_VALUE - 10;
        boolean threw = false;
        try { r.claimQuest(p, "q", NOW, eco); } catch (RuntimeException ex) { threw = true; }
        check(threw, "erreur économique propagée");
        check(!r.player(p).claimed.contains("q") && r.player(p).seasonXp == 0, "état annulé : rien de réclamé, XP intacte");
        eco.issued = 0;
        check(r.claimQuest(p, "q", NOW, eco).ok() && eco.balance(p) == 100, "la réclamation réussit après correction");
    }

    private static void persistenceAndMigration() throws Exception {
        Path v1 = Files.createTempFile("emero-v1", ".dat");
        UUID p = UUID.randomUUID();
        try (DataOutputStream o = new DataOutputStream(Files.newOutputStream(v1))) {
            o.writeInt(0x454D5251); o.writeInt(1);
            o.writeUTF("old"); o.writeUTF("Ancienne"); o.writeLong(NOW); o.writeLong(NOW + 86_400_000L * 10); o.writeInt(50); o.writeLong(100);
            o.writeInt(1); // une quête
            o.writeUTF("mine-x"); o.writeUTF("Mine"); o.writeUTF("DAILY"); o.writeUTF("MINE"); o.writeUTF("*"); o.writeLong(5); o.writeLong(50); o.writeLong(20); o.writeBoolean(false);
            o.writeInt(1); // un joueur
            o.writeLong(p.getMostSignificantBits()); o.writeLong(p.getLeastSignificantBits()); o.writeLong(250);
            o.writeInt(1); o.writeUTF("mine-x"); o.writeLong(5); // progress
            o.writeInt(1); o.writeUTF("mine-x"); // completed
            o.writeInt(1); o.writeUTF("mine-x"); // claimed
            o.writeInt(1); o.writeUTF(p + ":old:mine-x"); // reçus
        }
        Reforged m = Reforged.load(v1);
        check(m.season().id().equals("old") && m.player(p).seasonXp == 250 && m.level(p) == 2, "migration v1 : saison, XP et niveau conservés");
        check(m.track().size() == 50, "migration v1 : piste de 50 paliers installée");
        check(m.player(p).claimed.contains("mine-x") && !m.claimQuest(p, "mine-x", NOW, economy()).ok(), "migration v1 : reçu conservé, pas de double paiement");
        check(m.quest("mine-x").description().length() > 3, "migration v1 : description générée");
        Path v2 = Files.createTempFile("emero-v2", ".dat");
        m.audit("admin", "TEST", "détail", NOW);
        m.setFeature("story", false);
        m.save(v2);
        Reforged back = Reforged.load(v2);
        check(back.player(p).seasonXp == 250 && back.audit().size() == 1 && !back.isEnabled("story"), "v2 : sauvegarde/chargement fidèles");
        check(back.track().equals(m.track()), "v2 : piste identique après rechargement");
        byte[] raw = Files.readAllBytes(v2);
        Files.write(v2, Arrays.copyOf(raw, raw.length - 3));
        boolean corrupt = false;
        try { Reforged.load(v2); } catch (java.io.IOException ex) { corrupt = true; }
        check(corrupt, "fichier tronqué rejeté proprement");
    }

    private static void snapshotRoundTrip() {
        Reforged r = new Reforged(Reforged.Season.create("s1", "Saison 1", NOW, 56));
        Economy eco = economy(); UUID p = UUID.randomUUID();
        eco.registerName(p, "Alex");
        r.seedDefaults();
        r.addQuest(new Reforged.Quest("daily-a", "Veines\tprometteuses", Reforged.Category.DAILY, Reforged.Activity.MINE, "*", 10, 45, 40, false));
        r.record(p, Reforged.Activity.MINE, "x", 10, NOW);
        r.grantSeasonXp(p, 350);
        String data = ReforgedView.build(r, eco, p, NOW, "Bienvenue", true, Set.of("daily-a"));
        ReforgedView.Model m = ReforgedView.parse(data);
        check(m.seasonName.equals("Saison 1") && m.seasonLevel == 3 && m.levels == 50, "S : saison et niveau");
        check(m.tiers.size() == 50 && m.tiers.get(0).state().equals("READY") && m.tiers.get(3).state().equals("LOCKED"), "T : paliers prêts / verrouillés");
        ReforgedView.QuestRow q = m.quests.stream().filter(x -> x.id().equals("daily-a")).findFirst().orElseThrow();
        check(q.state().equals("COMPLETED") && q.progress() == 10 && q.fraction() == 1.0 && q.title().equals("Veines prometteuses"), "Q : quête terminée, tabulation nettoyée");
        check(m.admin && m.message.equals("Bienvenue"), "A/M : indicateur admin et message");
        check(m.jobs.size() == Jobs.NAMES.size(), "J : métiers synchronisés");
        check(Math.abs(m.seasonFraction() - 0.5) < 1e-9, "fraction vers le niveau suivant");
        check(!ReforgedView.parse(ReforgedView.build(r, eco, p, NOW, "", false, Set.of())).admin, "pas de données admin pour un joueur normal");
        check(ReforgedView.parse(ReforgedView.build(r, eco, p, NOW, "", false, Set.of())).quests.stream().anyMatch(x -> x.id().equals("daily-a")), "quête terminée non récupérée visible même hors rotation");
        r.claimAllTiers(p, NOW, eco);
        ReforgedView.Model x = ReforgedView.parse(ReforgedView.open(4) + ReforgedView.celebrate("tier:3", 120, 7) + ReforgedView.note("QUEST", "Titre", "Sous\ttitre")
            + ReforgedView.build(r, eco, p, NOW, "", false, Set.of()));
        check(x.openTab == 4 && x.celebrate.equals("tier:3") && x.celebrateEmeralds == 120 && x.celebrateLevel == 7, "O/C : onglet et animation transmis");
        check(x.notes.size() == 1 && x.notes.get(0)[2].equals("Sous titre"), "N : notification nettoyée");
        check(x.owned.size() == 1 && x.owned.get(0).type() == Reforged.RewardType.COSMETIC && x.owned.get(0).id().equals("cos:aura-ember"), "W : cosmétiques possédés (aura du palier 3)");
        check(x.tiers.get(2).state().equals("CLAIMED"), "T : palier récupéré");
        check(ReforgedView.parse("n'importe quoi\nQ\tx").quests.size() == 1, "analyse tolérante aux lignes incomplètes");
    }

    private static void adminSecurity() {
        Reforged r = new Reforged(Reforged.Season.create("s1", "S", NOW, 30));
        Economy eco = economy(); UUID p = UUID.randomUUID(), t = UUID.randomUUID();
        eco.registerName(t, "Cible");
        var denied = ReforgedActions.handle(r, eco, p, "pirate", false, "rf_a_xp", "Cible", 9999, 0, NOW);
        check(denied.error() && r.player(t).seasonXp == 0, "action admin refusée sans permission serveur");
        check(r.audit().isEmpty(), "aucun audit pour un refus (pas de pollution)");
        var ok = ReforgedActions.handle(r, eco, p, "Boss", true, "rf_a_xp", "Cible", 350, 0, NOW);
        check(!ok.error() && r.level(t) == 3 && r.audit().size() == 1, "XP ajoutée + opération journalisée");
        check(ReforgedActions.handle(r, eco, p, "Boss", true, "rf_a_xp", "Cible", -100000, 0, NOW).error() == false && r.player(t).seasonXp == 0, "XP jamais négative");
        check(ReforgedActions.handle(r, eco, p, "Boss", true, "rf_a_xp", "Inconnu", 1, 0, NOW).error(), "joueur inconnu refusé");
        var q = ReforgedActions.handle(r, eco, p, "Boss", true, "rf_a_quest", "admin-1|Défi admin|SPECIAL|KILL|*|5|30|20|HARD|Tuez 5 monstres", 24, 0, NOW);
        check(!q.error() && r.quest("admin-1").difficulty() == Reforged.Difficulty.HARD && r.quest("admin-1").expiresAt() == NOW + 24 * 3_600_000L, "création de quête par l'admin");
        check(ReforgedActions.handle(r, eco, p, "Boss", true, "rf_a_quest", "mauvais", 0, 0, NOW).error(), "format de quête invalide refusé");
        var tier = ReforgedActions.handle(r, eco, p, "Boss", true, "rf_a_tier", "EMERALDS|custom-1|Super prime|777", 1, 0, NOW);
        check(!tier.error() && r.track().get(1).amount() == 777, "récompense de palier modifiée");
        check(ReforgedActions.handle(r, eco, p, "Boss", true, "rf_a_feature", "inexistante", 0, 0, NOW).error(), "fonctionnalité inconnue refusée");
        var season = ReforgedActions.handle(r, eco, p, "Boss", true, "rf_a_season", "Hiver", 14, 0, NOW);
        check(!season.error() && r.season().name().equals("Hiver") && r.season().endsAt() == NOW + 14 * 86_400_000L, "nouvelle saison de durée libre");
        check(ReforgedActions.handle(r, eco, p, "x", false, "rf_claim", "inexistante", 0, 0, NOW).error(), "réclamation d'une quête inconnue refusée");
        check(ReforgedActions.handle(r, eco, p, "x", false, "rf_tier", "", 1, 0, NOW).error(), "palier sans niveau requis refusé");
    }

    private static void v100() throws Exception {
        Economy eco = economy();
        java.util.UUID p = java.util.UUID.randomUUID();
        Reforged r = new Reforged(Reforged.Season.create("s1", "Saison 1", NOW, 56));
        r.grantSeasonXp(p, 100 * 12);
        check(r.track().get(3).type() == Reforged.RewardType.COSMETIC && r.track().get(2).type() == Reforged.RewardType.ITEM, "Pass : cosmétiques et objets vanilla aux bons paliers");
        check(Cosmetics.parseGrant(r.track().get(2).id()).equals(new Cosmetics.Grant("minecraft:bread", 16)), "objet vanilla décodé depuis l'identifiant");
        long before = eco.balance(p);
        r.claimAllTiers(p, NOW, eco);
        var items = r.locker.drain(p);
        var vanilla = items.stream().filter(g -> g.itemId().startsWith("minecraft:")).toList();
        check(vanilla.size() == 3 && vanilla.get(0).itemId().equals("minecraft:bread") && vanilla.get(1).itemId().equals("minecraft:iron_ingot") && vanilla.get(2).itemId().equals("minecraft:golden_carrot"), "objets vanilla mis en attente (niveaux 2, 7 et 12)");
        check(items.stream().filter(g -> g.itemId().startsWith("emero:")).map(Cosmetics.Grant::itemId).toList().equals(java.util.List.of("emero:aura_ember", "emero:hat_wizard", "emero:emote_wave", "emero:back_quiver", "emero:frame_bronze", "emero:hat_leaf")), "cosmétiques du Pass aussi remis en objets physiques");
        check(Cosmetics.physicalItem("cos:armor-chest").equals("emero:emero_chestplate") && Cosmetics.physicalItem("cos:cape-dusk").equals("emero:cape_dusk"), "correspondance cosmétique → objet");
        check(r.locker.drain(p).isEmpty() && r.claimAllTiers(p, NOW, eco).isEmpty(), "objets remis une seule fois, pas de doublon");
        check(r.player(p).owned.stream().noneMatch(id -> Cosmetics.parseGrant(id) != null), "les objets vanilla ne polluent pas la liste des cosmétiques");
        boolean refused = false;
        try { r.equipCosmetic(p, "cos:cape-emerald"); } catch (EmeroException ex) { refused = true; }
        check(refused, "impossible d'équiper un cosmétique non débloqué");
        r.equipCosmetic(p, "cos:aura-ember");
        check(r.locker.equipped(p, Cosmetics.Slot.AURA).equals("cos:aura-ember"), "cosmétique équipé dans son emplacement");
        r.equipCosmetic(p, "cos:frame-bronze");
        r.unequipSlot(p, "AURA");
        check(r.locker.equipped(p, Cosmetics.Slot.AURA).isEmpty() && r.locker.equipped(p, Cosmetics.Slot.FRAME).equals("cos:frame-bronze"), "retrait ciblé d'un emplacement");
        boolean badSlot = false;
        try { r.unequipSlot(p, "N'IMPORTE"); } catch (EmeroException ex) { badSlot = true; }
        check(badSlot, "emplacement inconnu refusé");
        r.locker.restore(p, new Cosmetics.Grant("minecraft:diamond", 3));
        java.nio.file.Path f = java.nio.file.Files.createTempFile("reforged", ".dat");
        r.save(f);
        Reforged back = Reforged.load(f);
        check(back.locker.equipped(p, Cosmetics.Slot.FRAME).equals("cos:frame-bronze") && back.locker.pendingCount(p) == 1 && back.locker.drain(p).get(0).count() == 3, "casier persistant dans le fichier Reforgé (équipement et objets en attente)");
        java.nio.file.Files.deleteIfExists(f);
        Cosmetics.Relic pick = Cosmetics.RELICS.get(0);
        check(pick.stage(1) == 0 && pick.stage(10) == 1 && pick.stage(34) == 2 && pick.stage(99) == 4 && pick.nextLevel(99) == -1 && pick.nextLevel(1) == 10, "relique évolutive : stade selon le niveau général");
        long ids = Cosmetics.all().stream().map(Cosmetics.Item::id).distinct().count();
        check(ids == Cosmetics.all().size() && ids >= 20, "catalogue : identifiants uniques");
        ReforgedView.Model m = ReforgedView.parse(ReforgedView.build(r, eco, p, NOW, "", false, Set.of()));
        check(m.equipped.get("FRAME").equals("cos:frame-bronze"), "K : équipement transmis au client");
        // Favoris, tenues préréglées, quêtes épinglées
        check(r.toggleFavorite(p, "cos:aura-ember") && !r.toggleFavorite(p, "cos:aura-ember") && r.toggleFavorite(p, "cos:frame-bronze"), "favori : ajout puis retrait");
        boolean badFav = false;
        try { r.toggleFavorite(p, "cos:nimporte"); } catch (EmeroException ex) { badFav = true; }
        check(badFav, "favori inconnu refusé");
        r.equipCosmetic(p, "cos:aura-ember");
        r.savePreset(p, 1);
        r.unequipSlot(p, "AURA"); r.unequipSlot(p, "FRAME");
        check(r.loadPreset(p, 1) == 2 && r.locker.equipped(p, Cosmetics.Slot.AURA).equals("cos:aura-ember") && r.locker.equipped(p, Cosmetics.Slot.FRAME).equals("cos:frame-bronze"), "tenue préréglée remise");
        boolean emptyPreset = false;
        try { r.loadPreset(p, 3); } catch (EmeroException ex) { emptyPreset = true; }
        check(emptyPreset, "tenue vide refusée");
        r.addQuest(new Reforged.Quest("pin-a", "A", Reforged.Category.SPECIAL, Reforged.Activity.FISH, "*", 1, 10, 10, false));
        r.addQuest(new Reforged.Quest("pin-b", "B", Reforged.Category.SPECIAL, Reforged.Activity.FISH, "*", 1, 10, 10, false));
        r.addQuest(new Reforged.Quest("pin-c", "C", Reforged.Category.SPECIAL, Reforged.Activity.FISH, "*", 1, 10, 10, false));
        r.addQuest(new Reforged.Quest("pin-d", "D", Reforged.Category.SPECIAL, Reforged.Activity.FISH, "*", 1, 10, 10, false));
        r.togglePin(p, "pin-a"); r.togglePin(p, "pin-b"); r.togglePin(p, "pin-c");
        boolean fullPins = false;
        try { r.togglePin(p, "pin-d"); } catch (EmeroException ex) { fullPins = true; }
        check(fullPins && r.locker.pins(p).size() == 3, "3 quêtes épinglées au maximum");
        java.nio.file.Path f2 = java.nio.file.Files.createTempFile("reforged", ".dat");
        r.save(f2);
        Reforged back2 = Reforged.load(f2);
        check(back2.locker.favorites(p).contains("cos:frame-bronze") && back2.locker.preset(p, 1).contains("AURA=cos:aura-ember") && back2.locker.pins(p).equals(java.util.List.of("pin-a", "pin-b", "pin-c")), "favoris, tenues et épingles persistants");
        java.nio.file.Files.deleteIfExists(f2);
        ReforgedView.Model m2 = ReforgedView.parse(ReforgedView.build(r, eco, p, NOW, "", false, Set.of()));
        check(m2.favorites.contains("cos:frame-bronze") && !m2.presets[1].isEmpty() && m2.pins.size() == 3, "V, Z, Y : transmis au client");
    }
}
