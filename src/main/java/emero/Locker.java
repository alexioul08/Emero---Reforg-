package emero;

import java.io.*;
import java.util.*;

/**
 * Casier : cosmétiques équipés par joueur (un par emplacement) et objets vanilla en attente de remise.
 * Le serveur est seul maître : on n'équipe que ce qui est possédé (voir {@link Reforged#equipCosmetic}).
 */
public final class Locker {
    private final Map<UUID, EnumMap<Cosmetics.Slot, String>> equipped = new HashMap<>();
    private final Map<UUID, List<Cosmetics.Grant>> pending = new HashMap<>();

    public synchronized String equipped(UUID p, Cosmetics.Slot s) {
        EnumMap<Cosmetics.Slot, String> m = equipped.get(p);
        return m == null ? "" : m.getOrDefault(s, "");
    }
    public synchronized Map<Cosmetics.Slot, String> equippedAll(UUID p) {
        EnumMap<Cosmetics.Slot, String> m = equipped.get(p);
        return m == null ? Map.of() : new EnumMap<>(m);
    }
    public synchronized void clearEquipped(UUID p) { equipped.remove(p); }
    synchronized void equip(UUID p, Cosmetics.Slot s, String id) {
        equipped.computeIfAbsent(p, k -> new EnumMap<>(Cosmetics.Slot.class)).put(s, id);
    }
    public synchronized void unequip(UUID p, Cosmetics.Slot s) {
        EnumMap<Cosmetics.Slot, String> m = equipped.get(p);
        if (m != null) m.remove(s);
    }
    // ── Favoris, tenues préréglées et quêtes épinglées ──
    public static final int PRESETS = 4;
    public static final int MAX_PINS = 3;
    private final Map<UUID, Set<String>> favorites = new HashMap<>();
    private final Map<UUID, String[]> presets = new HashMap<>();
    private final Map<UUID, List<String>> pins = new HashMap<>();

    /** Ajoute ou retire un favori ; renvoie vrai si l'élément est maintenant favori. */
    public synchronized boolean toggleFavorite(UUID p, String id) {
        Set<String> f = favorites.computeIfAbsent(p, k -> new LinkedHashSet<>());
        if (f.remove(id)) return false;
        f.add(id);
        return true;
    }
    public synchronized Set<String> favorites(UUID p) { Set<String> f = favorites.get(p); return f == null ? Set.of() : new LinkedHashSet<>(f); }

    /** Tenue préréglée n (0..3) sous forme « EMPLACEMENT=id;EMPLACEMENT=id », vide si libre. */
    public synchronized String preset(UUID p, int n) { String[] a = presets.get(p); return a == null || n < 0 || n >= PRESETS || a[n] == null ? "" : a[n]; }
    synchronized void setPreset(UUID p, int n, String v) { presets.computeIfAbsent(p, k -> new String[PRESETS])[n] = v; }
    public synchronized List<String> pins(UUID p) { List<String> l = pins.get(p); return l == null ? List.of() : new ArrayList<>(l); }
    /** Épingle ou désépingle une quête (3 au maximum) ; renvoie vrai si elle est maintenant épinglée, lève une erreur si la liste est pleine. */
    public synchronized boolean togglePin(UUID p, String questId) {
        List<String> l = pins.computeIfAbsent(p, k -> new ArrayList<>());
        if (l.remove(questId)) return false;
        if (l.size() >= MAX_PINS) throw new EmeroException("3 quêtes épinglées au maximum : retirez-en une d'abord.");
        l.add(questId);
        return true;
    }
    public synchronized void unpin(UUID p, String questId) { List<String> l = pins.get(p); if (l != null) l.remove(questId); }

    synchronized void writeExtra(DataOutputStream out) throws IOException {
        out.writeInt(favorites.size());
        for (var e : favorites.entrySet()) { out.writeUTF(e.getKey().toString()); out.writeInt(e.getValue().size()); for (String id : e.getValue()) out.writeUTF(id); }
        out.writeInt(presets.size());
        for (var e : presets.entrySet()) { out.writeUTF(e.getKey().toString()); for (int i = 0; i < PRESETS; i++) out.writeUTF(e.getValue()[i] == null ? "" : e.getValue()[i]); }
        out.writeInt(pins.size());
        for (var e : pins.entrySet()) { out.writeUTF(e.getKey().toString()); out.writeInt(e.getValue().size()); for (String id : e.getValue()) out.writeUTF(id); }
    }

    static void readExtra(DataInput in, Locker l) throws IOException {
        for (int i = bounded(in.readInt()); i > 0; i--) {
            UUID p = UUID.fromString(in.readUTF());
            for (int j = bounded(in.readInt()); j > 0; j--) l.toggleFavorite(p, in.readUTF());
        }
        for (int i = bounded(in.readInt()); i > 0; i--) {
            UUID p = UUID.fromString(in.readUTF());
            for (int j = 0; j < PRESETS; j++) { String v = in.readUTF(); if (!v.isEmpty()) l.setPreset(p, j, v); }
        }
        for (int i = bounded(in.readInt()); i > 0; i--) {
            UUID p = UUID.fromString(in.readUTF());
            for (int j = bounded(in.readInt()); j > 0; j--) { String id = in.readUTF(); try { l.togglePin(p, id); } catch (EmeroException ignored) { /* au-delà de 3 */ } }
        }
    }

    synchronized void enqueue(UUID p, Cosmetics.Grant g) { pending.computeIfAbsent(p, k -> new ArrayList<>()).add(g); }

    /** Retire et renvoie les objets en attente. À n'appeler que si le serveur va les remettre (voir {@link #restore}). */
    public synchronized List<Cosmetics.Grant> drain(UUID p) {
        List<Cosmetics.Grant> l = pending.remove(p);
        return l == null ? List.of() : l;
    }
    public synchronized void restore(UUID p, Cosmetics.Grant g) { enqueue(p, g); }
    public synchronized int pendingCount(UUID p) { List<Cosmetics.Grant> l = pending.get(p); return l == null ? 0 : l.size(); }

    /** Écrit le casier dans le flux du fichier Reforgé (sauvegarde atomique unique). */
    synchronized void write(DataOutputStream out) throws IOException {
        out.writeInt(equipped.size());
        for (var e : equipped.entrySet()) {
            out.writeUTF(e.getKey().toString()); out.writeInt(e.getValue().size());
            for (var x : e.getValue().entrySet()) { out.writeUTF(x.getKey().name()); out.writeUTF(x.getValue()); }
        }
        out.writeInt(pending.size());
        for (var e : pending.entrySet()) {
            out.writeUTF(e.getKey().toString()); out.writeInt(e.getValue().size());
            for (Cosmetics.Grant g : e.getValue()) { out.writeUTF(g.itemId()); out.writeInt(g.count()); }
        }
    }

    static void read(DataInput in, Locker l) throws IOException {
        for (int i = bounded(in.readInt()); i > 0; i--) {
            UUID p = UUID.fromString(in.readUTF());
            for (int j = bounded(in.readInt()); j > 0; j--) {
                String s = in.readUTF(), id = in.readUTF();
                try { l.equip(p, Cosmetics.Slot.valueOf(s), id); } catch (IllegalArgumentException ignored) { /* emplacement retiré */ }
            }
        }
        for (int i = bounded(in.readInt()); i > 0; i--) {
            UUID p = UUID.fromString(in.readUTF());
            for (int j = bounded(in.readInt()); j > 0; j--) l.enqueue(p, new Cosmetics.Grant(in.readUTF(), in.readInt()));
        }
    }

    private static int bounded(int n) throws IOException {
        if (n < 0 || n > 1_000_000) throw new IOException("Casier corrompu.");
        return n;
    }
}
