package fr.emero.mod;

import emero.Money;
import emero.Reforged;
import emero.ReforgedActions;
import emero.ReforgedView;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.WeekFields;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import emero.Cosmetics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Raccordement serveur entre Minecraft et le moteur Reforgé : suivi des activités, rotation des quêtes
 * (avec expiration et nettoyage), rotation de saison, notifications et requêtes de l'interface.
 * Le serveur reste l'unique autorité : le client ne fait que demander, tout est revalidé par {@link ReforgedActions}.
 */
final class ReforgedBridge {
   private static final ZoneId ZONE = ZoneId.systemDefault();
   private static final Set<String> ACTIVE_ROTATION = new HashSet<>();
   private static final List<Template> DAILY = List.of(
      new Template("mine", "Veines prometteuses", Reforged.Activity.MINE, "minecraft:coal_ore", 12, 45, 25),
      new Template("craft", "Atelier actif", Reforged.Activity.CRAFT, "*", 8, 50, 25),
      new Template("kill", "Chasse aux monstres", Reforged.Activity.KILL, "*", 8, 55, 30),
      new Template("farm", "Récolte du jour", Reforged.Activity.FARM, "*", 12, 40, 20),
      new Template("fish", "Au fil de l'eau", Reforged.Activity.FISH, "*", 5, 45, 25),
      new Template("explore", "Curiosité naturelle", Reforged.Activity.EXPLORE, "*", 1, 50, 30)
   );
   private static final List<Template> WEEKLY = List.of(
      new Template("mine", "Grand chantier minier", Reforged.Activity.MINE, "*", 128, 180, 120),
      new Template("craft", "Production hebdomadaire", Reforged.Activity.CRAFT, "*", 64, 170, 110),
      new Template("kill", "Nettoyage de zone", Reforged.Activity.KILL, "*", 50, 190, 130),
      new Template("farm", "Réserves agricoles", Reforged.Activity.FARM, "*", 96, 160, 100),
      new Template("fish", "Pêcheur confirmé", Reforged.Activity.FISH, "*", 32, 160, 100)
   );

   private record Template(String key, String title, Reforged.Activity activity, String target,
                           long required, long emeralds, long xp) { }

   private ReforgedBridge() { }

   // ───────────────────────── Rotation ─────────────────────────
   static void initialize(long now) {
      rotate(now);
   }

   /** Appelé chaque minute : rotation quotidienne/hebdomadaire, élagage et changement de saison. */
   static void tick(MinecraftServer server, long now) {
      if (Service.reforged == null) return;
      String before = Service.reforged.season().id();
      rotate(now);
      Reforged.Season s = Service.reforged.season();
      if (!s.id().equals(before)) {
         server.getPlayerList().broadcastSystemMessage(Component.literal("§6[Émero] Nouvelle saison : §f" + s.name()
            + "§6 ! Le Pass repart de zéro, vos cosmétiques sont conservés. Ouvrez le hub (touche K)."), false);
         Service.save();
      }
   }

   private static void rotate(long now) {
      Reforged r = Service.reforged;
      if (r == null) return;
      r.seedDefaults();
      r.rollover(now);
      LocalDate today = Instant.ofEpochMilli(now).atZone(ZONE).toLocalDate();
      long dayEnd = today.plusDays(1).atStartOfDay(ZONE).toInstant().toEpochMilli();
      ACTIVE_ROTATION.clear();
      int offset = Math.floorMod(today.toEpochDay(), DAILY.size());
      for (int i = 0; i < 3; i++) {
         Template t = DAILY.get((offset + i) % DAILY.size());
         String id = "daily-" + today + "-" + t.key();
         ACTIVE_ROTATION.add(id);
         add(r, id, t, Reforged.Category.DAILY, dayEnd);
      }

      WeekFields wf = WeekFields.of(Locale.ROOT);
      int week = today.get(wf.weekOfWeekBasedYear());
      int year = today.get(wf.weekBasedYear());
      long weekEnd = today.plusWeeks(1).with(wf.dayOfWeek(), 1).atStartOfDay(ZONE).toInstant().toEpochMilli();
      int weeklyOffset = Math.floorMod(year * 53 + week, WEEKLY.size());
      for (int i = 0; i < 3; i++) {
         Template t = WEEKLY.get((weeklyOffset + i) % WEEKLY.size());
         String id = "weekly-" + year + "-" + week + "-" + t.key();
         ACTIVE_ROTATION.add(id);
         add(r, id, t, Reforged.Category.WEEKLY, weekEnd);
      }
      r.pruneRotation(ACTIVE_ROTATION);
   }

   private static void add(Reforged r, String id, Template t, Reforged.Category category, long expiresAt) {
      if (r.quest(id) != null) return;
      r.addQuest(new Reforged.Quest(id, t.title(), category, t.activity(), t.target(), t.required(), t.emeralds(), t.xp(), false,
         null, null, expiresAt, ""));
   }

   // ───────────────────────── Activités ─────────────────────────
   static void record(ServerPlayer player, Reforged.Activity activity, String target, long amount) {
      if (Service.reforged == null || player.isCreative() || player.isSpectator() || amount <= 0) return;
      long now = System.currentTimeMillis();
      List<Reforged.Quest> completed = Service.reforged.record(player.getUUID(), activity, target, amount, now, ACTIVE_ROTATION);
      for (Reforged.Quest q : completed) {
         player.sendSystemMessage(Component.literal("§a[Émero] Objectif terminé : §f" + q.title() + "§a. Récompense à récupérer dans le journal des quêtes (touche K, ou J pour les quêtes, V pour le casier)."));
         send(player, false, ReforgedView.note("QUEST", q.title(), "+" + Money.number(q.emeraldReward()) + " Ɇ · +" + q.seasonXp() + " XP saison"));
         player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1.2F);
      }
   }

   /**
    * Auras de particules : appelé toutes les 4 ticks. Le serveur envoie les particules, donc tous les joueurs
    * proches les voient. Seuls les cosmétiques possédés ET équipés (validés par le serveur) sont rendus.
    */
   static void auraTick(MinecraftServer server) {
      if (Service.reforged == null) return;
      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (p.isSpectator() || !(p.level() instanceof ServerLevel level)) continue;
         String aura = Service.reforged.locker.equipped(p.getUUID(), Cosmetics.Slot.AURA);
         if (aura.isEmpty()) continue;
         double x = p.getX(), y = p.getY(), z = p.getZ();
         switch (aura) {
            case "cos:aura-ember" -> {
               level.sendParticles(ParticleTypes.FLAME, x, y + 0.15, z, 2, 0.35, 0.05, 0.35, 0.01);
               level.sendParticles(ParticleTypes.SMALL_FLAME, x, y + 1.0, z, 1, 0.4, 0.5, 0.4, 0.005);
            }
            case "cos:aura-frost" -> level.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 1.0, z, 3, 0.45, 0.7, 0.45, 0.01);
            case "cos:aura-royal" -> {
               level.sendParticles(ParticleTypes.END_ROD, x, y + 1.0, z, 2, 0.4, 0.8, 0.4, 0.01);
               level.sendParticles(ParticleTypes.ENCHANT, x, y + 1.3, z, 2, 0.5, 0.6, 0.5, 0.2);
            }
            default -> { }
         }
      }
   }

   private static String lastCosmetics = "";

   /** Pièces de l'armure d'Émero réellement portées par le joueur (liste d'identifiants de cosmétiques, séparés par des virgules). */
   private static String wornArmor(ServerPlayer q) {
      StringBuilder sb = new StringBuilder();
      if (q.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).getItem() == EmeroItems.HELMET.get()) sb.append("cos:armor-helm,");
      if (q.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem() == EmeroItems.CHESTPLATE.get()) sb.append("cos:armor-chest,");
      if (q.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS).getItem() == EmeroItems.LEGGINGS.get()) sb.append("cos:armor-legs,");
      if (q.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).getItem() == EmeroItems.BOOTS.get()) sb.append("cos:armor-boots,");
      return sb.length() == 0 ? "" : sb.substring(0, sb.length() - 1);
   }

   /** Envoie à tous les joueurs ce que chacun porte, pour que tout le monde voie les cosmétiques 3D des autres (n'envoie que s'il y a un changement, sauf si {@code force}). */
   static void broadcastCosmetics(net.minecraft.server.MinecraftServer server, boolean force) {
      if (Service.reforged == null || server == null) return;
      StringBuilder sb = new StringBuilder();
      for (ServerPlayer q : server.getPlayerList().getPlayers()) {
         for (java.util.Map.Entry<Cosmetics.Slot, String> e : Service.reforged.locker.equippedAll(q.getUUID()).entrySet()) {
            if (e.getKey() == Cosmetics.Slot.ARMOR) continue; // l'armure vient de l'équipement réel
            sb.append(q.getUUID()).append('\t').append(e.getKey().name()).append('\t').append(e.getValue()).append('\n');
         }
         String armor = wornArmor(q);
         if (!armor.isEmpty()) sb.append(q.getUUID()).append("\tARMOR\t").append(armor).append('\n');
      }
      String s = sb.toString();
      if (!force && s.equals(lastCosmetics)) return;
      lastCosmetics = s;
      PacketDistributor.sendToAllPlayers(new Net.Cosmetics(s), new CustomPacketPayload[0]);
   }

   static void broadcastCosmetics(net.minecraft.server.MinecraftServer server) {
      broadcastCosmetics(server, true);
   }

   private static final java.util.Set<java.util.UUID> PIN_SENT = java.util.concurrent.ConcurrentHashMap.newKeySet();

   /** Envoie au joueur la progression de ses quêtes épinglées (et retire celles déjà récupérées). */
   static void sendPins(ServerPlayer p) {
      if (Service.reforged == null) return;
      Reforged r = Service.reforged;
      Reforged.PlayerProgress pp = r.player(p.getUUID());
      StringBuilder sb = new StringBuilder();
      for (String id : r.locker.pins(p.getUUID())) {
         Reforged.Quest q = r.quest(id);
         if (q == null || pp.claimed.contains(id)) {
            r.locker.unpin(p.getUUID(), id);
            continue;
         }
         long prog = q.category() == Reforged.Category.COMMUNITY ? r.communityProgress(id) : pp.progress.getOrDefault(id, 0L);
         sb.append(id).append('\t').append(q.title().replace('\t', ' ').replace('\n', ' ')).append('\t').append(prog).append('\t').append(q.required()).append('\t')
            .append(pp.completed.contains(id) ? "COMPLETED" : "ACTIVE").append('\n');
      }
      boolean any = sb.length() > 0;
      if (!any && !PIN_SENT.remove(p.getUUID())) return;
      if (any) PIN_SENT.add(p.getUUID());
      PacketDistributor.sendToPlayer(p, new Net.Pins(sb.toString()), new CustomPacketPayload[0]);
   }

   static void pinsTick(net.minecraft.server.MinecraftServer server) {
      if (Service.reforged == null || server == null) return;
      for (ServerPlayer q : server.getPlayerList().getPlayers()) sendPins(q);
   }

   static void onLogin(ServerPlayer p) {
      if (Service.reforged == null) return;
      PIN_SENT.add(p.getUUID());
      sendPins(p);
      broadcastCosmetics(p.level().getServer());
      deliver(p);
      int q = Service.reforged.unclaimedQuests(p.getUUID());
      int t = Service.reforged.unclaimedTiers(p.getUUID());
      if (q + t > 0) {
         p.sendSystemMessage(Component.literal("§6[Émero] Récompenses en attente : §f" + q + " quête(s), " + t + " palier(s) du Pass §6— touche K."));
      }
   }

   /**
    * Remet les objets vanilla gagnés dans le Pass. Les objets sont sauvegardés « en attente » avant la remise
    * (voir handleRequest), et ceux dont l'identifiant est inconnu sont remis en attente plutôt que perdus.
    */
   static void deliver(ServerPlayer p) {
      if (Service.reforged == null) return;
      java.util.List<Cosmetics.Grant> grants;
      synchronized (Service.class) {
         grants = Service.reforged.locker.drain(p.getUUID());
      }
      if (grants.isEmpty()) return;
      for (Cosmetics.Grant g : grants) {
         boolean ok = false;
         try {
            Identifier id = Identifier.parse(g.itemId());
            if (BuiltInRegistries.ITEM.containsKey(id)) {
               Inv.give(p, BuiltInRegistries.ITEM.getValue(id), g.count());
               ok = true;
               p.sendSystemMessage(Component.literal("§a[Émero] Récompense du Pass : §f" + g.count() + " × " + g.itemId().replace("minecraft:", "").replace('_', ' ')));
            }
         } catch (RuntimeException ignored) {
            // identifiant invalide : l'objet est remis en attente ci-dessous
         }
         if (!ok) {
            synchronized (Service.class) {
               Service.reforged.locker.restore(p.getUUID(), g);
            }
         }
      }
      synchronized (Service.class) {
         Service.save();
      }
   }

   // ───────────────────────── Interface ─────────────────────────
   private static void send(ServerPlayer p, boolean open, String data) {
      PacketDistributor.sendToPlayer(p, new Net.Reforge(open, data), new CustomPacketPayload[0]);
   }

   static void openHub(ServerPlayer p, int tab) {
      if (Service.reforged == null || Service.eco == null) return;
      deliver(p);
      send(p, true, ReforgedView.open(tab) + snapshot(p, ""));
   }

   private static String snapshot(ServerPlayer p, String msg) {
      return ReforgedView.build(Service.reforged, Service.eco, p.getUUID(), System.currentTimeMillis(), msg, Service.isAdmin(p), ACTIVE_ROTATION);
   }

   /** Requête de l'interface (champs : action, s, a, b, …). Ne fait confiance à rien venant du client. */
   private static final java.util.Map<java.util.UUID, Long> EMOTE_CD = new java.util.concurrent.ConcurrentHashMap<>();

   /** Joue l'emote équipée : visible par tous, avec quelques particules. Pause de 3 s entre deux emotes. */
   static void emote(ServerPlayer p, String wanted) {
      if (Service.reforged == null) return;
      if (wanted.equals("stop")) {
         PacketDistributor.sendToAllPlayers(new Net.Emote(p.getUUID().toString(), ""), new CustomPacketPayload[0]);
         return;
      }
      long now = System.currentTimeMillis();
      Long last = EMOTE_CD.get(p.getUUID());
      if (last != null && now - last < 2000L) return;
      String id = wanted;
      if (id.isEmpty()) id = Service.reforged.locker.equipped(p.getUUID(), Cosmetics.Slot.EMOTE);
      if (id == null) {
         p.sendSystemMessage(Component.literal("§6[Émero] Aucune emote équipée — touche G pour en choisir une."));
         return;
      }
      Cosmetics.Item it = Cosmetics.byId(id);
      if (it == null || it.slot() != Cosmetics.Slot.EMOTE) return;
      if (!Service.reforged.owns(p.getUUID(), id)) {
         p.sendSystemMessage(Component.literal("§6[Émero] Emote « " + it.name() + " » non débloquée : niveau " + it.level() + " du Pass."));
         return;
      }
      EMOTE_CD.put(p.getUUID(), now);
      PacketDistributor.sendToAllPlayers(new Net.Emote(p.getUUID().toString(), id), new CustomPacketPayload[0]);
      if (p.level() instanceof net.minecraft.server.level.ServerLevel level) {
         var type = switch (id) {
            case "cos:emote-cheer" -> ParticleTypes.FIREWORK;
            case "cos:emote-dance" -> ParticleTypes.NOTE;
            default -> ParticleTypes.HAPPY_VILLAGER;
         };
         level.sendParticles(type, p.getX(), p.getY() + 2.2, p.getZ(), 14, 0.5, 0.4, 0.5, 0.05);
      }
   }

   /** Clic droit sur un cosmétique physique : le débloque si besoin, puis le porte ou le retire. */
   static void useToken(ServerPlayer p, String cosId) {
      Reforged r = Service.reforged;
      Cosmetics.Item it = Cosmetics.byId(cosId);
      if (r == null || it == null) return;
      java.util.UUID u = p.getUUID();
      r.grantCosmetic(u, cosId);
      String cur = r.locker.equipped(u, it.slot());
      boolean on = java.util.Arrays.asList(cur.split(",")).contains(cosId);
      if (on) {
         r.unequipSlot(u, it.slot().name());
         p.sendSystemMessage(Component.literal("§6[Émero] " + it.name() + " retiré."));
      } else {
         r.equipCosmetic(u, cosId);
         p.sendSystemMessage(Component.literal("§a[Émero] " + it.name() + " porté §7(clic droit à nouveau pour le retirer)."));
         if (it.slot() == Cosmetics.Slot.EMOTE) emote(p, cosId);
      }
      broadcastCosmetics(p.level().getServer());
   }

   static void handleRequest(ServerPlayer p, String[] r) {
      if (r[0].equals("rf_emote")) {
         emote(p, r[1]);
         return;
      }
      if (Service.reforged == null || Service.eco == null) return;
      long now = System.currentTimeMillis();
      String action = r[0];
      boolean open = action.equals("rf_open");
      ReforgedActions.Outcome o;
      synchronized (Service.class) {
         o = ReforgedActions.handle(Service.reforged, Service.eco, p.getUUID(), p.getName().getString(), Service.isAdmin(p),
            action, r[1], Service.num(r[2]), Service.num(r[3]), now);
         if (!o.error() && !open && !action.equals("rf_refresh")) {
            if (action.equals("rf_a_season")) rotate(now);
            Service.save();
         }
      }

      if (!o.error() && !open) deliver(p);
      if (action.equals("rf_pin")) sendPins(p);
      if (action.startsWith("rf_equip") || action.startsWith("rf_unequip")) broadcastCosmetics(p.level().getServer());
      StringBuilder data = new StringBuilder();
      if (open) data.append(ReforgedView.open((int) Math.max(0, Math.min(6, Service.num(r[1])))));
      if (!o.error()) {
         if (!o.celebrate().isEmpty()) data.append(ReforgedView.celebrate(o.celebrate(), o.emeralds(), o.newLevel()));
         if (o.emeralds() > 0) data.append(ReforgedView.note("EMERALDS", "+" + Money.number(o.emeralds()) + " Ɇ", "Versés sur votre compte"));
         if (o.levelUp()) {
            int tiers = Service.reforged.unclaimedTiers(p.getUUID());
            data.append(ReforgedView.note("LEVEL", "Niveau de saison " + o.newLevel(), tiers > 0 ? tiers + " palier(s) à récupérer" : "Continuez comme ça"));
            p.sendSystemMessage(Component.literal("§6[Émero] Niveau de saison " + o.newLevel() + " atteint !"));
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.0F);
         }
      }
      data.append(snapshot(p, o.message()));
      send(p, open, data.toString());
   }

   // ───────────────────────── Commandes texte (conservées) ─────────────────────────
   static void list(ServerPlayer player) {
      if (Service.reforged == null) return;
      Reforged.PlayerProgress progress = Service.reforged.player(player.getUUID());
      Reforged.Season season = Service.reforged.season();
      player.sendSystemMessage(Component.literal("§6Émero — " + season.name() + " · Pass gratuit"));
      player.sendSystemMessage(Component.literal("Niveau " + progress.level(season.xpPerLevel(), season.levels()) + "/" + season.levels()
         + " · " + progress.seasonXp + " XP saisonniers"));
      for (Reforged.Quest q : Service.reforged.quests()) {
         boolean pending = progress.completed.contains(q.id()) && !progress.claimed.contains(q.id());
         if (q.category() == Reforged.Category.DAILY || q.category() == Reforged.Category.WEEKLY) {
            if (!ACTIVE_ROTATION.contains(q.id()) && !pending) continue;
         }
         long value = q.category() == Reforged.Category.COMMUNITY ? Service.reforged.communityProgress(q.id()) : progress.progress.getOrDefault(q.id(), 0L);
         String state = progress.claimed.contains(q.id()) ? "§7Récupérée" : pending ? "§aÀ récupérer" : "§eEn cours";
         player.sendSystemMessage(Component.literal(state + " §f" + q.title() + " §7(" + value + "/" + q.required() + ") §6· " + Money.number(q.emeraldReward()) + " Ɇ §8[" + q.id() + "]"));
      }
      player.sendSystemMessage(Component.literal("§7Commande : /emero quetes recuperer <identifiant> · ou touche K pour l'interface."));
   }

   static boolean claim(ServerPlayer player, String questId) {
      if (Service.reforged == null || Service.eco == null) return false;
      Reforged.ClaimResult c;
      synchronized (Service.class) {
         c = Service.reforged.claimQuest(player.getUUID(), questId, System.currentTimeMillis(), Service.eco);
         if (c.ok()) Service.save();
      }
      if (c.ok()) player.sendSystemMessage(Component.literal("§a[Émero] Récompense récupérée : " + questId));
      return c.ok();
   }
}
