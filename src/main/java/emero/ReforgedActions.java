package emero;

import java.util.UUID;

/**
 * Actions Reforgé demandées par le client. Toute demande est revalidée ici : le client ne peut ni
 * déclarer une quête terminée, ni créditer une récompense, ni s'attribuer des droits d'administration
 * (le booléen {@code admin} est calculé côté serveur à partir des permissions réelles).
 */
public final class ReforgedActions {
    private ReforgedActions() {}

    /** Résultat : message à afficher (préfixe ✖ en cas d'erreur) + informations pour les animations. */
    public record Outcome(String message, boolean error, boolean levelUp, int newLevel, long emeralds, String celebrate) {
        static Outcome ok(String m) { return new Outcome(m, false, false, 0, 0, ""); }
        static Outcome err(String m) { return new Outcome("✖ " + m, true, false, 0, 0, ""); }
    }

    public static Outcome handle(Reforged r, Economy eco, UUID player, String adminName, boolean admin, String action, String arg, long a, long b, long now) {
        try {
            return switch (action) {
                case "rf_open", "rf_refresh" -> Outcome.ok("");
                case "rf_claim" -> claimQuest(r, eco, player, arg, now);
                case "rf_tier" -> claimTier(r, eco, player, (int) a, now);
                case "rf_tierall" -> claimAll(r, eco, player, now);
                case "rf_equip" -> { r.equipCosmetic(player, arg); yield Outcome.ok("Équipé : " + Cosmetics.byId(arg).name() + "."); }
                case "rf_unequip" -> { r.unequipSlot(player, arg); yield Outcome.ok("Emplacement libéré."); }
                case "rf_preset_save" -> { r.savePreset(player, (int) a); yield Outcome.ok("Tenue " + (a + 1) + " enregistrée."); }
                case "rf_preset_load" -> { int n = r.loadPreset(player, (int) a); yield Outcome.ok("Tenue " + (a + 1) + " équipée (" + n + " élément" + (n > 1 ? "s" : "") + ")."); }
                case "rf_fav" -> Outcome.ok(r.toggleFavorite(player, arg) ? "Ajouté aux favoris." : "Retiré des favoris.");
                case "rf_pin" -> Outcome.ok(r.togglePin(player, arg) ? "Quête épinglée à l'écran." : "Quête désépinglée.");
                case "rf_title" -> { r.equipTitle(player, arg); yield Outcome.ok(arg.isEmpty() ? "Titre retiré." : "Titre équipé."); }
                default -> action.startsWith("rf_a_") ? admin(r, eco, adminName, admin, action, arg, a, b, now) : Outcome.err("Action inconnue.");
            };
        } catch (EmeroException | IllegalArgumentException | ArithmeticException ex) {
            return Outcome.err(ex.getMessage() == null ? "Opération refusée." : ex.getMessage());
        }
    }

    private static Outcome claimQuest(Reforged r, Economy eco, UUID p, String id, long now) {
        if (!r.isEnabled("quests")) return Outcome.err("Les quêtes sont désactivées.");
        Reforged.ClaimResult c = r.claimQuest(p, id, now, eco);
        if (!c.ok()) return Outcome.err("Quête non terminée ou déjà récupérée.");
        String m = "Récompense récupérée : +" + Money.number(c.emeralds()) + " Ɇ · +" + c.seasonXp() + " XP saison";
        return new Outcome(m, false, c.levelAfter() > c.levelBefore(), c.levelAfter(), c.emeralds(), "quest");
    }

    private static Outcome claimTier(Reforged r, Economy eco, UUID p, int level, long now) {
        Reforged.ClaimResult c = r.claimTier(p, level, now, eco);
        if (!c.ok()) return Outcome.err("Palier déjà récupéré.");
        return new Outcome("Palier " + level + " : " + c.reward().name() + (c.emeralds() > 0 ? " (+" + Money.number(c.emeralds()) + " Ɇ)" : ""),
            false, false, 0, c.emeralds(), "tier:" + level);
    }

    private static Outcome claimAll(Reforged r, Economy eco, UUID p, long now) {
        var got = r.claimAllTiers(p, now, eco);
        if (got.isEmpty()) return Outcome.err("Aucune récompense à récupérer.");
        long em = 0;
        for (var w : got) if (w.type() == Reforged.RewardType.EMERALDS) em += w.amount();
        return new Outcome(got.size() + " récompense(s) récupérée(s)" + (em > 0 ? " (+" + Money.number(em) + " Ɇ)" : "") + ".", false, false, 0, em, "tier:all");
    }

    private static Outcome admin(Reforged r, Economy eco, String who, boolean admin, String action, String arg, long a, long b, long now) {
        if (!admin) return Outcome.err("Accès refusé.");
        switch (action) {
            case "rf_a_xp" -> {
                UUID t = eco.findByName(arg);
                if (t == null) return Outcome.err("Joueur inconnu : « " + arg + " ».");
                int lvl = r.grantSeasonXp(t, a);
                r.audit(who, "XP", arg + " " + (a >= 0 ? "+" : "") + a + " → niveau " + lvl, now);
                return Outcome.ok("XP saisonnière de " + arg + " modifiée (" + (a >= 0 ? "+" : "") + a + ") — niveau " + lvl + ".");
            }
            case "rf_a_reset" -> {
                UUID t = eco.findByName(arg);
                if (t == null) return Outcome.err("Joueur inconnu : « " + arg + " ».");
                r.resetSeasonProgress(t);
                r.audit(who, "RESET", arg, now);
                return Outcome.ok("Progression saisonnière de " + arg + " remise à zéro.");
            }
            case "rf_a_feature" -> {
                r.setFeature(arg, a != 0);
                r.audit(who, "FEATURE", arg + "=" + (a != 0), now);
                return Outcome.ok("Fonctionnalité « " + arg + " » " + (a != 0 ? "activée." : "désactivée."));
            }
            case "rf_a_season" -> { // arg = nom, a = durée en jours
                String name = arg.isBlank() ? "Nouvelle saison" : arg.trim();
                String id = "saison-" + now / 1000;
                r.startSeason(Reforged.Season.create(id, name, now, (int) a), null);
                r.audit(who, "SEASON", name + " (" + a + " j)", now);
                return Outcome.ok("Saison « " + name + " » lancée pour " + a + " jours. Progression des joueurs archivée.");
            }
            case "rf_a_extend" -> { // a = jours à compter de maintenant
                Reforged.Season s = r.season();
                if (a < 1 || a > 366) return Outcome.err("Durée : 1 à 366 jours.");
                r.editSeason(new Reforged.Season(s.id(), s.name(), s.startsAt(), Math.addExact(now, a * 86_400_000L), s.levels(), s.xpPerLevel()));
                r.audit(who, "SEASON_END", s.id() + " dans " + a + " j", now);
                return Outcome.ok("Fin de saison reportée à dans " + a + " jours.");
            }
            case "rf_a_tier" -> { // arg = TYPE|id|nom|montant ; a = niveau
                String[] f = arg.split("\\|", -1);
                if (f.length < 4) return Outcome.err("Format : TYPE|id|nom|montant");
                Reforged.Reward w = new Reforged.Reward(Reforged.RewardType.valueOf(f[0].trim().toUpperCase(java.util.Locale.ROOT)), f[1].trim(), f[2].trim(), Long.parseLong(f[3].trim()));
                r.setTierReward((int) a, w);
                r.audit(who, "TIER", a + " ← " + arg, now);
                return Outcome.ok("Récompense du palier " + a + " mise à jour.");
            }
            case "rf_a_quest" -> { // id|titre|CATEGORIE|ACTIVITE|cible|requis|émeris|xp|DIFFICULTE|description
                String[] f = arg.split("\\|", -1);
                if (f.length < 8) return Outcome.err("Format : id|titre|CATEGORIE|ACTIVITE|cible|requis|émeris|xp[|DIFFICULTE|description]");
                Reforged.Quest q = new Reforged.Quest(f[0].trim(), f[1].trim(),
                    Reforged.Category.valueOf(f[2].trim().toUpperCase(java.util.Locale.ROOT)), Reforged.Activity.valueOf(f[3].trim().toUpperCase(java.util.Locale.ROOT)),
                    f[4].trim(), Long.parseLong(f[5].trim()), Long.parseLong(f[6].trim()), Long.parseLong(f[7].trim()), false,
                    f.length > 9 ? f[9].trim() : null,
                    f.length > 8 && !f[8].isBlank() ? Reforged.Difficulty.valueOf(f[8].trim().toUpperCase(java.util.Locale.ROOT)) : null,
                    a > 0 ? now + a * 3_600_000L : 0L, "");
                r.upsertQuest(q);
                r.audit(who, "QUEST", f[0], now);
                return Outcome.ok("Quête « " + q.title() + " » enregistrée.");
            }
            case "rf_a_delquest" -> {
                boolean ok = r.removeQuest(arg);
                if (ok) r.audit(who, "QUEST_DEL", arg, now);
                return ok ? Outcome.ok("Quête supprimée.") : Outcome.err("Quête inconnue.");
            }
            default -> { return Outcome.err("Action d'administration inconnue."); }
        }
    }
}
