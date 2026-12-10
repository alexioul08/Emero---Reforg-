package emero;

import java.util.*;

/**
 * Catalogue des cosmétiques propres à Émero Reforgé, objets vanilla du Pass et reliques évolutives.
 * Données pures (aucune dépendance Minecraft) : le serveur valide, le client n'affiche que ce catalogue.
 */
public final class Cosmetics {
    private Cosmetics() {}

    public enum Slot {
        AURA("Aura"), CAPE("Cape"), FRAME("Cadre de nom"), HAT("Chapeau"), BACKPACK("Sac à dos"), ARMOR("Armure"), EMOTE("Emote"), THEME("Thème");
        public final String label;
        Slot(String l) { label = l; }
    }

    /** rarity : 0 commun, 1 rare, 2 épique, 3 légendaire. color : ARGB d'accent pour l'interface. */
    public record Item(String id, Slot slot, String name, int rarity, int level, int color, String blurb) {}

    /** Objet vanilla offert par un palier : id « namespace:objet », quantité. */
    public record Grant(String itemId, int count) {}

    /** Relique évolutive : change de stade selon le niveau général du joueur. */
    public record Relic(String id, String name, String[] stageNames, int[] stageLevels, String[] icons) {
        public int stage(int generalLevel) {
            int s = 0;
            for (int i = 0; i < stageLevels.length; i++) if (generalLevel >= stageLevels[i]) s = i;
            return s;
        }
        /** Niveau général du prochain stade, ou -1 si le stade maximal est atteint. */
        public int nextLevel(int generalLevel) {
            int s = stage(generalLevel);
            return s + 1 < stageLevels.length ? stageLevels[s + 1] : -1;
        }
    }

    private static final Map<String, Item> BY_ID = new LinkedHashMap<>();
    private static final Map<Integer, String> BY_LEVEL = new HashMap<>();
    private static final Map<Integer, Grant> GRANTS = new HashMap<>();
    public static final List<Relic> RELICS;

    /** Identifiant de l'objet physique qui correspond au cosmétique : un jeton à porter, ou une pièce de l'armure d'Émero. */
    public static String physicalItem(String cosId) {
        return switch (cosId) {
            case "cos:armor-helm" -> "emero:emero_helmet";
            case "cos:armor-chest" -> "emero:emero_chestplate";
            case "cos:armor-legs" -> "emero:emero_leggings";
            case "cos:armor-boots" -> "emero:emero_boots";
            default -> "emero:" + cosId.substring(cosId.indexOf(':') + 1).replace('-', '_');
        };
    }

    private static void add(String id, Slot s, String name, int rarity, int level, int color, String blurb) {
        Item it = new Item("cos:" + id, s, name, rarity, level, color, blurb);
        BY_ID.put(it.id(), it);
        BY_LEVEL.put(level, it.id());
    }

    static {
        add("aura-ember", Slot.AURA, "Aura de braise", 0, 3, 0xFFFF8A3D, "Des braises chaudes dansent autour de vous.");
        add("emote-wave", Slot.EMOTE, "Salut", 0, 6, 0xFF5CCBFF, "Un geste amical pour les rencontres.");
        add("frame-bronze", Slot.FRAME, "Cadre de bronze", 0, 9, 0xFFC98B55, "Un liseré de bronze autour de votre pseudo.");
        add("hat-explorer", Slot.HAT, "Chapeau d'explorateur", 0, 13, 0xFFB08A5A, "Pour les marcheurs infatigables.");
        add("cape-emerald", Slot.CAPE, "Cape émeraude", 1, 16, 0xFF35E6A1, "Une cape d'un vert profond.");
        add("theme-aurore", Slot.THEME, "Thème Aurore", 1, 19, 0xFF5CE6C8, "Les menus virent au turquoise.");
        add("back-satchel", Slot.BACKPACK, "Besace de voyage", 1, 23, 0xFFA7774A, "Une besace en cuir sur le dos.");
        add("emote-cheer", Slot.EMOTE, "Victoire", 1, 26, 0xFFFFD166, "Les bras levés après l'effort.");
        add("aura-frost", Slot.AURA, "Aura de givre", 1, 29, 0xFF9BE3FF, "Des flocons légers vous suivent.");
        add("hat-crown", Slot.HAT, "Couronne dorée", 2, 31, 0xFFFFD166, "Réservée aux plus assidus.");
        add("armor-helm", Slot.ARMOR, "Casque d'Émero", 2, 33, 0xFF35E6A1, "Pièce 1/4 de l'armure d'Émero.");
        add("cape-dusk", Slot.CAPE, "Cape du crépuscule", 2, 36, 0xFFC6A1FF, "Un dégradé violet et or.");
        add("emote-dance", Slot.EMOTE, "Danse", 2, 38, 0xFFFF8FB8, "Pour célébrer en grand.");
        add("frame-gold", Slot.FRAME, "Cadre doré", 2, 39, 0xFFFFD166, "Un cadre doré brillant.");
        add("theme-crepuscule", Slot.THEME, "Thème Crépuscule", 2, 41, 0xFFC6A1FF, "Les menus passent au violet nuit.");
        add("armor-chest", Slot.ARMOR, "Plastron d'Émero", 2, 43, 0xFF35E6A1, "Pièce 2/4 de l'armure d'Émero.");
        add("back-wings", Slot.BACKPACK, "Ailes d'émeraude", 3, 46, 0xFF5CE6C8, "Des ailes translucides.");
        add("armor-legs", Slot.ARMOR, "Jambières d'Émero", 2, 47, 0xFF35E6A1, "Pièce 3/4 de l'armure d'Émero.");
        add("aura-royal", Slot.AURA, "Aura royale", 3, 48, 0xFFFFD166, "Un halo d'or pur.");
        add("hat-wizard", Slot.HAT, "Chapeau de sorcier", 0, 4, 0xFF7A5CE0, "Étoilé, pointu, un peu magique.");
        add("back-quiver", Slot.BACKPACK, "Carquois d'archer", 0, 8, 0xFFB5834F, "Quatre flèches toujours prêtes.");
        add("hat-leaf", Slot.HAT, "Couronne de feuilles", 0, 11, 0xFF6BC24F, "Cueillie au cœur de la forêt.");
        add("back-miner", Slot.BACKPACK, "Sac de mineur", 0, 14, 0xFF8C6A3C, "Une lampe et une pioche accrochées.");
        add("hat-pirate", Slot.HAT, "Tricorne de pirate", 1, 18, 0xFF2A2222, "Tête de mort et galon d'or.");
        add("cape-flame", Slot.CAPE, "Cape de flammes", 1, 20, 0xFFFF7A1A, "Un dégradé de braise vers l'or.");
        add("hat-viking", Slot.HAT, "Casque viking", 1, 24, 0xFF9AA0B0, "Deux cornes, zéro peur.");
        add("back-bat", Slot.BACKPACK, "Ailes de chauve-souris", 1, 25, 0xFF8C3C82, "Des ailes de nuit membraneuses.");
        add("hat-tophat", Slot.HAT, "Haut-de-forme", 1, 28, 0xFFA01E28, "L'élégance avant tout.");
        add("cape-royal", Slot.CAPE, "Cape royale", 2, 30, 0xFF961430, "Pourpre doublée d'hermine.");
        add("back-jetpack", Slot.BACKPACK, "Réacteur dorsal", 2, 34, 0xFF46C8E6, "Deux réservoirs et des flammes.");
        add("cape-cosmos", Slot.CAPE, "Cape du cosmos", 3, 35, 0xFF78DCFF, "Un ciel étoilé à porter.");
        add("hat-halo", Slot.HAT, "Halo céleste", 3, 40, 0xFFFFEEA0, "Un anneau de lumière flottant.");
        add("back-dragon", Slot.BACKPACK, "Ailes de dragon", 3, 44, 0xFFFC821E, "Membranes de feu et os de dragon.");
        add("armor-boots", Slot.ARMOR, "Bottes d'Émero", 2, 49, 0xFF35E6A1, "Pièce 4/4 de l'armure d'Émero.");

        // Objets vanilla offerts par le Pass (niveau → objet).
        GRANTS.put(2, new Grant("minecraft:bread", 16));
        GRANTS.put(7, new Grant("minecraft:iron_ingot", 8));
        GRANTS.put(12, new Grant("minecraft:golden_carrot", 16));
        GRANTS.put(17, new Grant("minecraft:diamond", 2));
        GRANTS.put(22, new Grant("minecraft:experience_bottle", 16));
        GRANTS.put(27, new Grant("minecraft:golden_apple", 2));
        GRANTS.put(32, new Grant("minecraft:diamond", 4));
        GRANTS.put(37, new Grant("minecraft:netherite_scrap", 2));
        GRANTS.put(42, new Grant("minecraft:totem_of_undying", 1));

        RELICS = List.of(
            new Relic("relic-pick", "Pioche d'Émero",
                new String[]{"Éclat brut", "Éclat poli", "Éclat runique", "Éclat souverain", "Éclat légendaire"}, new int[]{1, 10, 20, 35, 50},
                new String[]{"minecraft:wooden_pickaxe", "minecraft:stone_pickaxe", "minecraft:iron_pickaxe", "minecraft:diamond_pickaxe", "minecraft:netherite_pickaxe"}),
            new Relic("relic-blade", "Lame d'Émero",
                new String[]{"Éclat brut", "Éclat poli", "Éclat runique", "Éclat souverain", "Éclat légendaire"}, new int[]{1, 10, 20, 35, 50},
                new String[]{"minecraft:wooden_sword", "minecraft:stone_sword", "minecraft:iron_sword", "minecraft:diamond_sword", "minecraft:netherite_sword"}));
    }

    public static Item byId(String id) { return id == null ? null : BY_ID.get(id); }
    public static List<Item> all() { return List.copyOf(BY_ID.values()); }
    public static List<Item> inSlot(Slot s) {
        List<Item> out = new ArrayList<>();
        for (Item i : BY_ID.values()) if (i.slot() == s) out.add(i);
        return out;
    }
    /** Cosmétique offert au niveau de Pass donné, ou null. */
    public static Item forLevel(int level) { return byId(BY_LEVEL.get(level)); }
    /** Objet vanilla offert au niveau de Pass donné, ou null. */
    public static Grant grantForLevel(int level) { return GRANTS.get(level); }

    /** Les identifiants de récompense d'objet vanilla encodent l'objet : « saison:item-12@minecraft:golden_carrot*16 ». */
    public static String grantId(String seasonId, int level, Grant g) { return seasonId + ":item-" + level + "@" + g.itemId() + "*" + g.count(); }
    public static Grant parseGrant(String rewardId) {
        if (rewardId == null) return null;
        int at = rewardId.indexOf('@'), star = rewardId.lastIndexOf('*');
        if (at < 0 || star < at) return null;
        try { return new Grant(rewardId.substring(at + 1, star), Integer.parseInt(rewardId.substring(star + 1))); }
        catch (NumberFormatException e) { return null; }
    }

    /** Couleur d'accent d'un thème équipé ("" ou inconnu → 0 = thème par défaut). */
    public static int themeColor(String id) {
        Item i = byId(id);
        return i != null && i.slot() == Slot.THEME ? i.color() : 0;
    }
}
