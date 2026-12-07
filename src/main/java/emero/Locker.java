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
    synchronized void equip(UUID p, Cosmetics.Slot s, String id) {
        equipped.computeIfAbsent(p, k -> new EnumMap<>(Cosmetics.Slot.class)).put(s, id);
    }
    public synchronized void unequip(UUID p, Cosmetics.Slot s) {
        EnumMap<Cosmetics.Slot, String> m = equipped.get(p);
        if (m != null) m.remove(s);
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
