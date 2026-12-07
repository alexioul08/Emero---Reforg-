package fr.emero.mod;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Table de difficulté de Minecraft : combien d'XP vaut chaque action.
 *
 * Principe : l'XP suit l'effort et le risque, pas le volume. Casser de la pierre est quasi gratuit, un diamant ou
 * des débris antiques valent beaucoup ; tuer un zombie est modeste, un Wither ou un Warden est énorme ; fabriquer une
 * pioche en fer est facile, une balise est un projet. Les premières fois (biome, dimension, avancement) paient bien.
 * Les gains répétés d'un même type d'action sont atténués par la "chaleur" (cf. emero.Xp).
 */
final class Actions {
   private Actions() {
   }

   // ---- Minage : id de bloc -> XP ----
   static final Map<String, Double> ORES = new HashMap<>();
   static final Map<String, Double> MOBS = new HashMap<>();
   static final Map<String, Double> CRAFT = new HashMap<>();
   static final Map<String, Double> SMELT = new HashMap<>();
   static final Set<String> TREASURE = Set.of(
      "minecraft:enchanted_book", "minecraft:nautilus_shell", "minecraft:saddle", "minecraft:name_tag", "minecraft:bow", "minecraft:fishing_rod"
   );
   static final Set<String> CHALLENGES = Set.of(
      "nether/all_potions", "nether/all_effects", "nether/netherite_armor", "adventure/kill_all_mobs", "adventure/adventuring_time",
      "adventure/hero_of_the_village", "husbandry/bred_all_animals", "husbandry/balanced_diet", "husbandry/complete_catalogue",
      "husbandry/obtain_netherite_hoe", "end/dragon_egg", "end/elytra"
   );

   static {
      ore("coal_ore", 2.0);
      ore("deepslate_coal_ore", 2.2);
      ore("copper_ore", 2.5);
      ore("deepslate_copper_ore", 2.7);
      ore("iron_ore", 4.0);
      ore("deepslate_iron_ore", 4.4);
      ore("lapis_ore", 4.0);
      ore("deepslate_lapis_ore", 4.4);
      ore("redstone_ore", 3.5);
      ore("deepslate_redstone_ore", 3.8);
      ore("gold_ore", 7.0);
      ore("deepslate_gold_ore", 7.5);
      ore("nether_gold_ore", 4.0);
      ore("nether_quartz_ore", 3.5);
      ore("diamond_ore", 22.0);
      ore("deepslate_diamond_ore", 24.0);
      ore("emerald_ore", 18.0);
      ore("deepslate_emerald_ore", 20.0);
      ore("ancient_debris", 80.0);
      ore("gilded_blackstone", 3.0);
      ore("amethyst_cluster", 3.0);

      mob("zombie", 4.0);
      mob("husk", 4.5);
      mob("drowned", 5.0);
      mob("skeleton", 4.5);
      mob("stray", 5.5);
      mob("bogged", 5.5);
      mob("spider", 3.5);
      mob("cave_spider", 4.5);
      mob("creeper", 6.0);
      mob("slime", 2.5);
      mob("silverfish", 2.0);
      mob("enderman", 14.0);
      mob("witch", 12.0);
      mob("phantom", 8.0);
      mob("pillager", 8.0);
      mob("vindicator", 10.0);
      mob("evoker", 30.0);
      mob("ravager", 40.0);
      mob("vex", 3.0);
      mob("guardian", 14.0);
      mob("elder_guardian", 120.0);
      mob("blaze", 14.0);
      mob("ghast", 25.0);
      mob("magma_cube", 5.0);
      mob("wither_skeleton", 22.0);
      mob("piglin", 6.0);
      mob("piglin_brute", 28.0);
      mob("zombified_piglin", 5.0);
      mob("hoglin", 14.0);
      mob("zoglin", 16.0);
      mob("shulker", 18.0);
      mob("endermite", 6.0);
      mob("breeze", 20.0);
      mob("creaking", 15.0);
      mob("warden", 400.0);
      mob("wither", 700.0);
      mob("ender_dragon", 1000.0);

      craft("iron_pickaxe", 6);
      craft("iron_axe", 6);
      craft("iron_sword", 6);
      craft("iron_shovel", 4);
      craft("iron_hoe", 4);
      craft("iron_helmet", 8);
      craft("iron_chestplate", 12);
      craft("iron_leggings", 10);
      craft("iron_boots", 6);
      craft("golden_pickaxe", 5);
      craft("golden_sword", 5);
      craft("diamond_pickaxe", 30);
      craft("diamond_axe", 28);
      craft("diamond_sword", 25);
      craft("diamond_shovel", 15);
      craft("diamond_hoe", 15);
      craft("diamond_helmet", 35);
      craft("diamond_chestplate", 50);
      craft("diamond_leggings", 45);
      craft("diamond_boots", 28);
      craft("netherite_ingot", 70);
      craft("enchanting_table", 20);
      craft("brewing_stand", 12);
      craft("anvil", 14);
      craft("piston", 6);
      craft("sticky_piston", 8);
      craft("observer", 6);
      craft("hopper", 6);
      craft("dispenser", 4);
      craft("dropper", 3);
      craft("tnt", 5);
      craft("ender_chest", 25);
      craft("end_crystal", 45);
      craft("lodestone", 40);
      craft("recovery_compass", 40);
      craft("beacon", 200);
      craft("conduit", 120);
      craft("bucket", 3);
      craft("shield", 4);
      craft("crossbow", 6);
      craft("clock", 6);
      craft("compass", 4);
      craft("spyglass", 8);
      craft("golden_apple", 18);
      craft("ender_eye", 10);
      craft("cake", 4);
      craft("bookshelf", 3);
      craft("furnace", 1);
      craft("blast_furnace", 5);
      craft("smoker", 3);

      smelt("iron_ingot", 0.4);
      smelt("copper_ingot", 0.3);
      smelt("gold_ingot", 0.6);
      smelt("netherite_scrap", 8.0);
      smelt("glass", 0.1);
      smelt("charcoal", 0.1);
      smelt("brick", 0.1);
      smelt("cooked_beef", 0.15);
      smelt("cooked_porkchop", 0.15);
      smelt("cooked_chicken", 0.15);
      smelt("cooked_cod", 0.15);
      smelt("cooked_salmon", 0.15);
   }

   private static void ore(String id, double xp) {
      ORES.put("minecraft:" + id, xp);
   }

   private static void mob(String id, double xp) {
      MOBS.put("minecraft:" + id, xp);
   }

   private static void craft(String id, double xp) {
      CRAFT.put("minecraft:" + id, xp);
   }

   private static void smelt(String id, double xp) {
      SMELT.put("minecraft:" + id, xp);
   }

   // ---- Anti-abus : blocs posés par des joueurs (minerais, bûches) ne rapportent rien quand on les recasse ----
   private static final int PLACED_MAX = 100000;
   private static final Map<Long, Boolean> PLACED = new LinkedHashMap<>() {
      @Override
      protected boolean removeEldestEntry(Map.Entry<Long, Boolean> eldest) {
         return this.size() > PLACED_MAX;
      }
   };

   private static long pkey(Level lv, BlockPos pos) {
      return pos.asLong() * 31L + Keys.dim(lv).hashCode();
   }

   private static String blockId(BlockState st) {
      return BuiltInRegistries.BLOCK.getKey(st.getBlock()).toString();
   }

   static void onPlace(BlockEvent.EntityPlaceEvent e) {
      if (e.getEntity() instanceof ServerPlayer && e.getLevel() instanceof Level lv && !lv.isClientSide()) {
         BlockState st = e.getState();
         if (ORES.containsKey(blockId(st)) || st.is(BlockTags.LOGS)) {
            synchronized (PLACED) {
               PLACED.put(pkey(lv, e.getPos()), Boolean.TRUE);
            }
         }
      }
   }

   private static void give(ServerPlayer p, String key, double xp) {
      if (Service.eco == null || xp <= 0.0 || p.isCreative()) {
         return;
      }

      emero.Xp.Gain g;
      synchronized (Service.eco) {
         g = emero.Xp.award(Service.eco, p.getUUID(), key, xp, System.currentTimeMillis());
      }

      XpHud.feedback(p, g);
   }

   static void onDrops(BlockDropsEvent e) {
      if (!(e.getBreaker() instanceof ServerPlayer p)) {
         return;
      }

      BlockState st = e.getState();
      String id = blockId(st);
      boolean tracked = ORES.containsKey(id) || st.is(BlockTags.LOGS);
      if (tracked) {
         synchronized (PLACED) {
            if (PLACED.remove(pkey(e.getLevel(), e.getPos())) != null) {
               return;
            }
         }
      }

      Double ore = ORES.get(id);
      if (ore != null || id.equals("minecraft:stone") || id.equals("minecraft:deepslate") || id.equals("minecraft:netherrack")) {
         ReforgedBridge.record(p, emero.Reforged.Activity.MINE, id, 1L);
      }
      if (st.is(BlockTags.LOGS) || (st.getBlock() instanceof CropBlock cb && cb.isMaxAge(st))
         || id.equals("minecraft:nether_wart") || id.equals("minecraft:melon") || id.equals("minecraft:pumpkin")) {
         ReforgedBridge.record(p, emero.Reforged.Activity.FARM, id, 1L);
      }
      if (ore != null) {
         // Seuls les véritables drops d'un minerai d'émeraude sont crédités. Le butin
         // respecte Fortune et Silk Touch : un bloc ore Silk Touch ne produit aucun crédit.
         if (id.equals("minecraft:emerald_ore") || id.equals("minecraft:deepslate_emerald_ore")) {
            long mined = 0L;
            for (ItemEntity drop : e.getDrops()) {
               ItemStack stack = drop.getItem();
               if (stack.is(Items.EMERALD)) mined += stack.getCount();
            }
            if (mined > 0L && Service.eco != null) {
               Service.eco.recordMinedEmeralds(p.getUUID(), mined, System.currentTimeMillis());
            }
         }
         give(p, "mine:ore", ore);
      } else if (st.is(BlockTags.LOGS)) {
         give(p, "mine:log", 0.4);
      } else if (st.getBlock() instanceof CropBlock cb && cb.isMaxAge(st)) {
         give(p, "farm", 0.8);
      } else if (id.equals("minecraft:nether_wart") && st.getValue(NetherWartBlock.AGE) >= 3) {
         give(p, "farm", 1.0);
      } else if (id.equals("minecraft:melon") || id.equals("minecraft:pumpkin")) {
         give(p, "farm", 1.2);
      } else if (id.equals("minecraft:stone") || id.equals("minecraft:deepslate") || id.equals("minecraft:netherrack")) {
         give(p, "mine:stone", 0.05);
      }
   }

   static void onDeath(LivingDeathEvent e) {
      LivingEntity v = e.getEntity();
      if (!(e.getSource().getEntity() instanceof ServerPlayer p) || v instanceof Player) {
         return;
      }

      if (v instanceof TamableAnimal t && t.isTame()) {
         return;
      }

      String id = BuiltInRegistries.ENTITY_TYPE.getKey(v.getType()).toString();
      Double xp = MOBS.get(id);
      if (xp == null) {
         xp = v.getType().getCategory() == MobCategory.MONSTER ? 2.0 + v.getMaxHealth() / 4.0 : 0.3;
      }

      give(p, "kill:" + id, xp);
      ReforgedBridge.record(p, emero.Reforged.Activity.KILL, id, 1L);
   }

   static void onCraft(PlayerEvent.ItemCraftedEvent e) {
      if (e.getEntity() instanceof ServerPlayer p) {
         String id = BuiltInRegistries.ITEM.getKey(e.getCrafting().getItem()).toString();
         Double xp = CRAFT.get(id);
         give(p, xp != null ? "craft:" + id : "craft:misc", xp != null ? xp : 0.05);
      ReforgedBridge.record(p, emero.Reforged.Activity.CRAFT, id, Math.max(1, e.getCrafting().getCount()));
      }
   }

   static void onSmelt(PlayerEvent.ItemSmeltedEvent e) {
      if (e.getEntity() instanceof ServerPlayer p) {
         String id = BuiltInRegistries.ITEM.getKey(e.getSmelting().getItem()).toString();
         Double xp = SMELT.get(id);
         int n = Math.max(1, e.getAmountRemoved());
         give(p, xp != null ? "smelt:" + id : "smelt:misc", (xp != null ? xp : 0.05) * n);
      }
   }

   static void onFish(ItemFishedEvent e) {
      if (e.getEntity() instanceof ServerPlayer p) {
         double xp = 2.5;

         for (ItemStack s : e.getDrops()) {
            if (TREASURE.contains(BuiltInRegistries.ITEM.getKey(s.getItem()).toString())) {
               xp = 12.0;
            }
         }

         give(p, "fish", xp);
         for (ItemStack stack : e.getDrops()) {
            ReforgedBridge.record(p, emero.Reforged.Activity.FISH,
               BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount());
         }
      }
   }

   static void onTrade(TradeWithVillagerEvent e) {
      if (e.getEntity() instanceof ServerPlayer p) {
         give(p, "trade", 2.0);
         ReforgedBridge.record(p, emero.Reforged.Activity.TRADE, "*", 1L);
      }
   }

   static void onBreed(BabyEntitySpawnEvent e) {
      if (e.getCausedByPlayer() instanceof ServerPlayer p) {
         give(p, "breed", 2.0);
      }
   }

   static void onAdvancement(AdvancementEvent.AdvancementEarnEvent e) {
      if (!(e.getEntity() instanceof ServerPlayer p)) {
         return;
      }

      String path = e.getAdvancement().id().getPath();
      if (path.startsWith("recipes/") || path.endsWith("/root")) {
         return;
      }

      double xp = CHALLENGES.contains(path)
         ? 90.0
         : (path.startsWith("story/") ? 6.0 : path.startsWith("husbandry/") ? 8.0 : path.startsWith("adventure/") ? 10.0 : path.startsWith("nether/") ? 14.0 : path.startsWith("end/") ? 20.0 : 5.0);
      give(p, "adv:" + path, xp);
   }

   static void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
      if (e.getEntity() instanceof ServerPlayer p && Service.eco != null) {
         String to = String.valueOf(e.getTo());
         int i = to.lastIndexOf(" / ");
         String name = i >= 0 ? to.substring(i + 3, to.length() - 1) : to;
         first(p, "dim:" + name, name.endsWith("the_end") ? 250.0 : name.endsWith("the_nether") ? 120.0 : 60.0);
      }
   }

   /** Exploration : premier passage dans un biome. Appelé périodiquement. */
   static void explore(ServerPlayer p) {
      if (Service.eco != null && !p.isCreative() && !p.isSpectator()) {
         String name = p.level().getBiome(p.blockPosition()).getRegisteredName();
         first(p, "biome:" + name, 12.0);
      }
   }

   private static void first(ServerPlayer p, String mark, double xp) {
      boolean fresh;
      synchronized (Service.eco) {
         fresh = Service.eco.profile(p.getUUID()).discovered.add(mark);
      }

      if (fresh) {
         give(p, "first:" + mark, xp);
      }
   }
}
