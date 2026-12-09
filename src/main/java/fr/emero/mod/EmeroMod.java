package fr.emero.mod;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

@Mod("emero")
public class EmeroMod {
   public static final String MODID = "emero";
   public static final Logger LOGGER = LogUtils.getLogger();
   private static long ticks;

   public EmeroMod(IEventBus modBus) {
      EmeroBlocks.register(modBus);
      EmeroItems.register(modBus);
      modBus.addListener(Net::register);
      modBus.addListener(EmeroMod::onCreativeTab);
      NeoForge.EVENT_BUS.register(this);
   }

   private static void onCreativeTab(BuildCreativeModeTabContentsEvent e) {
      if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
         e.accept(EmeroBlocks.TERMINAL_ITEM.get());
      }
   }

   @SubscribeEvent
   public void onCommands(RegisterCommandsEvent e) {
      Cmds.register(e.getDispatcher());
   }

   @SubscribeEvent
   public void onStarted(ServerStartedEvent e) {
      ticks = 0L;
      Service.start(e.getServer());
   }

   @SubscribeEvent
   public void onStopping(ServerStoppingEvent e) {
      XpHud.clear();
      if (Service.eco != null) {
         Service.save();
      }
   }

   @SubscribeEvent
   public void onTick(ServerTickEvent.Post e) {
      if (Service.eco == null) {
         return;
      }

      ticks++;
      if (ticks % 20L == 0L) ReforgedBridge.broadcastCosmetics(e.getServer(), ticks % 600L == 0L);
      if (ticks % 40L == 0L) ReforgedBridge.pinsTick(e.getServer());
      if (ticks % 40L == 0L) EmeroItems.amuletTick(e.getServer());
      if (ticks % 4L == 0L) {
         ReforgedBridge.auraTick(e.getServer());
      }
      if (ticks % 1200L == 0L) {
         ReforgedBridge.tick(e.getServer(), System.currentTimeMillis());
      }
      if (ticks % Math.max(20L, Service.eco.cfg.priceIntervalTicks) == 0L) {
         Service.periodic(System.currentTimeMillis());
      }

      if (ticks % 40L == 0L) {
         Service.announceBank(e.getServer());
         Service.announceEvents(e.getServer());
      }

      if (ticks % Math.max(200L, Service.eco.cfg.autosaveTicks) == 0L) {
         Service.save();
      }

      if (ticks % 20L == 0L) {
         XpHud.tick(System.currentTimeMillis());
      }

      if (ticks % 100L == 0L) {
         for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) {
            Actions.explore(p);
            ReforgedBridge.record(p, emero.Reforged.Activity.EXPLORE,
               String.valueOf(p.level().getBiome(p.blockPosition()).unwrapKey().orElse(null)), 1L);
         }
      }
   }

   @SubscribeEvent
   public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
      if (e.getEntity() instanceof ServerPlayer p) {
         Service.onLogin(p);
         ReforgedBridge.onLogin(p);
      }
   }

   @SubscribeEvent
   public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
      if (e.getEntity() instanceof ServerPlayer p) {
         Service.onLogout(p);
         XpHud.forget(p);
         Guard.forget(p.getUUID());
      }
   }

   // ---- protection des chunks ----
   @SubscribeEvent
   public void onBreakBlock(BreakBlockEvent e) {
      Guard.onBreak(e);
   }

   @SubscribeEvent
   public void onPlace(BlockEvent.EntityPlaceEvent e) {
      Guard.onPlace(e);
   }

   @SubscribeEvent
   public void onRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
      Guard.onRightClick(e);
   }

   @SubscribeEvent
   public void onAttack(AttackEntityEvent e) {
      Guard.onAttack(e);
   }

   @SubscribeEvent
   public void onExplosion(ExplosionEvent.Detonate e) {
      Guard.onExplosion(e);
   }

   @SubscribeEvent
   public void onInteract(PlayerInteractEvent.EntityInteract e) {
      Guard.onEntityInteract(e);
      if (!e.isCanceled() && e.getEntity() instanceof ServerPlayer p) {
         Villagers.guard(e, p);
      }
   }

   // ---- XP ----
   @SubscribeEvent
   public void onDrops(BlockDropsEvent e) {
      Actions.onDrops(e);
   }

   @SubscribeEvent
   public void onDeath(LivingDeathEvent e) {
      Actions.onDeath(e);
   }

   @SubscribeEvent
   public void onCraft(PlayerEvent.ItemCraftedEvent e) {
      Actions.onCraft(e);
   }

   @SubscribeEvent
   public void onSmelt(PlayerEvent.ItemSmeltedEvent e) {
      Actions.onSmelt(e);
   }

   @SubscribeEvent
   public void onFish(ItemFishedEvent e) {
      Actions.onFish(e);
   }

   @SubscribeEvent
   public void onTrade(TradeWithVillagerEvent e) {
      Actions.onTrade(e);
   }

   @SubscribeEvent
   public void onBreed(BabyEntitySpawnEvent e) {
      Actions.onBreed(e);
   }

   @SubscribeEvent
   public void onAdvancement(AdvancementEvent.AdvancementEarnEvent e) {
      Actions.onAdvancement(e);
   }

   @SubscribeEvent
   public void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
      Actions.onDimension(e);
   }
}
