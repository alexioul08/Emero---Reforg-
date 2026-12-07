package emero;

import java.nio.file.Files;
import java.util.UUID;

public final class ReforgedTests {
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    public static void main(String[] args) throws Exception {
        long now = 1_800_000_000_000L;
        Reforged.Season shortSeason = Reforged.Season.create("test-3j", "Mini-saison", now, 3);
        check(shortSeason.endsAt() - shortSeason.startsAt() == 3L * 86_400_000L, "durée libre de saison");
        Reforged engine = new Reforged(shortSeason);
        engine.addQuest(new Reforged.Quest("mine-10", "Mineur débutant", Reforged.Category.DAILY, Reforged.Activity.MINE, "minecraft:coal_ore", 10, 75, 30, false));
        UUID player = UUID.randomUUID();
        check(engine.record(player, Reforged.Activity.MINE, "minecraft:coal_ore", 6, now).isEmpty(), "quête encore en cours");
        check(engine.record(player, Reforged.Activity.MINE, "minecraft:coal_ore", 4, now).size() == 1, "quête terminée");
        engine.addQuest(new Reforged.Quest("mine-other", "Autre quête", Reforged.Category.DAILY, Reforged.Activity.MINE, "*", 1, 1, 1, false));
        check(engine.record(player, Reforged.Activity.MINE, "minecraft:coal_ore", 1, now, java.util.Set.of("mine-10")).isEmpty(),
            "rotation : les quêtes hors rotation ne progressent pas");
        Config config = new Config(); config.minedEmeraldsOnly = 0; config.jobRequirements = 0;
        Economy economy = new Economy(config);
        check(engine.claim(player, "mine-10", now, economy), "récompense réclamée");
        check(!engine.claim(player, "mine-10", now, economy), "double réclamation refusée");
        check(economy.balance(player) == 75, "paiement exact");
        check(engine.player(player).seasonXp == 30, "XP saisonnière");
        var file = Files.createTempFile("emero-reforged", ".dat");
        engine.save(file);
        Reforged loaded = Reforged.load(file);
        check(loaded.player(player).seasonXp == 30, "XP persistée");
        check(loaded.player(player).claimed.contains("mine-10"), "récompense réclamée persistée");
        check(!loaded.claim(player, "mine-10", now, economy), "pas de paiement après rechargement");
        check(loaded.season().endsAt() == shortSeason.endsAt(), "dates de saison persistées");
        ReforgedV2Tests.run();
        System.out.println("OK ReforgedTests — durée configurable, tracking, paiement unique et persistance");
    }
}
