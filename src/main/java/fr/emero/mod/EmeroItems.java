package fr.emero.mod;

import emero.Cosmetics;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Objets physiques d'Émero : cosmétiques à porter, amulettes d'effet, armure et outils d'Émero, plus les 4 onglets créatifs. */
public final class EmeroItems {
   public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("emero");
   public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "emero");

   /** Cosmétiques physiques (tous les emplacements sauf l'armure, qui est une vraie armure). */
   public static final Map<String, DeferredItem<CosmeticItem>> TOKENS = new LinkedHashMap<>();

   static final ResourceKey<net.minecraft.world.item.equipment.EquipmentAsset> ARMOR_KEY =
      ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath("emero", "emero"));
   static final ArmorMaterial ARMOR = new ArmorMaterial(
      40,
      Map.of(ArmorType.HELMET, 3, ArmorType.CHESTPLATE, 8, ArmorType.LEGGINGS, 6, ArmorType.BOOTS, 3),
      18, SoundEvents.ARMOR_EQUIP_DIAMOND, 2.0F, 0.05F, ItemTags.REPAIRS_DIAMOND_ARMOR, ARMOR_KEY
   );
   static final ToolMaterial TOOLS = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1900, 8.5F, 3.0F, 18, ItemTags.REPAIRS_DIAMOND_ARMOR);

   public static final DeferredItem<Item> HELMET = ITEMS.registerItem("emero_helmet", Item::new, p -> p.humanoidArmor(ARMOR, ArmorType.HELMET));
   public static final DeferredItem<Item> CHESTPLATE = ITEMS.registerItem("emero_chestplate", Item::new, p -> p.humanoidArmor(ARMOR, ArmorType.CHESTPLATE));
   public static final DeferredItem<Item> LEGGINGS = ITEMS.registerItem("emero_leggings", Item::new, p -> p.humanoidArmor(ARMOR, ArmorType.LEGGINGS));
   public static final DeferredItem<Item> BOOTS = ITEMS.registerItem("emero_boots", Item::new, p -> p.humanoidArmor(ARMOR, ArmorType.BOOTS));
   public static final DeferredItem<Item> PICKAXE = ITEMS.registerItem("emero_pickaxe", Item::new, p -> p.pickaxe(TOOLS, 1.0F, -2.8F));
   public static final DeferredItem<Item> SWORD = ITEMS.registerItem("emero_sword", Item::new, p -> p.sword(TOOLS, 3.0F, -2.4F));
   public static final DeferredItem<Item> AXE = ITEMS.registerItem("emero_axe", Item::new, p -> p.axe(TOOLS, 5.0F, -3.0F));

   public static final DeferredItem<AmuletItem> AMULET_SPEED = ITEMS.registerItem("amulet_speed", p -> new AmuletItem(p, MobEffects.SPEED, 1), p -> p.stacksTo(1));
   public static final DeferredItem<AmuletItem> AMULET_NIGHT = ITEMS.registerItem("amulet_night_vision", p -> new AmuletItem(p, MobEffects.NIGHT_VISION, 0), p -> p.stacksTo(1));
   public static final DeferredItem<AmuletItem> AMULET_HASTE = ITEMS.registerItem("amulet_haste", p -> new AmuletItem(p, MobEffects.HASTE, 1), p -> p.stacksTo(1));

   static {
      for (Cosmetics.Item c : Cosmetics.all()) {
         if (c.slot() == Cosmetics.Slot.ARMOR) continue;
         String id = c.id();
         TOKENS.put(id, ITEMS.registerItem(tokenName(id), p -> new CosmeticItem(p, id), p -> p.stacksTo(1)));
      }
   }

   public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB_COSMETICS = TABS.register("cosmetics", () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
      .title(Component.translatable("itemGroup.emero.cosmetics"))
      .icon(() -> new ItemStack(TOKENS.get("cos:hat-crown").get()))
      .displayItems((params, out) -> {
         for (DeferredItem<CosmeticItem> t : TOKENS.values()) out.accept(t.get());
      }).build());
   public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB_BLOCKS = TABS.register("blocks", () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 1)
      .title(Component.translatable("itemGroup.emero.blocks"))
      .icon(() -> new ItemStack(EmeroBlocks.BRICKS_ITEM.get()))
      .displayItems((params, out) -> {
         out.accept(EmeroBlocks.TERMINAL_ITEM.get());
         out.accept(EmeroBlocks.BRICKS_ITEM.get());
         out.accept(EmeroBlocks.POLISHED_ITEM.get());
         out.accept(EmeroBlocks.LAMP_ITEM.get());
      }).build());
   public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB_EFFECTS = TABS.register("effects", () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 2)
      .title(Component.translatable("itemGroup.emero.effects"))
      .icon(() -> new ItemStack(AMULET_SPEED.get()))
      .displayItems((params, out) -> {
         out.accept(AMULET_SPEED.get());
         out.accept(AMULET_NIGHT.get());
         out.accept(AMULET_HASTE.get());
      }).build());
   public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB_GEAR = TABS.register("gear", () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 3)
      .title(Component.translatable("itemGroup.emero.gear"))
      .icon(() -> new ItemStack(CHESTPLATE.get()))
      .displayItems((params, out) -> {
         out.accept(HELMET.get());
         out.accept(CHESTPLATE.get());
         out.accept(LEGGINGS.get());
         out.accept(BOOTS.get());
         out.accept(PICKAXE.get());
         out.accept(SWORD.get());
         out.accept(AXE.get());
      }).build());

   private EmeroItems() {
   }

   /** « cos:cape-emerald » → « cape_emerald » (nom de l'objet). */
   public static String tokenName(String cosId) {
      return cosId.substring(cosId.indexOf(':') + 1).replace('-', '_');
   }

   static void register(IEventBus bus) {
      ITEMS.register(bus);
      TABS.register(bus);
   }

   /** Effets des amulettes : appelé toutes les 2 secondes pour chaque joueur. */
   static void amuletTick(MinecraftServer server) {
      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         for (int i = 0; i < 9; i++) apply(p, p.getInventory().getItem(i));
         apply(p, p.getOffhandItem());
      }
   }

   private static void apply(ServerPlayer p, ItemStack st) {
      if (st.getItem() instanceof AmuletItem a) p.addEffect(new MobEffectInstance(a.effect, 100, a.amplifier, true, false));
   }
}
