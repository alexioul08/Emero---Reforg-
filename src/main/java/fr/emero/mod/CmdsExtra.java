package fr.emero.mod;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.level.ServerPlayer;

/** Commandes des fonctions expérimentales 2.2 (bourse, enchères, commandes du marché, loyers, chèques…). */
final class CmdsExtra {
   private static final Random RND = new Random();

   private CmdsExtra() {
   }

   private static emero.Extras x() {
      return Service.eco.extras;
   }

   private static long money(CommandContext<CommandSourceStack> c, String arg) {
      try {
         long v = emero.Money.parse(StringArgumentType.getString(c, arg));
         if (v <= 0L) {
            throw new IllegalArgumentException();
         }

         return v;
      } catch (RuntimeException e) {
         throw new emero.EmeroException("Montant invalide : écrivez par exemple 12 ou 12,50.");
      }
   }

   private static ServerPlayer pl(CommandContext<CommandSourceStack> c) throws Exception {
      return c.getSource().getPlayerOrException();
   }

   private static void out(CommandContext<CommandSourceStack> c, String s) {
      Cmds.out(c, s);
   }

   private static UUID target(CommandContext<CommandSourceStack> c, String arg) {
      UUID id = Service.eco.findByName(StringArgumentType.getString(c, arg));
      if (id == null) throw new emero.EmeroException("Joueur inconnu : " + StringArgumentType.getString(c, arg) + ".");
      return id;
   }

   private static int run(CommandContext<CommandSourceStack> c, Cmds.Body b) {
      return Cmds.guard(c, () -> {
         b.run();
         Service.save();
      });
   }

   static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
      var cats = (com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack>)(c, b) -> SharedSuggestionProvider.suggest(List.of(emero.Extras.CATS), b);
      root.then(Commands.literal("top").executes(c -> run(c, () -> top(c, "fortune")))
         .then(Commands.argument("type", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(List.of("fortune", "niveau", "metiers"), b))
            .executes(c -> run(c, () -> top(c, StringArgumentType.getString(c, "type"))))));
      root.then(Commands.literal("bourse")
         .executes(c -> run(c, () -> {
            out(c, "§6Bourse§r (1 part = ~10 Émeri au cours normal ; frais 1 %)");
            for (String l : x().portfolio(Service.eco, pl(c).getUUID())) {
               out(c, l);
            }
         }))
         .then(Commands.literal("acheter").then(Commands.argument("categorie", StringArgumentType.word()).suggests(cats)
            .then(Commands.argument("parts", LongArgumentType.longArg(1L)).executes(c -> run(c, () -> out(c,
               x().buyShares(Service.eco, pl(c).getUUID(), StringArgumentType.getString(c, "categorie"), LongArgumentType.getLong(c, "parts"), System.currentTimeMillis())))))))
         .then(Commands.literal("vendre").then(Commands.argument("categorie", StringArgumentType.word()).suggests(cats)
            .then(Commands.argument("parts", LongArgumentType.longArg(1L)).executes(c -> run(c, () -> out(c,
               x().sellShares(Service.eco, pl(c).getUUID(), StringArgumentType.getString(c, "categorie"), LongArgumentType.getLong(c, "parts"), System.currentTimeMillis()))))))));
      root.then(Commands.literal("assurance")
         .then(Commands.literal("souscrire").executes(c -> run(c, () -> {
            UUID p = pl(c).getUUID(); x().insure(Service.eco, p, 1);
            out(c, "Formule STANDARD : " + Service.fmt(Service.eco.cfg.expInsureCost) + "/période · couverture " + Service.eco.cfg.expInsurePayoutPct + " %.");
         })).then(Commands.argument("formule", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(List.of("standard", "plus", "premium"), b)).executes(c -> run(c, () -> {
            String v = StringArgumentType.getString(c, "formule").toLowerCase(java.util.Locale.ROOT);
            int plan = switch (v) { case "standard" -> 1; case "plus" -> 2; case "premium" -> 3; default -> throw new emero.EmeroException("Formule inconnue : standard, plus ou premium."); };
            UUID p = pl(c).getUUID(); x().insure(Service.eco, p, plan);
            out(c, "Formule " + v.toUpperCase(java.util.Locale.ROOT) + " souscrite : " + Service.fmt(x().insuranceCost(Service.eco, p)) + "/période · couverture " + x().insurancePayoutPct(Service.eco, p) + " %.");
         }))))
         .then(Commands.literal("statut").executes(c -> run(c, () -> {
            UUID p = pl(c).getUUID(); int plan = x().insurancePlan(p);
            if (plan == 0) out(c, "Aucune assurance active.");
            else out(c, "Assurance " + List.of("", "STANDARD", "PLUS", "PREMIUM").get(plan) + " · " + Service.fmt(x().insuranceCost(Service.eco, p)) + "/période · couverture " + x().insurancePayoutPct(Service.eco, p) + " %.");
         })))
         .then(Commands.literal("resilier").executes(c -> run(c, () -> {
            x().insure(Service.eco, pl(c).getUUID(), 0);
            out(c, "Assurance résiliée.");
         }))));

      root.then(Commands.literal("entreprise")
         .executes(c -> run(c, () -> { for (String line : x().companyList(Service.eco)) out(c, line); }))
         .then(Commands.literal("liste").executes(c -> run(c, () -> { for (String line : x().companyList(Service.eco)) out(c, line); })))
         .then(Commands.literal("creer").then(Commands.argument("nom", StringArgumentType.greedyString()).executes(c -> run(c, () -> {
            emero.Extras.Company co = x().createCompany(Service.eco, pl(c).getUUID(), StringArgumentType.getString(c, "nom"), System.currentTimeMillis());
            out(c, "Entreprise créée : §6#" + co.id + " " + co.name + "§r. Capital : 10 000 parts détenues par le fondateur.");
         }))))
         .then(Commands.literal("info").then(Commands.argument("id", LongArgumentType.longArg(1L)).executes(c -> run(c, () -> {
            for (String line : x().companyInfo(Service.eco, LongArgumentType.getLong(c, "id"))) out(c, line);
         }))))
         .then(Commands.literal("depot").then(Commands.argument("id", LongArgumentType.longArg(1L)).then(Commands.argument("montant", StringArgumentType.word()).executes(c -> run(c, () ->
            out(c, x().depositCompany(Service.eco, pl(c).getUUID(), LongArgumentType.getLong(c, "id"), money(c, "montant"), System.currentTimeMillis())))))))
         .then(Commands.literal("retrait").then(Commands.argument("id", LongArgumentType.longArg(1L)).then(Commands.argument("montant", StringArgumentType.word()).executes(c -> run(c, () ->
            out(c, x().withdrawCompany(Service.eco, pl(c).getUUID(), LongArgumentType.getLong(c, "id"), money(c, "montant"), System.currentTimeMillis())))))))
         .then(Commands.literal("embaucher").then(Commands.argument("id", LongArgumentType.longArg(1L)).then(Commands.argument("joueur", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(Service.eco.names.values(), b)).then(Commands.argument("salaire", StringArgumentType.word()).executes(c -> run(c, () ->
            out(c, x().hire(Service.eco, pl(c).getUUID(), LongArgumentType.getLong(c, "id"), target(c, "joueur"), money(c, "salaire"), System.currentTimeMillis()))))))))
         .then(Commands.literal("salaire").then(Commands.argument("id", LongArgumentType.longArg(1L)).then(Commands.argument("joueur", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(Service.eco.names.values(), b)).then(Commands.argument("montant", StringArgumentType.word()).executes(c -> run(c, () ->
            out(c, x().setWage(Service.eco, pl(c).getUUID(), LongArgumentType.getLong(c, "id"), target(c, "joueur"), money(c, "montant"), System.currentTimeMillis()))))))))
         .then(Commands.literal("licencier").then(Commands.argument("id", LongArgumentType.longArg(1L)).then(Commands.argument("joueur", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(Service.eco.names.values(), b)).executes(c -> run(c, () ->
            out(c, x().fire(Service.eco, pl(c).getUUID(), LongArgumentType.getLong(c, "id"), target(c, "joueur"), System.currentTimeMillis())))))))
         .then(Commands.literal("parts").then(Commands.argument("id", LongArgumentType.longArg(1L)).then(Commands.argument("quantite", LongArgumentType.longArg(0L)).then(Commands.argument("prix", StringArgumentType.word()).executes(c -> run(c, () -> {
            long qty = LongArgumentType.getLong(c, "quantite");
            long price = qty == 0L ? 0L : money(c, "prix");
            out(c, x().offerCompanyShares(Service.eco, pl(c).getUUID(), LongArgumentType.getLong(c, "id"), qty, price));
         }))))))
         .then(Commands.literal("investir").then(Commands.argument("id", LongArgumentType.longArg(1L)).then(Commands.argument("parts", LongArgumentType.longArg(1L)).executes(c -> run(c, () ->
            out(c, x().buyCompanyShares(Service.eco, pl(c).getUUID(), LongArgumentType.getLong(c, "id"), LongArgumentType.getLong(c, "parts"), System.currentTimeMillis())))))))
         .then(Commands.literal("dividendes").then(Commands.argument("id", LongArgumentType.longArg(1L)).then(Commands.argument("montant", StringArgumentType.word()).executes(c -> run(c, () ->
            out(c, x().distributeDividends(Service.eco, pl(c).getUUID(), LongArgumentType.getLong(c, "id"), money(c, "montant"), System.currentTimeMillis())))))))
         .then(Commands.literal("vendre").then(Commands.argument("id", LongArgumentType.longArg(1L)).then(Commands.argument("objet", StringArgumentType.word()).then(Commands.argument("quantite", LongArgumentType.longArg(1L)).executes(c -> run(c, () -> {
            ServerPlayer p = pl(c); String itemId = StringArgumentType.getString(c, "objet");
            if (!itemId.contains(":")) itemId = "minecraft:" + itemId;
            net.minecraft.world.item.Item it = Inv.item(itemId); long qty = LongArgumentType.getLong(c, "quantite");
            if (it == null || Inv.count(p, it) < qty) throw new emero.EmeroException("Objet inconnu ou quantité insuffisante dans l'inventaire.");
            Inv.remove(p, it, qty);
            try {
               long gain = Service.eco.sellToCompany("company-sale-" + UUID.randomUUID(), p.getUUID(), LongArgumentType.getLong(c, "id"), itemId, qty, System.currentTimeMillis());
               out(c, "Vente pour l'entreprise : +" + Service.fmt(gain) + " dans sa trésorerie.");
            } catch (RuntimeException ex) { Inv.give(p, it, qty); throw ex; }
         }))))))
      );
      root.then(Commands.literal("enchere")
         .then(Commands.literal("liste").executes(c -> run(c, () -> {
            long now = System.currentTimeMillis();
            if (x().auctions.isEmpty()) {
               out(c, "Aucune enchère en cours.");
            }

            for (emero.Extras.Auction a : x().auctions.values()) {
               out(c, "#" + a.id + " " + a.qty + "x " + Service.eco.items.get(a.item).name + " — " + (a.bidder == null ? "départ " + Service.fmt(a.start) : "mise " + Service.fmt(a.top)) + " — fin dans " + Math.max(0L, (a.end - now) / 60000L) + " min");
            }
         })))
         .then(Commands.literal("creer").then(Commands.argument("objet", StringArgumentType.word())
            .then(Commands.argument("quantite", LongArgumentType.longArg(1L)).then(Commands.argument("montant", StringArgumentType.word())
               .then(Commands.argument("minutes", LongArgumentType.longArg(1L)).executes(c -> run(c, () -> {
                  ServerPlayer p = pl(c);
                  String id = StringArgumentType.getString(c, "objet");
                  if (!id.contains(":")) {
                     id = "minecraft:" + id;
                  }

                  long q = LongArgumentType.getLong(c, "quantite");
                  net.minecraft.world.item.Item it = Inv.item(id);
                  if (it == null) {
                     throw new emero.EmeroException("Objet inconnu : " + id);
                  }

                  if (Inv.count(p, it) < q) {
                     throw new emero.EmeroException("Vous n'avez pas assez de cet objet (objets renommés/enchantés/abîmés exclus).");
                  }

                  emero.Extras.Auction a = x().createAuction(Service.eco, p.getUUID(), id, q, money(c, "montant"), LongArgumentType.getLong(c, "minutes") * 60000L, System.currentTimeMillis());
                  Inv.remove(p, it, q);
                  out(c, "Enchère #" + a.id + " créée : objets mis en séquestre.");
               })))))))
         .then(Commands.literal("miser").then(Commands.argument("id", LongArgumentType.longArg(1L)).then(Commands.argument("montant", StringArgumentType.word())
            .executes(c -> run(c, () -> out(c, x().bid(Service.eco, pl(c).getUUID(), LongArgumentType.getLong(c, "id"), money(c, "montant"), System.currentTimeMillis())))))))
         .then(Commands.literal("reclamer").executes(c -> run(c, () -> {
            ServerPlayer p = pl(c);
            int n = 0;
            for (String d : x().takeDeliveries(p.getUUID())) {
               String[] f = d.split("\\|");
               net.minecraft.world.item.Item it = Inv.item(f[0]);
               if (it != null) {
                  Inv.give(p, it, Long.parseLong(f[1]));
                  n++;
               }
            }

            out(c, n == 0 ? "Rien à réclamer." : n + " livraison(s) reçue(s).");
         }))));
      root.then(Commands.literal("commandes").executes(c -> run(c, () -> {
         if (x().orders.isEmpty()) {
            out(c, "Aucune commande du marché pour le moment.");
         }

         long now = System.currentTimeMillis();
         for (emero.Extras.Order o : x().orders.values()) {
            out(c, "#" + o.id + " : " + o.remaining + "/" + o.qty + "x " + Service.eco.items.get(o.item).name + " — prime +" + o.bonusBps / 100 + " % — expire dans " + Math.max(0L, (o.expires - now) / 60000L) + " min");
         }

         out(c, "Livrer : /emero livrer <id> <quantité>");
      })));
      root.then(Commands.literal("livrer").then(Commands.argument("id", LongArgumentType.longArg(1L)).then(Commands.argument("quantite", LongArgumentType.longArg(1L))
         .executes(c -> run(c, () -> {
            ServerPlayer p = pl(c);
            emero.Extras.Order o = x().order(LongArgumentType.getLong(c, "id"));
            long q = LongArgumentType.getLong(c, "quantite");
            net.minecraft.world.item.Item it = Inv.item(o.item);
            if (it == null || Inv.count(p, it) < q) {
               throw new emero.EmeroException("Vous n'avez pas assez de cet objet (objets renommés/enchantés/abîmés exclus).");
            }

            Inv.remove(p, it, q);
            try {
               out(c, "Livré : +" + Service.fmt(x().fulfill(Service.eco, p.getUUID(), o.id, q, System.currentTimeMillis())) + " (prime incluse).");
            } catch (RuntimeException e) {
               Inv.give(p, it, q);
               throw e;
            }
         })))));
      root.then(Commands.literal("loyer")
         .then(Commands.literal("proposer").then(Commands.argument("montant", StringArgumentType.word()).executes(c -> run(c, () -> {
            ServerPlayer p = pl(c);
            out(c, x().offerRent(Service.eco, p.getUUID(), Keys.dim(p.level()), p.blockPosition().getX() >> 4, p.blockPosition().getZ() >> 4, money(c, "montant")));
         }))))
         .then(Commands.literal("retirer").executes(c -> run(c, () -> {
            ServerPlayer p = pl(c);
            out(c, x().offerRent(Service.eco, p.getUUID(), Keys.dim(p.level()), p.blockPosition().getX() >> 4, p.blockPosition().getZ() >> 4, 0L));
         })))
         .then(Commands.literal("louer").executes(c -> run(c, () -> {
            ServerPlayer p = pl(c);
            out(c, x().takeRent(Service.eco, p.getUUID(), Keys.dim(p.level()), p.blockPosition().getX() >> 4, p.blockPosition().getZ() >> 4, System.currentTimeMillis()));
         })))
         .then(Commands.literal("terminer").executes(c -> run(c, () -> {
            ServerPlayer p = pl(c);
            out(c, x().endRent(Service.eco, p.getUUID(), Keys.dim(p.level()), p.blockPosition().getX() >> 4, p.blockPosition().getZ() >> 4));
         }))));
      root.then(Commands.literal("cheque")
         .then(Commands.literal("emettre").then(Commands.argument("montant", StringArgumentType.word()).executes(c -> run(c, () -> {
            long a = money(c, "montant");
            String code = x().issueCheque(Service.eco, pl(c).getUUID(), a, System.currentTimeMillis(), RND);
            out(c, "Chèque de " + Service.fmt(a) + " émis. Code à donner : " + code + " (encaissement : /emero cheque encaisser " + code + ").");
         }))))
         .then(Commands.literal("encaisser").then(Commands.argument("code", StringArgumentType.word()).executes(c -> run(c, () ->
            out(c, "Chèque encaissé : +" + Service.fmt(x().cashCheque(Service.eco, pl(c).getUUID(), StringArgumentType.getString(c, "code"), System.currentTimeMillis()))))))));
   }

   private static void top(CommandContext<CommandSourceStack> c, String kind) {
      if (!List.of("fortune", "niveau", "metiers").contains(kind)) {
         throw new emero.EmeroException("Types : fortune, niveau, metiers.");
      }

      out(c, "§6Classement " + kind + "§r");
      for (String l : x().leaderboard(Service.eco, kind, 10)) {
         out(c, l);
      }
   }
}
