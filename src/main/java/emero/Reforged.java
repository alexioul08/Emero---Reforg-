package emero;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Moteur autonome Émero – Reforgé : saisons, Pass gratuit à paliers, quêtes et cosmétiques.
 *
 * Le serveur est l'unique autorité : le client n'envoie que des demandes (réclamer, équiper) qui sont
 * revalidées ici. Toutes les récompenses passent par un reçu persistant : une même récompense ne peut
 * jamais être versée deux fois (double clic, reconnexion, redémarrage).
 *
 * Les montants d'Émeris sont exprimés dans l'unité interne de l'économie (centièmes, comme {@link Money}).
 */
public final class Reforged {
    private static final int MAGIC = 0x454D5251; // EMRQ
    /** v1 : première tranche (sans paliers). v2 : paliers, cosmétiques, historique, audit, quêtes enrichies. */
    private static final int VERSION = 4;
    public static final int DEFAULT_SEASON_DAYS = 56;
    public static final int DEFAULT_SEASON_LEVELS = 50;
    public static final long DEFAULT_XP_PER_LEVEL = 100;
    private static final int AUDIT_MAX = 500;

    /** Fonctionnalités que l'administration peut activer/désactiver. */
    public static final List<String> FEATURES = List.of("quests", "pass", "community", "story", "autoseason");

    public enum Category { DAILY, WEEKLY, SPECIAL, STORY, COMMUNITY }
    public enum Status { ACTIVE, COMPLETED, CLAIMED, EXPIRED }
    public enum Activity { MINE, CRAFT, KILL, WALK, FARM, FISH, TRADE, EXPLORE, DELIVER }
    public enum Difficulty { EASY, NORMAL, HARD, EPIC }
    public enum RewardType { EMERALDS, TITLE, ICON, EMBLEM, EFFECT, DECOR, TROPHY, COSMETIC, ITEM }
    public enum SeasonState { UPCOMING, ACTIVE, ENDED }

    public record Season(String id, String name, long startsAt, long endsAt, int levels, long xpPerLevel) {
        public Season {
            if (id == null || id.isBlank() || name == null || name.isBlank()) throw new IllegalArgumentException("Saison sans identifiant ou nom");
            if (endsAt <= startsAt) throw new IllegalArgumentException("La fin de saison doit être après le début");
            if (levels < 1 || levels > 200 || xpPerLevel < 1) throw new IllegalArgumentException("Configuration de pass invalide");
        }
        public static Season create(String id, String name, long startsAt, int durationDays) {
            if (durationDays < 1 || durationDays > 366) throw new IllegalArgumentException("Durée de saison : 1 à 366 jours");
            return new Season(id, name, startsAt, Math.addExact(startsAt, Math.multiplyExact(durationDays, 86_400_000L)), DEFAULT_SEASON_LEVELS, DEFAULT_XP_PER_LEVEL);
        }
        public SeasonState state(long now) { return now < startsAt ? SeasonState.UPCOMING : now >= endsAt ? SeasonState.ENDED : SeasonState.ACTIVE; }
    }

    /** Une récompense du catalogue. {@code amount} n'a de sens que pour EMERALDS. */
    public record Reward(RewardType type, String id, String name, long amount) {
        public Reward {
            Objects.requireNonNull(type);
            if (id == null || id.isBlank() || name == null || name.isBlank()) throw new IllegalArgumentException("Récompense sans identifiant ou nom");
            if (amount < 0 || (type == RewardType.EMERALDS && amount == 0)) throw new IllegalArgumentException("Montant de récompense invalide");
        }
    }

    public record Quest(String id, String title, Category category, Activity activity, String target,
                        long required, long emeraldReward, long seasonXp, boolean repeatable,
                        String description, Difficulty difficulty, long expiresAt, String prerequisite) {
        public Quest {
            if (id == null || id.isBlank() || title == null || title.isBlank()) throw new IllegalArgumentException("Quête sans identifiant ou titre");
            Objects.requireNonNull(category); Objects.requireNonNull(activity);
            if (required < 1 || emeraldReward < 0 || seasonXp < 0 || expiresAt < 0) throw new IllegalArgumentException("Objectif ou récompense invalide");
            target = target == null || target.isBlank() ? "*" : target;
            prerequisite = prerequisite == null ? "" : prerequisite;
            if (difficulty == null) difficulty = deriveDifficulty(seasonXp);
            if (description == null || description.isBlank()) description = describe(activity, target, required);
        }
        /** Compatibilité avec la première tranche : description et difficulté déduites. */
        public Quest(String id, String title, Category category, Activity activity, String target,
                     long required, long emeraldReward, long seasonXp, boolean repeatable) {
            this(id, title, category, activity, target, required, emeraldReward, seasonXp, repeatable, null, null, 0L, "");
        }
    }

    public record HistoryEntry(String seasonId, String name, int level, long xp) { }
    public record AuditEntry(long time, String who, String action, String detail) { }

    /** Résultat d'une réclamation : {@code ok=false} si rien n'a été versé. */
    public record ClaimResult(boolean ok, int levelBefore, int levelAfter, long emeralds, long seasonXp, Reward reward) {
        static final ClaimResult NONE = new ClaimResult(false, 0, 0, 0, 0, null);
    }

    public static final class PlayerProgress {
        public long seasonXp;
        public final Map<String, Long> progress = new LinkedHashMap<>();
        public final Set<String> claimed = new LinkedHashSet<>();
        public final Set<String> completed = new LinkedHashSet<>();
        /** Paliers du Pass déjà récupérés pour la saison en cours. */
        public final Set<Integer> tiersClaimed = new TreeSet<>();
        /** Cosmétiques possédés : conservés après la fin des saisons. */
        public final Set<String> owned = new LinkedHashSet<>();
        public String equippedTitle = "";
        /** Statistiques cumulées par activité (toutes saisons). */
        public final Map<String, Long> stats = new LinkedHashMap<>();
        public final List<HistoryEntry> history = new ArrayList<>();
        public long questsClaimedTotal;
        public int level(long xpPerLevel, int max) { return (int) Math.min(max, seasonXp / xpPerLevel); }
    }

    private Season season;
    private final Map<String, Quest> quests = new LinkedHashMap<>();
    private final Map<UUID, PlayerProgress> players = new LinkedHashMap<>();
    private final Set<String> rewardReceipts = new HashSet<>();
    private final TreeMap<Integer, Reward> track = new TreeMap<>();
    private final Map<String, Reward> catalog = new LinkedHashMap<>();
    /** Casier : cosmétiques équipés et objets vanilla en attente de remise. */
    public final Locker locker = new Locker();
    private final Map<String, Long> community = new LinkedHashMap<>();
    private final Set<String> pastSeasons = new LinkedHashSet<>();
    private final Set<String> disabled = new LinkedHashSet<>();
    private final List<AuditEntry> audit = new ArrayList<>();
    private boolean defaultsSeeded;
    private long totalPaid;

    public Reforged(Season season) {
        this.season = Objects.requireNonNull(season);
        installTrack(defaultTrack(season));
    }

    // ───────────────────────── Lecture ─────────────────────────
    public synchronized Season season() { return season; }
    public synchronized Collection<Quest> quests() { return List.copyOf(quests.values()); }
    public synchronized Quest quest(String id) { return quests.get(id); }
    public synchronized PlayerProgress player(UUID id) { return players.computeIfAbsent(Objects.requireNonNull(id), k -> new PlayerProgress()); }
    public synchronized Map<Integer, Reward> track() { return new TreeMap<>(track); }
    public synchronized Reward rewardById(String id) { return catalog.get(id); }
    public synchronized long communityProgress(String questId) { return community.getOrDefault(questId, 0L); }
    public synchronized boolean isEnabled(String feature) { return !disabled.contains(feature); }
    public synchronized Set<String> disabledFeatures() { return Set.copyOf(disabled); }
    public synchronized List<AuditEntry> audit() { return List.copyOf(audit); }
    public synchronized long totalPaid() { return totalPaid; }
    public synchronized int playerCount() { return players.size(); }
    public synchronized int level(UUID id) { return player(id).level(season.xpPerLevel(), season.levels()); }

    public synchronized int unclaimedQuests(UUID id) {
        PlayerProgress p = player(id);
        int n = 0;
        for (String q : p.completed) if (quests.containsKey(q) && !p.claimed.contains(q)) n++;
        return n;
    }

    public synchronized int unclaimedTiers(UUID id) {
        PlayerProgress p = player(id);
        int lvl = level(id), n = 0;
        for (int l : track.keySet()) if (l <= lvl && !p.tiersClaimed.contains(l)) n++;
        return n;
    }

    // ───────────────────────── Saisons ─────────────────────────
    /** Remplace la saison courante : archive les joueurs, remet le Pass à zéro, installe la piste par défaut. */
    public synchronized void setSeason(Season next) { startSeason(next, defaultTrack(next)); }

    public synchronized void startSeason(Season next, Map<Integer, Reward> newTrack) {
        Objects.requireNonNull(next);
        if (next.id().equals(season.id()) || pastSeasons.contains(next.id())) throw new IllegalArgumentException("Identifiant de saison déjà utilisé");
        for (PlayerProgress p : players.values()) {
            if (p.seasonXp > 0 || !p.tiersClaimed.isEmpty())
                p.history.add(new HistoryEntry(season.id(), season.name(), p.level(season.xpPerLevel(), season.levels()), p.seasonXp));
            p.seasonXp = 0;
            p.tiersClaimed.clear();
        }
        pastSeasons.add(season.id());
        season = next;
        installTrack(newTrack);
    }

    /** Modifie nom, dates ou paramètres de la saison courante (même identifiant). */
    public synchronized void editSeason(Season edited) {
        if (!edited.id().equals(season.id())) throw new IllegalArgumentException("Utilisez startSeason pour changer d'identifiant");
        season = edited;
        for (int l : new ArrayList<>(track.keySet())) if (l > edited.levels()) track.remove(l);
        for (int l = 1; l <= edited.levels(); l++) track.computeIfAbsent(l, k -> { Reward r = defaultReward(season.id(), k, edited.levels()); catalog.put(r.id(), r); return r; });
    }

    /** Si la saison est terminée et l'option active, démarre automatiquement la suivante (même durée). */
    public synchronized boolean rollover(long now) {
        if (!isEnabled("autoseason") || season.state(now) != SeasonState.ENDED) return false;
        long days = Math.max(1, Math.min(366, Math.round((season.endsAt() - season.startsAt()) / 86_400_000.0)));
        String id = season.id(), name = season.name();
        do { id = bump(id, "-"); name = bump(name, " "); } while (pastSeasons.contains(id));
        startSeason(new Season(id, name, now, Math.addExact(now, Math.multiplyExact(days, 86_400_000L)), season.levels(), season.xpPerLevel()), null);
        return true;
    }

    private static String bump(String s, String sep) {
        int i = s.length();
        while (i > 0 && Character.isDigit(s.charAt(i - 1))) i--;
        if (i < s.length() && i > 0 && i < s.length() && s.length() - i <= 9) return s.substring(0, i) + (Long.parseLong(s.substring(i)) + 1);
        return s + sep + "2";
    }

    private void installTrack(Map<Integer, Reward> t) {
        track.clear();
        Map<Integer, Reward> src = t == null ? defaultTrack(season) : t;
        for (var e : src.entrySet()) {
            if (e.getKey() < 1 || e.getKey() > season.levels()) continue;
            track.put(e.getKey(), e.getValue());
            catalog.putIfAbsent(e.getValue().id(), e.getValue());
        }
        for (int l = 1; l <= season.levels(); l++) track.computeIfAbsent(l, k -> { Reward r = defaultReward(season.id(), k, season.levels()); catalog.putIfAbsent(r.id(), r); return r; });
    }

    // ───────────────────────── Piste par défaut ─────────────────────────
    public static Map<Integer, Reward> defaultTrack(Season s) {
        Map<Integer, Reward> m = new TreeMap<>();
        for (int l = 1; l <= s.levels(); l++) m.put(l, defaultReward(s.id(), l, s.levels()));
        return m;
    }

    /** Une récompense par niveau : Émeris réguliers, avec titres, icônes, emblèmes et trophée aux paliers marquants. */
    public static Reward defaultReward(String seasonId, int level, int levels) {
        String p = seasonId + ":";
        if (level == levels) return new Reward(RewardType.TROPHY, p + "trophy", "Trophée de saison", 0);
        if (levels == 50) {
            Cosmetics.Item c = Cosmetics.forLevel(level);
            if (c != null) return new Reward(RewardType.COSMETIC, c.id(), c.name(), 0);
            Cosmetics.Grant g = Cosmetics.grantForLevel(level);
            if (g != null) return new Reward(RewardType.ITEM, Cosmetics.grantId(seasonId, level, g), g.count() + " × " + itemLabel(g.itemId()), g.count());
        }
        return switch (level % 10) {
            case 0 -> new Reward(RewardType.EMBLEM, p + "emblem-" + level, "Emblème de rang " + level, 0);
            case 5 -> new Reward(RewardType.TITLE, p + "title-" + level, titleName(level), 0);
            case 3, 7 -> new Reward(RewardType.ICON, p + "icon-" + level, "Icône de profil n°" + level, 0);
            case 9 -> new Reward(RewardType.EFFECT, p + "effect-" + level, "Éclat saisonnier n°" + level, 0);
            case 1 -> level == 1 ? new Reward(RewardType.EMERALDS, p + "em-" + level, "Prime de bienvenue", 50)
                : new Reward(RewardType.DECOR, p + "decor-" + level, "Décoration saisonnière n°" + level, 0);
            case 6 -> new Reward(RewardType.COSMETIC, p + "cosmetic-" + level, "Cosmétique n°" + level, 0);
            default -> new Reward(RewardType.EMERALDS, p + "em-" + level, "Prime d'Émeris", 40L + level * 4L);
        };
    }

    private static String itemLabel(String id) {
        String n = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        n = n.replace('_', ' ');
        return n.isEmpty() ? id : Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }

    private static String titleName(int level) {
        return switch (level) {
            case 5 -> "Initié"; case 15 -> "Aventurier"; case 25 -> "Éclaireur"; case 35 -> "Vétéran"; case 45 -> "Légende vivante";
            default -> "Titre de rang " + level;
        };
    }

    // ───────────────────────── Quêtes ─────────────────────────
    public synchronized void addQuest(Quest quest) {
        Objects.requireNonNull(quest);
        if (quests.putIfAbsent(quest.id(), quest) != null) throw new IllegalArgumentException("Identifiant de quête déjà utilisé : " + quest.id());
    }

    /** Ajoute ou remplace une quête (administration). */
    public synchronized void upsertQuest(Quest quest) { quests.put(Objects.requireNonNull(quest).id(), quest); }

    public synchronized boolean removeQuest(String id) {
        boolean r = quests.remove(id) != null;
        community.remove(id);
        for (PlayerProgress p : players.values()) { p.progress.remove(id); p.completed.remove(id); p.claimed.remove(id); }
        return r;
    }

    /** Incrémente uniquement les quêtes actives correspondant à l'action serveur observée. */
    public synchronized List<Quest> record(UUID playerId, Activity activity, String target, long amount, long now) {
        return record(playerId, activity, target, amount, now, null);
    }

    /** Variante filtrée : permet au planificateur de n'activer que les quêtes de la rotation courante. */
    public synchronized List<Quest> record(UUID playerId, Activity activity, String target, long amount, long now, Set<String> eligibleQuestIds) {
        if (amount <= 0 || season.state(now) != SeasonState.ACTIVE) return List.of();
        PlayerProgress p = player(playerId);
        p.stats.merge(activity.name(), amount, (a, b) -> a > Long.MAX_VALUE - b ? Long.MAX_VALUE : a + b);
        if (!isEnabled("quests")) return List.of();
        List<Quest> newlyCompleted = new ArrayList<>();
        for (Quest q : quests.values()) {
            if (eligibleQuestIds != null && !eligibleQuestIds.contains(q.id()) && isRotating(q)) continue;
            if (q.activity() != activity || !(q.target().equals("*") || q.target().equals(target))) continue;
            if (q.expiresAt() > 0 && now >= q.expiresAt()) continue;
            if (q.category() == Category.COMMUNITY && !isEnabled("community")) continue;
            if (q.category() == Category.STORY && !isEnabled("story")) continue;
            if (!q.prerequisite().isEmpty() && !p.claimed.contains(q.prerequisite())) continue;
            if (q.category() == Category.COMMUNITY) { recordCommunity(p, q, amount, newlyCompleted); continue; }
            if (p.completed.contains(q.id()) && !q.repeatable()) continue;
            long old = p.progress.getOrDefault(q.id(), 0L);
            long next = Math.min(q.required(), old + amount);
            p.progress.put(q.id(), next);
            if (next >= q.required() && p.completed.add(q.id())) newlyCompleted.add(q);
        }
        return List.copyOf(newlyCompleted);
    }

    private static boolean isRotating(Quest q) { return q.category() == Category.DAILY || q.category() == Category.WEEKLY; }

    private void recordCommunity(PlayerProgress p, Quest q, long amount, List<Quest> out) {
        long g = community.getOrDefault(q.id(), 0L);
        if (g >= q.required()) return;
        long add = Math.min(amount, q.required() - g);
        community.put(q.id(), g + add);
        p.progress.merge(q.id(), add, Long::sum);
        if (g + add >= q.required()) {
            for (PlayerProgress other : players.values()) if (other.progress.getOrDefault(q.id(), 0L) > 0) other.completed.add(q.id());
            out.add(q);
        }
    }

    /** Supprime les quêtes quotidiennes/hebdomadaires périmées, sauf celles dont une récompense attend d'être récupérée. */
    public synchronized int pruneRotation(Set<String> keep) {
        int removed = 0;
        for (Quest q : new ArrayList<>(quests.values())) {
            if (!isRotating(q) || keep.contains(q.id())) continue;
            boolean pending = false;
            for (PlayerProgress p : players.values()) if (p.completed.contains(q.id()) && !p.claimed.contains(q.id())) { pending = true; break; }
            if (pending) continue;
            quests.remove(q.id());
            for (PlayerProgress p : players.values()) { p.progress.remove(q.id()); p.completed.remove(q.id()); p.claimed.remove(q.id()); }
            removed++;
        }
        return removed;
    }

    /** Quêtes spéciales, scénarisées et communautaires livrées par défaut (une seule fois par monde). */
    public synchronized void seedDefaults() {
        if (defaultsSeeded) return;
        defaultsSeeded = true;
        long end = season.endsAt();
        seed(new Quest("special-explorer", "Grand explorateur", Category.SPECIAL, Activity.EXPLORE, "*", 15, 400, 250, false,
            "Découvrez 15 biomes ou lieux différents avant la fin de la saison.", Difficulty.HARD, end, ""));
        seed(new Quest("story-1-pierre", "Premiers pas : la pierre", Category.STORY, Activity.MINE, "*", 40, 120, 60, false,
            "Chapitre 1 — Minez 40 blocs pour poser les fondations de votre aventure.", Difficulty.EASY, 0, ""));
        seed(new Quest("story-2-atelier", "Premiers pas : l'atelier", Category.STORY, Activity.CRAFT, "*", 20, 160, 80, false,
            "Chapitre 2 — Fabriquez 20 objets pour équiper votre base.", Difficulty.NORMAL, 0, "story-1-pierre"));
        seed(new Quest("story-3-ronde", "Premiers pas : la ronde", Category.STORY, Activity.KILL, "*", 15, 220, 110, false,
            "Chapitre 3 — Éliminez 15 créatures hostiles pour sécuriser les environs.", Difficulty.HARD, 0, "story-2-atelier"));
        seed(new Quest("community-chantier", "Chantier communautaire", Category.COMMUNITY, Activity.MINE, "*", 5000, 300, 150, false,
            "Tout le serveur creuse ensemble : 5 000 blocs minés pour débloquer la récompense commune.", Difficulty.NORMAL, end, ""));
    }

    private void seed(Quest q) { quests.putIfAbsent(q.id(), q); }

    // ───────────────────────── Réclamations ─────────────────────────
    /** Compatibilité : renvoie vrai si la quête a été payée. */
    public synchronized boolean claim(UUID playerId, String questId, long now, Economy economy) {
        return claimQuest(playerId, questId, now, economy).ok();
    }

    /**
     * Récupère la récompense d'une quête terminée. Le reçu et l'état sont posés AVANT le versement et
     * annulés si l'économie refuse : aucun double paiement, aucune récompense perdue sur erreur.
     */
    public synchronized ClaimResult claimQuest(UUID playerId, String questId, long now, Economy economy) {
        Objects.requireNonNull(economy);
        Quest q = quests.get(questId);
        if (q == null) throw new EmeroException("Quête inconnue.");
        PlayerProgress p = player(playerId);
        String receipt = playerId + ":" + season.id() + ":" + questId;
        if (!p.completed.contains(questId) || p.claimed.contains(questId) || rewardReceipts.contains(receipt)) return ClaimResult.NONE;
        long newXp = Math.addExact(p.seasonXp, q.seasonXp());
        long newPaid = Math.addExact(totalPaid, q.emeraldReward());
        int before = level(playerId);
        long oldXp = p.seasonXp;
        p.claimed.add(questId);
        rewardReceipts.add(receipt);
        p.seasonXp = newXp;
        p.questsClaimedTotal++;
        try {
            if (q.emeraldReward() > 0) economy.adminIssue(playerId, q.emeraldReward(), "Récompense quête " + questId, now);
        } catch (RuntimeException ex) {
            p.claimed.remove(questId); rewardReceipts.remove(receipt); p.seasonXp = oldXp; p.questsClaimedTotal--;
            throw ex;
        }
        totalPaid = newPaid;
        return new ClaimResult(true, before, level(playerId), q.emeraldReward(), q.seasonXp(), null);
    }

    /** Récupère le palier {@code level} du Pass : niveau requis, une seule fois par saison. */
    public synchronized ClaimResult claimTier(UUID playerId, int level, long now, Economy economy) {
        Objects.requireNonNull(economy);
        if (!isEnabled("pass")) throw new EmeroException("Le Pass saisonnier est désactivé.");
        Reward r = track.get(level);
        if (r == null) throw new EmeroException("Palier inconnu.");
        PlayerProgress p = player(playerId);
        int lvl = level(playerId);
        if (level > lvl) throw new EmeroException("Niveau " + level + " requis (vous êtes niveau " + lvl + ").");
        String receipt = playerId + ":" + season.id() + ":tier:" + level;
        if (p.tiersClaimed.contains(level) || rewardReceipts.contains(receipt)) return ClaimResult.NONE;
        long newPaid = Math.addExact(totalPaid, r.type() == RewardType.EMERALDS ? r.amount() : 0);
        p.tiersClaimed.add(level);
        rewardReceipts.add(receipt);
        boolean added = r.type() != RewardType.EMERALDS && r.type() != RewardType.ITEM && p.owned.add(r.id());
        try {
            if (r.type() == RewardType.EMERALDS) economy.adminIssue(playerId, r.amount(), "Pass saisonnier niveau " + level, now);
        } catch (RuntimeException ex) {
            p.tiersClaimed.remove(level); rewardReceipts.remove(receipt); if (added) p.owned.remove(r.id());
            throw ex;
        }
        totalPaid = newPaid;
        if (r.type() == RewardType.TITLE && p.equippedTitle.isEmpty()) p.equippedTitle = r.id();
        if (r.type() == RewardType.ITEM) {
            Cosmetics.Grant g = Cosmetics.parseGrant(r.id());
            if (g != null) locker.enqueue(playerId, g);
        } else if (r.type() == RewardType.COSMETIC && Cosmetics.byId(r.id()) != null) {
            // Le cosmétique existe aussi en objet physique (jeton à porter, ou pièce d'armure d'Émero).
            locker.enqueue(playerId, new Cosmetics.Grant(Cosmetics.physicalItem(r.id()), 1));
        }
        return new ClaimResult(true, lvl, lvl, r.type() == RewardType.EMERALDS ? r.amount() : 0, 0, r);
    }

    /** Récupère tous les paliers disponibles ; renvoie les récompenses effectivement obtenues. */
    public synchronized List<Reward> claimAllTiers(UUID playerId, long now, Economy economy) {
        List<Reward> got = new ArrayList<>();
        int lvl = level(playerId);
        for (int l : new ArrayList<>(track.keySet())) {
            if (l > lvl) break;
            ClaimResult c = claimTier(playerId, l, now, economy);
            if (c.ok()) got.add(c.reward());
        }
        return got;
    }

    /** Équipe un titre possédé ("" pour retirer). */
    public synchronized void equipTitle(UUID playerId, String rewardId) {
        PlayerProgress p = player(playerId);
        if (rewardId == null || rewardId.isEmpty()) { p.equippedTitle = ""; return; }
        Reward r = catalog.get(rewardId);
        if (r == null || r.type() != RewardType.TITLE || !p.owned.contains(rewardId)) throw new EmeroException("Titre non débloqué.");
        p.equippedTitle = rewardId;
    }

    /** Équipe un cosmétique possédé dans son emplacement. */
    public synchronized void equipCosmetic(UUID playerId, String id) {
        Cosmetics.Item it = Cosmetics.byId(id);
        if (it == null) throw new EmeroException("Cosmétique inconnu.");
        if (!player(playerId).owned.contains(id)) throw new EmeroException("Cosmétique non débloqué (niveau " + it.level() + " du Pass).");
        if (it.slot() == Cosmetics.Slot.ARMOR) {
            // L'armure se porte pièce par pièce : on active ou retire la pièce choisie.
            String cur = locker.equipped(playerId, Cosmetics.Slot.ARMOR);
            java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
            if (cur != null && !cur.isEmpty()) set.addAll(java.util.Arrays.asList(cur.split(",")));
            if (!set.remove(id)) set.add(id);
            if (set.isEmpty()) locker.unequip(playerId, Cosmetics.Slot.ARMOR);
            else locker.equip(playerId, Cosmetics.Slot.ARMOR, String.join(",", set));
            return;
        }
        locker.equip(playerId, it.slot(), id);
    }

    /** Enregistre la tenue actuellement portée dans la tenue préréglée n (0..3). */
    public synchronized void savePreset(UUID p, int n) {
        if (n < 0 || n >= Locker.PRESETS) throw new EmeroException("Tenue inconnue.");
        StringBuilder sb = new StringBuilder();
        for (var e : locker.equippedAll(p).entrySet()) { if (sb.length() > 0) sb.append(';'); sb.append(e.getKey().name()).append('=').append(e.getValue()); }
        locker.setPreset(p, n, sb.toString());
    }

    /** Remet la tenue préréglée n ; ce qui n'est plus possédé est ignoré. Renvoie le nombre d'éléments remis. */
    public synchronized int loadPreset(UUID p, int n) {
        if (n < 0 || n >= Locker.PRESETS) throw new EmeroException("Tenue inconnue.");
        String v = locker.preset(p, n);
        if (v.isEmpty()) throw new EmeroException("Cette tenue est vide : équipez vos cosmétiques puis enregistrez-la.");
        locker.clearEquipped(p);
        int applied = 0;
        for (String part : v.split(";")) {
            int eq = part.indexOf('=');
            if (eq < 0) continue;
            Cosmetics.Slot slot;
            try { slot = Cosmetics.Slot.valueOf(part.substring(0, eq)); } catch (IllegalArgumentException e) { continue; }
            java.util.List<String> keep = new java.util.ArrayList<>();
            for (String id : part.substring(eq + 1).split(",")) {
                Cosmetics.Item it = Cosmetics.byId(id);
                if (it != null && it.slot() == slot && player(p).owned.contains(id)) keep.add(id);
            }
            if (!keep.isEmpty()) { locker.equip(p, slot, String.join(",", keep)); applied += keep.size(); }
        }
        return applied;
    }

    public synchronized boolean toggleFavorite(UUID p, String id) {
        if (Cosmetics.byId(id) == null) throw new EmeroException("Cosmétique inconnu.");
        return locker.toggleFavorite(p, id);
    }

    public synchronized boolean togglePin(UUID p, String questId) {
        if (quests.get(questId) == null) throw new EmeroException("Quête inconnue.");
        return locker.togglePin(p, questId);
    }

    /** Débloque un cosmétique (utilisé quand un joueur utilise l'objet physique correspondant). */
    public synchronized void grantCosmetic(UUID playerId, String id) {
        if (Cosmetics.byId(id) == null) throw new EmeroException("Cosmétique inconnu.");
        player(playerId).owned.add(id);
    }

    public synchronized boolean owns(UUID playerId, String id) { return player(playerId).owned.contains(id); }

    public synchronized void unequipSlot(UUID playerId, String slot) {
        try { locker.unequip(playerId, Cosmetics.Slot.valueOf(slot)); }
        catch (IllegalArgumentException e) { throw new EmeroException("Emplacement inconnu."); }
    }

    /** Nom affichable du titre équipé ("" si aucun). */
    public synchronized String titleOf(UUID playerId) {
        PlayerProgress p = players.get(playerId);
        if (p == null || p.equippedTitle.isEmpty()) return "";
        Reward r = catalog.get(p.equippedTitle);
        return r == null ? "" : r.name();
    }

    // ───────────────────────── Administration ─────────────────────────
    public synchronized void setTierReward(int level, Reward reward) {
        if (level < 1 || level > season.levels()) throw new IllegalArgumentException("Niveau hors de la piste");
        track.put(level, Objects.requireNonNull(reward));
        catalog.put(reward.id(), reward);
    }

    public synchronized void setFeature(String feature, boolean enabled) {
        if (!FEATURES.contains(feature)) throw new IllegalArgumentException("Fonctionnalité inconnue : " + feature);
        if (enabled) disabled.remove(feature); else disabled.add(feature);
    }

    /** Ajoute (ou retire, si négatif) de l'XP saisonnière ; ne descend jamais sous zéro. Renvoie le nouveau niveau. */
    public synchronized int grantSeasonXp(UUID playerId, long delta) {
        PlayerProgress p = player(playerId);
        p.seasonXp = Math.max(0, Math.addExact(p.seasonXp, delta));
        return level(playerId);
    }

    /** Remet à zéro la progression saisonnière d'un joueur (les cosmétiques possédés sont conservés). */
    public synchronized void resetSeasonProgress(UUID playerId) {
        PlayerProgress p = player(playerId);
        p.seasonXp = 0;
        p.tiersClaimed.clear();
        String prefix = playerId + ":" + season.id() + ":tier:";
        rewardReceipts.removeIf(r -> r.startsWith(prefix));
    }

    public synchronized void audit(String who, String action, String detail, long now) {
        audit.add(new AuditEntry(now, who == null ? "?" : who, action, detail == null ? "" : detail));
        while (audit.size() > AUDIT_MAX) audit.remove(0);
    }

    // ───────────────────────── Textes dérivés ─────────────────────────
    static Difficulty deriveDifficulty(long xp) {
        return xp <= 30 ? Difficulty.EASY : xp <= 60 ? Difficulty.NORMAL : xp <= 120 ? Difficulty.HARD : Difficulty.EPIC;
    }

    static String describe(Activity a, String target, long n) {
        String what = target.equals("*") ? "" : " (" + target.replace("minecraft:", "").replace('_', ' ') + ")";
        return switch (a) {
            case MINE -> "Minez " + n + " bloc" + (n > 1 ? "s" : "") + what + ".";
            case CRAFT -> "Fabriquez " + n + " objet" + (n > 1 ? "s" : "") + what + ".";
            case KILL -> "Éliminez " + n + " créature" + (n > 1 ? "s" : "") + what + ".";
            case WALK -> "Parcourez " + n + " blocs à pied.";
            case FARM -> "Récoltez " + n + " culture" + (n > 1 ? "s" : "") + what + ".";
            case FISH -> "Pêchez " + n + " prise" + (n > 1 ? "s" : "") + ".";
            case TRADE -> "Réalisez " + n + " échange" + (n > 1 ? "s" : "") + " avec des villageois.";
            case EXPLORE -> "Explorez " + n + " nouveau" + (n > 1 ? "x" : "") + " lieu" + (n > 1 ? "x" : "") + ".";
            case DELIVER -> "Livrez " + n + " objet" + (n > 1 ? "s" : "") + what + ".";
        };
    }

    // ───────────────────────── Persistance ─────────────────────────
    public synchronized void save(Path path) throws IOException {
        Files.createDirectories(path.toAbsolutePath().getParent());
        Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))) {
            out.writeInt(MAGIC); out.writeInt(VERSION); writeSeason(out, season);
            writeSet(out, disabled); out.writeBoolean(defaultsSeeded); out.writeLong(totalPaid); writeSet(out, pastSeasons);
            out.writeInt(track.size());
            for (var e : track.entrySet()) { out.writeInt(e.getKey()); writeReward(out, e.getValue()); }
            out.writeInt(catalog.size());
            for (Reward r : catalog.values()) writeReward(out, r);
            out.writeInt(quests.size());
            for (Quest q : quests.values()) writeQuest(out, q);
            writeLongMap(out, community);
            out.writeInt(players.size());
            for (var e : players.entrySet()) {
                writeUuid(out, e.getKey()); PlayerProgress p = e.getValue();
                out.writeLong(p.seasonXp); writeLongMap(out, p.progress); writeSet(out, p.completed); writeSet(out, p.claimed);
                out.writeInt(p.tiersClaimed.size()); for (int t : p.tiersClaimed) out.writeInt(t);
                writeSet(out, p.owned); out.writeUTF(p.equippedTitle); writeLongMap(out, p.stats); out.writeLong(p.questsClaimedTotal);
                out.writeInt(p.history.size());
                for (HistoryEntry h : p.history) { out.writeUTF(h.seasonId()); out.writeUTF(h.name()); out.writeInt(h.level()); out.writeLong(h.xp()); }
            }
            writeSet(out, rewardReceipts);
            out.writeInt(audit.size());
            for (AuditEntry a : audit) { out.writeLong(a.time()); out.writeUTF(a.who()); out.writeUTF(a.action()); out.writeUTF(a.detail()); }
            locker.write(out);
            locker.writeExtra(out); // même fichier : une réclamation et ses objets vanilla sont sauvegardés ensemble
        }
        try { Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
        catch (AtomicMoveNotSupportedException ex) { Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING); }
    }

    public static Reforged load(Path path) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            if (in.readInt() != MAGIC) throw new IOException("Fichier Reforgé invalide");
            int version = in.readInt();
            Reforged r;
            if (version == 1) r = loadV1(in);
            else if (version >= 2 && version <= VERSION) { r = loadV2(in); if (version >= 3) Locker.read(in, r.locker); if (version >= 4) Locker.readExtra(in, r.locker); }
            else throw new IOException("Version Reforgé non prise en charge : " + version);
            if (in.read() != -1) throw new IOException("Données surnuméraires dans le fichier Reforgé");
            return r;
        } catch (IllegalArgumentException | ArithmeticException | EmeroException ex) { throw new IOException("Données Reforgé corrompues", ex); }
    }

    /** Migration explicite : une v1 n'avait ni paliers ni cosmétiques ; la piste par défaut est installée. */
    private static Reforged loadV1(DataInput in) throws IOException {
        Reforged r = new Reforged(readSeason(in));
        int qc = bounded(in.readInt(), 0, 10000, "quêtes");
        for (int i = 0; i < qc; i++) r.addQuest(new Quest(in.readUTF(), in.readUTF(), Category.valueOf(in.readUTF()), Activity.valueOf(in.readUTF()), in.readUTF(), in.readLong(), in.readLong(), in.readLong(), in.readBoolean()));
        int pc = bounded(in.readInt(), 0, 100000, "joueurs");
        for (int i = 0; i < pc; i++) {
            UUID id = readUuid(in); PlayerProgress p = new PlayerProgress(); p.seasonXp = in.readLong();
            if (p.seasonXp < 0) throw new IOException("XP négative");
            p.progress.putAll(readLongMap(in)); p.completed.addAll(readSet(in)); p.claimed.addAll(readSet(in));
            p.questsClaimedTotal = p.claimed.size();
            r.players.put(id, p);
        }
        r.rewardReceipts.addAll(readSet(in));
        return r;
    }

    private static Reforged loadV2(DataInput in) throws IOException {
        Reforged r = new Reforged(readSeason(in));
        r.track.clear();
        r.catalog.clear();
        r.disabled.addAll(readSet(in)); r.defaultsSeeded = in.readBoolean(); r.totalPaid = in.readLong();
        if (r.totalPaid < 0) throw new IOException("Total versé invalide");
        r.pastSeasons.addAll(readSet(in));
        int tc = bounded(in.readInt(), 0, 1000, "paliers");
        for (int i = 0; i < tc; i++) r.track.put(in.readInt(), readReward(in));
        int cc = bounded(in.readInt(), 0, 100_000, "récompenses");
        for (int i = 0; i < cc; i++) { Reward rw = readReward(in); r.catalog.put(rw.id(), rw); }
        int qc = bounded(in.readInt(), 0, 100_000, "quêtes");
        for (int i = 0; i < qc; i++) r.addQuest(readQuest(in));
        r.community.putAll(readLongMap(in));
        int pc = bounded(in.readInt(), 0, 100_000, "joueurs");
        for (int i = 0; i < pc; i++) {
            UUID id = readUuid(in); PlayerProgress p = new PlayerProgress(); p.seasonXp = in.readLong();
            if (p.seasonXp < 0) throw new IOException("XP négative");
            p.progress.putAll(readLongMap(in)); p.completed.addAll(readSet(in)); p.claimed.addAll(readSet(in));
            int n = bounded(in.readInt(), 0, 1000, "paliers du joueur");
            for (int k = 0; k < n; k++) p.tiersClaimed.add(in.readInt());
            p.owned.addAll(readSet(in)); p.equippedTitle = in.readUTF(); p.stats.putAll(readLongMap(in)); p.questsClaimedTotal = in.readLong();
            int hc = bounded(in.readInt(), 0, 10_000, "historique");
            for (int k = 0; k < hc; k++) p.history.add(new HistoryEntry(in.readUTF(), in.readUTF(), in.readInt(), in.readLong()));
            r.players.put(id, p);
        }
        r.rewardReceipts.addAll(readSet(in));
        int ac = bounded(in.readInt(), 0, AUDIT_MAX, "audit");
        for (int i = 0; i < ac; i++) r.audit.add(new AuditEntry(in.readLong(), in.readUTF(), in.readUTF(), in.readUTF()));
        return r;
    }

    private static void writeReward(DataOutput o, Reward r) throws IOException { o.writeUTF(r.type().name()); o.writeUTF(r.id()); o.writeUTF(r.name()); o.writeLong(r.amount()); }
    private static Reward readReward(DataInput i) throws IOException { return new Reward(RewardType.valueOf(i.readUTF()), i.readUTF(), i.readUTF(), i.readLong()); }
    private static void writeQuest(DataOutput o, Quest q) throws IOException {
        o.writeUTF(q.id()); o.writeUTF(q.title()); o.writeUTF(q.category().name()); o.writeUTF(q.activity().name()); o.writeUTF(q.target());
        o.writeLong(q.required()); o.writeLong(q.emeraldReward()); o.writeLong(q.seasonXp()); o.writeBoolean(q.repeatable());
        o.writeUTF(q.description()); o.writeUTF(q.difficulty().name()); o.writeLong(q.expiresAt()); o.writeUTF(q.prerequisite());
    }
    private static Quest readQuest(DataInput i) throws IOException {
        return new Quest(i.readUTF(), i.readUTF(), Category.valueOf(i.readUTF()), Activity.valueOf(i.readUTF()), i.readUTF(),
            i.readLong(), i.readLong(), i.readLong(), i.readBoolean(), i.readUTF(), Difficulty.valueOf(i.readUTF()), i.readLong(), i.readUTF());
    }
    private static void writeSeason(DataOutput out, Season s) throws IOException { out.writeUTF(s.id()); out.writeUTF(s.name()); out.writeLong(s.startsAt()); out.writeLong(s.endsAt()); out.writeInt(s.levels()); out.writeLong(s.xpPerLevel()); }
    private static Season readSeason(DataInput in) throws IOException { return new Season(in.readUTF(), in.readUTF(), in.readLong(), in.readLong(), in.readInt(), in.readLong()); }
    private static void writeUuid(DataOutput o, UUID u) throws IOException { o.writeLong(u.getMostSignificantBits()); o.writeLong(u.getLeastSignificantBits()); }
    private static UUID readUuid(DataInput i) throws IOException { return new UUID(i.readLong(), i.readLong()); }
    private static int bounded(int n, int min, int max, String what) throws IOException { if (n < min || n > max) throw new IOException("Nombre de " + what + " invalide"); return n; }
    private static void writeSet(DataOutput o, Collection<String> s) throws IOException { o.writeInt(s.size()); for (String v : s) o.writeUTF(v); }
    private static Set<String> readSet(DataInput i) throws IOException { int n = bounded(i.readInt(), 0, 1_000_000, "entrées"); Set<String> s = new LinkedHashSet<>(); for (int x = 0; x < n; x++) if (!s.add(i.readUTF())) throw new IOException("Entrée dupliquée"); return s; }
    private static void writeLongMap(DataOutput o, Map<String, Long> m) throws IOException { o.writeInt(m.size()); for (var e : m.entrySet()) { o.writeUTF(e.getKey()); o.writeLong(e.getValue()); } }
    private static Map<String, Long> readLongMap(DataInput i) throws IOException { int n = bounded(i.readInt(), 0, 100_000, "progressions"); Map<String, Long> m = new LinkedHashMap<>(); for (int x = 0; x < n; x++) { String k = i.readUTF(); long v = i.readLong(); if (v < 0 || m.put(k, v) != null) throw new IOException("Progression invalide"); } return m; }
}
