package emero;

import java.util.*;

/**
 * Instantané Reforgé échangé entre serveur et client : le serveur le construit à partir de l'état réel
 * ({@link #build}), le client le relit ({@link #parse}). Le client n'y lit que de l'affichage : toute
 * action (réclamer, équiper, administrer) repasse par le serveur, qui revalide tout.
 *
 * Format : une ligne par enregistrement, champs séparés par des tabulations, premier champ = type.
 */
public final class ReforgedView {
    private ReforgedView() {}

    public record QuestRow(String id, String title, Reforged.Category category, String activity, String target, long required,
                           long progress, long emeralds, long xp, Reforged.Difficulty difficulty, String state,
                           long expiresAt, String description, long global) {
        public double fraction() { return required <= 0 ? 0 : Math.max(0, Math.min(1, (double) progress / required)); }
    }
    public record TierRow(int level, Reforged.RewardType type, String id, String name, long amount, String state) { }
    public record OwnedRow(String id, Reforged.RewardType type, String name, boolean equipped) { }
    public record HistoryRow(String seasonId, String name, int level, long xp) { }
    public record JobRow(String id, String name, int level, long xp, long start, long next, long max) { }
    public record TxRow(long time, String type, long amount, String note, int dir) { }
    public record AuditRow(long time, String who, String action, String detail) { }

    public static final class Model {
        public String seasonId = "", seasonName = "", seasonState = "ACTIVE", message = "", titleName = "", equippedTitle = "";
        public long seasonStart, seasonEnd, xpPerLevel = 100, seasonXp, serverNow;
        public int levels = 50, seasonLevel, generalLevel, unclaimedQuests, unclaimedTiers;
        public long balance, questsClaimedTotal;
        public long genXp, genStart, genNext, genMax;
        public int openTab;
        /** Animation à jouer à l'ouverture de la réponse : "", "quest", "tier:N", "tier:all", "level". */
        public String celebrate = "";
        public long celebrateEmeralds;
        public int celebrateLevel;
        /** Notifications éphémères : {type, titre, sous-titre}. */
        public final List<String[]> notes = new ArrayList<>();
        public String eventTitle = "";
        public long eventUntil;
        public boolean admin;
        public long adminPlayers, adminQuests, adminPaid;
        public final Set<String> disabled = new LinkedHashSet<>();
        public final List<QuestRow> quests = new ArrayList<>();
        public final List<TierRow> tiers = new ArrayList<>();
        public final List<OwnedRow> owned = new ArrayList<>();
        public final List<HistoryRow> history = new ArrayList<>();
        public final List<JobRow> jobs = new ArrayList<>();
        public final List<TxRow> txs = new ArrayList<>();
        public final List<AuditRow> audit = new ArrayList<>();
        public final Map<String, Long> stats = new LinkedHashMap<>();
        /** Cosmétiques équipés : emplacement → identifiant. */
        public final Map<String, String> equipped = new LinkedHashMap<>();
        public int pendingItems;
        /** Favoris (identifiants), tenues préréglées (EMPLACEMENT=id;…) et quêtes épinglées. */
        public final Set<String> favorites = new LinkedHashSet<>();
        public final String[] presets = {"", "", "", ""};
        public final List<String> pins = new ArrayList<>();

        public double seasonFraction() {
            if (seasonLevel >= levels) return 1;
            long base = (long) seasonLevel * xpPerLevel;
            return Math.max(0, Math.min(1, (double) (seasonXp - base) / xpPerLevel));
        }
        public List<QuestRow> quests(Reforged.Category c) {
            List<QuestRow> out = new ArrayList<>();
            for (QuestRow q : quests) if (q.category() == c) out.add(q);
            return out;
        }
    }

    // ───────────────────────── Serveur ─────────────────────────
    public static String build(Reforged r, Economy eco, UUID p, long now, String msg, boolean admin, Set<String> rotation) {
        StringBuilder sb = new StringBuilder();
        Reforged.Season s = r.season();
        Reforged.PlayerProgress pp = r.player(p);
        int lvl = r.level(p);
        line(sb, "S", s.id(), s.name(), s.startsAt(), s.endsAt(), s.levels(), s.xpPerLevel(), pp.seasonXp, lvl, now, s.state(now).name());
        long[] xi = Xp.info(eco, p);
        line(sb, "P", xi[0], eco.balance(p), r.titleOf(p), r.unclaimedQuests(p), r.unclaimedTiers(p), pp.questsClaimedTotal, pp.equippedTitle);
        line(sb, "G", xi[1], xi[2], xi[3], xi[4]);
        if (msg != null && !msg.isEmpty()) line(sb, "M", msg);
        for (Reforged.Quest q : r.quests()) {
            boolean pending = pp.completed.contains(q.id()) && !pp.claimed.contains(q.id());
            if ((q.category() == Reforged.Category.DAILY || q.category() == Reforged.Category.WEEKLY) && !rotation.contains(q.id()) && !pending) continue;
            long prog = q.category() == Reforged.Category.COMMUNITY ? r.communityProgress(q.id()) : pp.progress.getOrDefault(q.id(), 0L);
            String state = pp.claimed.contains(q.id()) ? "CLAIMED" : pp.completed.contains(q.id()) ? "COMPLETED"
                : q.expiresAt() > 0 && now >= q.expiresAt() ? "EXPIRED"
                : !q.prerequisite().isEmpty() && !pp.claimed.contains(q.prerequisite()) ? "LOCKED" : "ACTIVE";
            line(sb, "Q", q.id(), q.title(), q.category().name(), q.activity().name(), q.target(), q.required(), prog, q.emeraldReward(),
                q.seasonXp(), q.difficulty().name(), state, q.expiresAt(), q.description(), r.communityProgress(q.id()));
        }
        for (var e : r.track().entrySet()) {
            Reforged.Reward w = e.getValue();
            String st = pp.tiersClaimed.contains(e.getKey()) ? "CLAIMED" : e.getKey() <= lvl ? "READY" : "LOCKED";
            line(sb, "T", e.getKey(), w.type().name(), w.id(), w.name(), w.amount(), st);
        }
        for (String id : pp.owned) {
            Reforged.Reward w = r.rewardById(id);
            if (w != null) line(sb, "W", w.id(), w.type().name(), w.name(), id.equals(pp.equippedTitle) ? 1 : 0);
        }
        for (var e : r.locker.equippedAll(p).entrySet()) line(sb, "K", e.getKey().name(), e.getValue());
        for (String id : r.locker.favorites(p)) line(sb, "V", id);
        for (int i = 0; i < Locker.PRESETS; i++) if (!r.locker.preset(p, i).isEmpty()) line(sb, "Z", i, r.locker.preset(p, i));
        for (String id : r.locker.pins(p)) line(sb, "Y", id);
        if (r.locker.pendingCount(p) > 0) line(sb, "I", r.locker.pendingCount(p));
        for (Reforged.HistoryEntry h : pp.history) line(sb, "H", h.seasonId(), h.name(), h.level(), h.xp());
        for (var e : pp.stats.entrySet()) line(sb, "X", e.getKey(), e.getValue());
        for (String id : Jobs.NAMES.keySet()) {
            long[] j = Jobs.info(eco, p, id);
            line(sb, "J", id, Jobs.name(id), j[0], j[1], j[2], j[3], j[4]);
        }
        for (Tx t : eco.history(p, 6)) line(sb, "R", t.time(), t.type(), t.amount(), t.note() == null ? "" : t.note(), Economy.direction(t.type(), p.equals(t.a())));
        if (eco.event != null && now < eco.eventUntil) line(sb, "E", eco.event.title(), eco.eventUntil);
        line(sb, "F", String.join(",", r.disabledFeatures()));
        if (admin) {
            line(sb, "A", r.playerCount(), r.quests().size(), r.totalPaid());
            List<Reforged.AuditEntry> a = r.audit();
            for (int i = Math.max(0, a.size() - 12); i < a.size(); i++) line(sb, "L", a.get(i).time(), a.get(i).who(), a.get(i).action(), a.get(i).detail());
        }
        return sb.toString();
    }

    private static void line(StringBuilder sb, String type, Object... f) {
        sb.append(type);
        for (Object o : f) sb.append('\t').append(clean(String.valueOf(o)));
        sb.append('\n');
    }

    /** Lignes d'en-tête ajoutées par le pont serveur (onglet à ouvrir, animation, notifications). */
    public static String open(int tab) { return "O\t" + tab + "\n"; }
    public static String celebrate(String kind, long emeralds, int level) { return "C\t" + clean(kind) + "\t" + emeralds + "\t" + level + "\n"; }
    public static String note(String type, String title, String sub) { return "N\t" + clean(type) + "\t" + clean(title) + "\t" + clean(sub) + "\n"; }

    static String clean(String s) { return s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').replace('\u001f', ' '); }

    // ───────────────────────── Client ─────────────────────────
    private static long n(String[] f, int i) { if (i >= f.length) return 0; try { return Long.parseLong(f[i].trim()); } catch (NumberFormatException e) { return 0; } }
    private static String s(String[] f, int i) { return i < f.length ? f[i] : ""; }
    private static <E extends Enum<E>> E en(Class<E> c, String v, E def) { try { return Enum.valueOf(c, v); } catch (RuntimeException e) { return def; } }

    public static Model parse(String data) {
        Model m = new Model();
        if (data == null) return m;
        for (String ln : data.split("\n")) {
            if (ln.isEmpty()) continue;
            String[] f = ln.split("\t", -1);
            switch (f[0]) {
                case "S" -> { m.seasonId = s(f, 1); m.seasonName = s(f, 2); m.seasonStart = n(f, 3); m.seasonEnd = n(f, 4); m.levels = (int) Math.max(1, n(f, 5));
                    m.xpPerLevel = Math.max(1, n(f, 6)); m.seasonXp = n(f, 7); m.seasonLevel = (int) n(f, 8); m.serverNow = n(f, 9); m.seasonState = s(f, 10); }
                case "P" -> { m.generalLevel = (int) n(f, 1); m.balance = n(f, 2); m.titleName = s(f, 3); m.unclaimedQuests = (int) n(f, 4);
                    m.unclaimedTiers = (int) n(f, 5); m.questsClaimedTotal = n(f, 6); m.equippedTitle = s(f, 7); }
                case "G" -> { m.genXp = n(f, 1); m.genStart = n(f, 2); m.genNext = n(f, 3); m.genMax = n(f, 4); }
                case "M" -> m.message = s(f, 1);
                case "O" -> m.openTab = (int) n(f, 1);
                case "C" -> { m.celebrate = s(f, 1); m.celebrateEmeralds = n(f, 2); m.celebrateLevel = (int) n(f, 3); }
                case "N" -> m.notes.add(new String[]{s(f, 1), s(f, 2), s(f, 3)});
                case "Q" -> m.quests.add(new QuestRow(s(f, 1), s(f, 2), en(Reforged.Category.class, s(f, 3), Reforged.Category.SPECIAL), s(f, 4), s(f, 5), n(f, 6), n(f, 7), n(f, 8),
                    n(f, 9), en(Reforged.Difficulty.class, s(f, 10), Reforged.Difficulty.NORMAL), s(f, 11), n(f, 12), s(f, 13), n(f, 14)));
                case "T" -> m.tiers.add(new TierRow((int) n(f, 1), en(Reforged.RewardType.class, s(f, 2), Reforged.RewardType.COSMETIC), s(f, 3), s(f, 4), n(f, 5), s(f, 6)));
                case "W" -> m.owned.add(new OwnedRow(s(f, 1), en(Reforged.RewardType.class, s(f, 2), Reforged.RewardType.COSMETIC), s(f, 3), n(f, 4) == 1));
                case "K" -> m.equipped.put(s(f, 1), s(f, 2));
                case "V" -> m.favorites.add(s(f, 1));
                case "Z" -> { int i = (int) n(f, 1); if (i >= 0 && i < m.presets.length) m.presets[i] = s(f, 2); }
                case "Y" -> m.pins.add(s(f, 1));
                case "I" -> m.pendingItems = (int) n(f, 1);
                case "H" -> m.history.add(new HistoryRow(s(f, 1), s(f, 2), (int) n(f, 3), n(f, 4)));
                case "X" -> m.stats.put(s(f, 1), n(f, 2));
                case "J" -> m.jobs.add(new JobRow(s(f, 1), s(f, 2), (int) n(f, 3), n(f, 4), n(f, 5), n(f, 6), n(f, 7)));
                case "R" -> m.txs.add(new TxRow(n(f, 1), s(f, 2), n(f, 3), s(f, 4), (int) n(f, 5)));
                case "E" -> { m.eventTitle = s(f, 1); m.eventUntil = n(f, 2); }
                case "F" -> { for (String x : s(f, 1).split(",")) if (!x.isBlank()) m.disabled.add(x); }
                case "A" -> { m.admin = true; m.adminPlayers = n(f, 1); m.adminQuests = n(f, 2); m.adminPaid = n(f, 3); }
                case "L" -> m.audit.add(new AuditRow(n(f, 1), s(f, 2), s(f, 3), s(f, 4)));
                default -> { }
            }
        }
        return m;
    }
}
