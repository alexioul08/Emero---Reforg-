package fr.emero.mod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

final class Cmds {
   private static final String[] HELP = new String[]{
      "§6Émero — commandes§r (cours de l’émeraude indexé)",
      "/emero : ouvre l'interface (ou touche K)",
      "/solde : votre solde",
      "/payer <joueur> <montant> : envoyer des Émeri (ex. 12,50)",
      "/emero ouvrir [marche|banque|terrains|niveaux] : ouvre un onglet",
      "/emero prix : prix du marché",
      "/emero niveau : votre niveau et vos métiers",
      "/emero historique : vos dernières opérations",
      "§7— Expérimental (si activé par l'admin) —§r",
      "/emero top [fortune|niveau|metiers] · /emero bourse [acheter|vendre <catégorie> <parts>]",
      "/emero enchere liste|creer|miser|reclamer · /emero commandes · /emero livrer <id> <quantité>",
      "/emero loyer proposer|retirer|louer|terminer · /emero cheque emettre|encaisser · /emero assurance souscrire|statut|resilier",
      "/emero entreprise creer|liste|info|depot|retrait|embaucher|salaire|licencier|parts|investir|dividendes|vendre",
      "/emero admin : outils d'administration (opérateurs)"
   };

   private static final String[] ADMIN_HELP = new String[]{
      "§6Émero — administration§r",
      "/emero admin economie : état de l'économie et de la banque",
      "/emero admin donner <joueur|boutique|banque> <montant> [raison]",
      "/emero admin xp ajouter <joueur> <points> | reset <joueur|all> [global|metiers|tout]",
      "/emero admin metier ajouter <joueur> <métier> <points>",
      "/emero admin prerequis <objet> <métier|aucun> [niveau]",
      "/emero admin faillite joueur <joueur> | gracier <joueur> | banque <auto|stable|tension|crise>",
      "/emero admin motdepasse reset <joueur>",
      "/emero admin config [clé valeur] : voir ou modifier la configuration",
      "/emero admin evenement <id|stop> : événement de marché (expérimental, config expEventsOn 1)",
      "/emero admin config exp…On 1 : active les modules expérimentaux ; companiesOn 1 active les entreprises",
      "/emero admin sauvegarde | actualiser"
   };

   private Cmds() {
   }

   private static RequiredArgumentBuilder<CommandSourceStack, String> playerArg() {
      return Commands.argument("joueur", StringArgumentType.word())
         .suggests((c, b) -> SharedSuggestionProvider.suggest((Iterable<String>)(Service.eco == null ? List.of() : Service.eco.names.values()), b));
   }

   private static RequiredArgumentBuilder<CommandSourceStack, String> amountArg() {
      return Commands.argument("montant", StringArgumentType.word());
   }

   private static long amount(CommandContext<CommandSourceStack> c) {
      try {
         long v = emero.Money.parse(StringArgumentType.getString(c, "montant"));
         if (v <= 0L) {
            throw new IllegalArgumentException();
         }

         return v;
      } catch (RuntimeException e) {
         throw new emero.EmeroException("Montant invalide : écrivez par exemple 12 ou 12,50.");
      }
   }

   private static UUID target(CommandContext<CommandSourceStack> c) {
      UUID to = Service.eco.findByName(StringArgumentType.getString(c, "joueur"));
      if (to == null) {
         throw new emero.EmeroException("Joueur inconnu : " + StringArgumentType.getString(c, "joueur") + ".");
      }

      return to;
   }

   private static int pay(CommandContext<CommandSourceStack> c) {
      return guard(c, () -> out(c, Service.pay(player(c), StringArgumentType.getString(c, "joueur"), amount(c), UUID.randomUUID().toString(), System.currentTimeMillis())));
   }

   private static int balance(CommandContext<CommandSourceStack> c) {
      return guard(c, () -> out(c, "Solde : " + Service.fmt(Service.eco.balance(player(c).getUUID())) + "  · dépôt actuel : " + Service.fmt(Service.eco.emeraldSell()) + " / retrait : " + Service.fmt(Service.eco.emeraldBuy())));
   }

   static void register(CommandDispatcher<CommandSourceStack> d) {
      d.register(Commands.literal("solde").requires(Commands.hasPermission(Commands.LEVEL_ALL)).executes(Cmds::balance));
      d.register(Commands.literal("payer").requires(Commands.hasPermission(Commands.LEVEL_ALL)).then(playerArg().then(amountArg().executes(Cmds::pay))));
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("emero").requires(Commands.hasPermission(Commands.LEVEL_ALL));
      root.executes(c -> gui(c, 0));
      root.then(Commands.literal("ouvrir").executes(c -> gui(c, 0))
         .then(Commands.literal("marche").executes(c -> gui(c, 1)))
         .then(Commands.literal("banque").executes(c -> gui(c, 2)))
         .then(Commands.literal("terrains").executes(c -> gui(c, 3)))
         .then(Commands.literal("niveaux").executes(c -> gui(c, 4))));
      root.then(Commands.literal("solde").executes(Cmds::balance));
      root.then(Commands.literal("hub").executes(c -> guard(c, () -> ReforgedBridge.openHub(player(c), 0)))
         .then(Commands.literal("quetes").executes(c -> guard(c, () -> ReforgedBridge.openHub(player(c), 1))))
         .then(Commands.literal("saison").executes(c -> guard(c, () -> ReforgedBridge.openHub(player(c), 2))))
         .then(Commands.literal("casier").executes(c -> guard(c, () -> ReforgedBridge.openHub(player(c), 6))))
         .then(Commands.literal("progression").executes(c -> guard(c, () -> ReforgedBridge.openHub(player(c), 3)))));
      root.then(Commands.literal("quetes").executes(c -> {
         ReforgedBridge.list(player(c));
         return 1;
      }).then(Commands.literal("recuperer")
         .then(Commands.argument("id", StringArgumentType.word()).executes(c -> guard(c, () -> {
            String id = StringArgumentType.getString(c, "id");
            if (!ReforgedBridge.claim(player(c), id)) out(c, "Quête non terminée, déjà récupérée ou identifiant invalide.");
         })))));
      root.then(Commands.literal("pass").executes(c -> guard(c, () -> {
         if (Service.reforged == null) throw new emero.EmeroException("Pass saisonnier indisponible.");
         var season = Service.reforged.season();
         var progress = Service.reforged.player(player(c).getUUID());
         int level = progress.level(season.xpPerLevel(), season.levels());
         out(c, season.name() + " — Pass 100 % gratuit");
         out(c, "Niveau " + level + "/" + season.levels() + " · " + progress.seasonXp + " XP saisonniers");
         out(c, "Fin de saison : " + java.time.Instant.ofEpochMilli(season.endsAt()).atZone(java.time.ZoneId.systemDefault()).toLocalDate());
      })));
      root.then(Commands.literal("payer").then(playerArg().then(amountArg().executes(Cmds::pay))));
      root.then(Commands.literal("prix").executes(c -> guard(c, () -> {
         int n = 0;

         for (emero.Item i : Service.eco.items.values()) {
            if (n++ >= 20) {
               break;
            }

            out(c, i.name + " : achat " + Service.fmt(Service.eco.buyPrice(i)) + " / vente " + Service.fmt(Service.eco.sellPrice(i)) + " (stock " + i.stock + ")");
         }

         out(c, "Indice des prix : " + String.format("%.2f", Service.eco.priceIndex() / 100.0));
      })));
      root.then(Commands.literal("niveau").executes(c -> guard(c, () -> {
         long[] i = emero.Xp.info(Service.eco, player(c).getUUID());
         out(c, "Niveau " + i[0] + "/" + i[4] + " — " + i[1] + " XP" + (i[0] < i[4] ? " (prochain niveau à " + i[3] + " XP, prime " + Service.fmt(i[5]) + ")" : ""));
         for (String job : emero.Jobs.NAMES.keySet()) {
            long[] j = emero.Jobs.info(Service.eco, player(c).getUUID(), job);
            out(c, "  " + emero.Jobs.name(job) + " : niveau " + j[0] + "/" + j[4] + " (" + j[1] + " XP)");
         }

         gui(c, 4);
      })));
      root.then(Commands.literal("historique").executes(c -> guard(c, () -> {
         for (emero.Tx t : Service.eco.history(player(c).getUUID(), 10)) {
            out(c, t.type() + " " + Service.fmt(t.amount()) + " " + t.note());
         }
      })));
      root.then(Commands.literal("aide").executes(c -> {
         for (String l : HELP) {
            out(c, l);
         }

         return 1;
      }));
      CmdsExtra.register(root);
      root.then(admin());
      d.register(root);
   }

   private static LiteralArgumentBuilder<CommandSourceStack> admin() {
      LiteralArgumentBuilder<CommandSourceStack> a = Commands.literal("admin").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
      a.executes(c -> {
         for (String l : ADMIN_HELP) {
            out(c, l);
         }

         return 1;
      });
      a.then(Commands.literal("economie").executes(c -> guard(c, () -> {
         emero.Economy e = Service.eco;
         out(c, "Comptes joueurs : " + Service.fmt(e.circulating()) + " | boutique : " + Service.fmt(e.shopFunds) + " | trésor de la banque : " + Service.fmt(e.bankFunds));
         out(c, "Inflation : +" + e.inflationBps / 100 + " % (prix x" + String.format("%.2f", e.inflationFactor() / 10000.0) + ")");
         out(c, "Réserves physiques : " + e.emeralds + " émeraude(s) ; Émeri émis : " + Service.fmt(e.issued) + " ; dettes effacées : " + Service.fmt(e.writtenOff));
         out(c, "Prêts en cours : " + Service.fmt(e.outstandingPrincipal()) + " ; liquidité " + emero.Bankruptcy.coveragePct(e) + " % ; prêts en défaut " + emero.Bankruptcy.defaultPct(e) + " %");
         String[] st = {"stable", "sous tension", "EN FAILLITE"};
         out(c, "Banque : " + st[e.bankState] + " ; terrains possédés : " + e.claims.size() + " ; invariant monétaire : " + (e.invariantOk() ? "OK" : "VIOLÉ !"));
         int n = 0;

         for (int i = e.log.size() - 1; i >= 0 && n < 8; i--) {
            emero.Tx t = e.log.get(i);
            if (t.type().startsWith("ADMIN") || t.type().equals("BANKRUPT") || t.type().equals("BANK_STATE")) {
               out(c, "  " + t.type() + " " + Service.fmt(t.amount()) + " " + t.note());
               n++;
            }
         }
      })));
      a.then(Commands.literal("actualiser").executes(c -> guard(c, () -> {
         long now = System.currentTimeMillis();
         Service.eco.updatePrices(now);
         Service.eco.processLoans(now);
         emero.Bankruptcy.updateState(Service.eco);
         out(c, "Prix, prêts et état de la banque actualisés. Prêts en retard : " + Service.eco.lateLoans().size() + ".");
      })));
      a.then(
         Commands.literal("evenement")
            .then(
               Commands.argument("id", StringArgumentType.word())
                  .suggests((c, b) -> SharedSuggestionProvider.suggest(Stream.concat(Stream.of("stop"), java.util.Arrays.stream(emero.Experimental.EVENTS).map(emero.Experimental.Event::id)), b))
                  .executes(c -> guard(c, () -> {
                     String id = StringArgumentType.getString(c, "id");
                     if (id.equals("stop")) {
                        Service.eco.event = null;
                        out(c, "Événement terminé.");
                     } else {
                        Service.eco.broadcasts.add(emero.Experimental.start(Service.eco, id, System.currentTimeMillis()));
                        out(c, "Événement lancé." + (Service.eco.cfg.expEvents() ? "" : " Attention : sans effet tant que expEventsOn vaut 0 (/emero admin config expEventsOn 1)."));
                     }
                  }))
            )
      );
      a.then(Commands.literal("sauvegarde").executes(c -> guard(c, () -> {
         try {
            out(c, "Sauvegarde : " + Service.backup());
         } catch (IOException ex) {
            throw new emero.EmeroException("Échec : " + ex.getMessage());
         }
      })));
      a.then(
         Commands.literal("donner")
            .then(
               Commands.argument("joueur", StringArgumentType.word())
                  .suggests((c, b) -> SharedSuggestionProvider.suggest(Stream.concat(Stream.of("boutique", "banque"), Service.eco.names.values().stream()), b))
                  .then(
                     amountArg()
                        .executes(c -> guard(c, () -> give(c, "")))
                        .then(Commands.argument("raison", StringArgumentType.greedyString()).executes(c -> guard(c, () -> give(c, StringArgumentType.getString(c, "raison")))))
                  )
            )
      );
      a.then(
         Commands.literal("xp")
            .then(
               Commands.literal("ajouter")
                  .then(
                     playerArg()
                        .then(Commands.argument("points", LongArgumentType.longArg(1L)).executes(c -> guard(c, () -> {
                           emero.Xp.Gain g = emero.Xp.grant(Service.eco, target(c), LongArgumentType.getLong(c, "points"), System.currentTimeMillis());
                           Service.save();
                           out(c, "XP ajouté : niveau " + g.level + " (+" + g.levelsGained + ", primes " + Service.fmt(g.reward) + ").");
                        })))
                  )
            )
            .then(
               Commands.literal("reset")
                  .then(
                     Commands.argument("joueur", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Stream.concat(Stream.of("all"), Service.eco.names.values().stream()), b))
                        .executes(c -> guard(c, () -> resetXp(c, "tout")))
                        .then(
                           Commands.argument("portée", StringArgumentType.word())
                              .suggests((c, b) -> SharedSuggestionProvider.suggest(List.of("global", "metiers", "tout"), b))
                              .executes(c -> guard(c, () -> resetXp(c, StringArgumentType.getString(c, "portée"))))
                        )
                  )
            )
      );
      a.then(
         Commands.literal("metier")
            .then(
               Commands.literal("ajouter")
                  .then(
                     playerArg()
                        .then(
                           Commands.argument("métier", StringArgumentType.word())
                              .suggests((c, b) -> SharedSuggestionProvider.suggest(emero.Jobs.NAMES.keySet(), b))
                              .then(Commands.argument("points", LongArgumentType.longArg(1L)).executes(c -> guard(c, () -> {
                                 long[] r = emero.Jobs.grant(Service.eco, target(c), StringArgumentType.getString(c, "métier"), LongArgumentType.getLong(c, "points"), System.currentTimeMillis());
                                 Service.save();
                                 out(c, "XP de métier ajouté : +" + r[0] + " niveau(x), primes " + Service.fmt(r[1]) + ".");
                              })))
                        )
                  )
            )
      );
      a.then(
         Commands.literal("prerequis")
            .then(
               Commands.argument("objet", StringArgumentType.word())
                  .then(
                     Commands.argument("métier", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Stream.concat(Stream.of("aucun"), emero.Jobs.NAMES.keySet().stream()), b))
                        .executes(c -> guard(c, () -> setReq(c, 0L)))
                        .then(Commands.argument("niveau", LongArgumentType.longArg(0L)).executes(c -> guard(c, () -> setReq(c, LongArgumentType.getLong(c, "niveau")))))
                  )
            )
      );
      a.then(
         Commands.literal("faillite")
            .then(
               Commands.literal("joueur")
                  .then(playerArg().executes(c -> guard(c, () -> {
                     UUID to = target(c);
                     emero.Bankruptcy.declare(Service.eco, to, System.currentTimeMillis(), false, true);
                     Service.save();
                     EmeroMod.LOGGER.info("[ADMIN] {} a mis {} en faillite", c.getSource().getTextName(), to);
                     out(c, "Faillite imposée : dettes effacées, interdit bancaire temporaire.");
                  })))
            )
            .then(
               Commands.literal("gracier")
                  .then(playerArg().executes(c -> guard(c, () -> {
                     out(c, emero.Bankruptcy.pardon(Service.eco, target(c), System.currentTimeMillis()) ? "Interdit bancaire levé." : "Ce joueur n'est pas en faillite.");
                     Service.save();
                  })))
            )
            .then(
               Commands.literal("banque")
                  .then(
                     Commands.argument("état", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(List.of("auto", "stable", "tension", "crise"), b))
                        .executes(c -> guard(c, () -> {
                           String v = StringArgumentType.getString(c, "état");
                           Service.eco.bankOverride = switch (v) {
                              case "stable" -> 0;
                              case "tension" -> 1;
                              case "crise" -> 2;
                              default -> -1;
                           };
                           emero.Bankruptcy.updateState(Service.eco);
                           Service.save();
                           out(c, "État de la banque : " + (Service.eco.bankOverride < 0 ? "automatique" : v) + ".");
                        }))
                  )
            )
      );
      a.then(
         Commands.literal("motdepasse")
            .then(
               Commands.literal("reset")
                  .then(playerArg().executes(c -> guard(c, () -> {
                     UUID to = target(c);
                     Service.eco.resetPassword(to);
                     Service.SESSIONS.remove(to);
                     Service.save();
                     EmeroMod.LOGGER.info("[ADMIN] mot de passe bancaire réinitialisé pour {}", to);
                     out(c, "Mot de passe réinitialisé : le joueur doit en créer un au terminal.");
                  })))
            )
      );
      a.then(
         Commands.literal("config")
            .executes(c -> guard(c, () -> {
               for (String k : ConfigIO.keys()) {
                  try {
                     out(c, k + " = " + emero.Config.class.getField(k).get(Service.eco.cfg));
                  } catch (ReflectiveOperationException ex) {
                  }
               }
            }))
            .then(
               Commands.argument("clé", StringArgumentType.word())
                  .suggests((c, b) -> SharedSuggestionProvider.suggest(ConfigIO.keys(), b))
                  .then(Commands.argument("valeur", StringArgumentType.greedyString()).executes(c -> guard(c, () -> {
                     String k = StringArgumentType.getString(c, "clé");
                     String v = StringArgumentType.getString(c, "valeur");

                     try {
                        ConfigIO.set(Service.eco.cfg, k, v);
                        ConfigIO.save(Service.eco.cfg, Service.dir);
                     } catch (IOException | IllegalArgumentException ex) {
                        throw new emero.EmeroException(ex.getMessage());
                     }

                     EmeroMod.LOGGER.info("[ADMIN] {} a défini {}={}", new Object[]{c.getSource().getTextName(), k, v});
                     out(c, k + " = " + v);
                  })))
            )
      );
      return a;
   }

   private static void give(CommandContext<CommandSourceStack> c, String reason) {
      String n = StringArgumentType.getString(c, "joueur");
      long amt = amount(c);
      String why = (reason.isEmpty() ? "don admin" : reason) + " (par " + c.getSource().getTextName() + ")";
      long now = System.currentTimeMillis();
      if (n.equalsIgnoreCase("boutique") || n.equalsIgnoreCase("banque")) {
         Service.eco.adminIssue(null, amt, why, now, n.equalsIgnoreCase("banque"));
      } else {
         Service.eco.adminIssue(target(c), amt, why, now);
      }

      Service.save();
      EmeroMod.LOGGER.info("[ADMIN] émission {} -> {} : {}", new Object[]{amt, n, why});
      out(c, Service.fmt(amt) + " émis vers " + n + ".");
   }

   private static void setReq(CommandContext<CommandSourceStack> c, long level) {
      String item = StringArgumentType.getString(c, "objet");
      if (!item.contains(":")) {
         item = "minecraft:" + item;
      }

      String job = StringArgumentType.getString(c, "métier");
      if (job.equals("aucun") || level == 0L) {
         Service.eco.itemReq.remove(item);
         out(c, "Prérequis supprimé pour " + item + ".");
      } else if (!emero.Jobs.NAMES.containsKey(job)) {
         throw new emero.EmeroException("Métier inconnu : " + job + ".");
      } else {
         Service.eco.itemReq.put(item, job + ":" + level);
         out(c, item + " : " + emero.Jobs.name(job) + " niveau " + level + " requis.");
      }

      Service.save();
   }

   private static void resetXp(CommandContext<CommandSourceStack> c, String scope) {
      String who = StringArgumentType.getString(c, "joueur");
      List<UUID> targets = new java.util.ArrayList<>();
      if (who.equalsIgnoreCase("all")) {
         targets.addAll(Service.eco.profiles.keySet());
      } else {
         UUID to = Service.eco.findByName(who);
         if (to == null) {
            throw new emero.EmeroException("Joueur inconnu : " + who + " (ou « all »).");
         }

         targets.add(to);
      }

      if (scope.equals("metiers")) {
         scope = "jobs";
      } else if (!scope.equals("global") && !scope.equals("jobs") && !scope.equals("tout")) {
         throw new emero.EmeroException("Portée inconnue : global, metiers ou tout.");
      }

      for (UUID u : targets) {
         emero.Xp.reset(Service.eco, u, scope);
      }

      Service.save();
      EmeroMod.LOGGER.info("[ADMIN] {} a réinitialisé l'XP ({}) de {} joueur(s)", new Object[]{c.getSource().getTextName(), scope, targets.size()});
      out(c, "XP réinitialisé (" + scope + ") pour " + targets.size() + " joueur(s). Les primes déjà versées ne sont pas reprises.");
   }

   private static ServerPlayer player(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      return c.getSource().getPlayerOrException();
   }

   static void out(CommandContext<CommandSourceStack> c, String s) {
      c.getSource().sendSuccess(() -> Component.literal(s), false);
   }

   private static int gui(CommandContext<CommandSourceStack> c, int tab) {
      return guard(c, () -> {
         if (Service.eco == null) {
            throw new emero.EmeroException("Économie non chargée.");
         }

         Net.open(player(c), tab);
      });
   }

   static int guard(CommandContext<CommandSourceStack> c, Cmds.Body b) {
      if (Service.eco == null) {
         c.getSource().sendFailure(Component.literal("L'économie n'est pas encore chargée."));
         return 0;
      }

      try {
         b.run();
         return 1;
      } catch (emero.EmeroException e) {
         c.getSource().sendFailure(Component.literal(e.getMessage()));
      } catch (ArithmeticException e) {
         c.getSource().sendFailure(Component.literal("Montant trop élevé."));
      } catch (Exception e) {
         c.getSource().sendFailure(Component.literal("Erreur : " + e.getMessage()));
      }

      return 0;
   }

   interface Body {
      void run() throws Exception;
   }
}
