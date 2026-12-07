package fr.emero.mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/** Applique les règles des chunks privés. */
final class Guard {
   private static final Map<UUID, Long> LAST_MSG = new HashMap<>();
   private static final Map<UUID, long[]> ADMIN = new HashMap<>();

   private Guard() {
   }

   private static boolean bypass(ServerPlayer p) {
      if (Service.eco.cfg.landAdminBypass != 1L) {
         return false;
      }

      long now = System.currentTimeMillis();
      long[] c = ADMIN.get(p.getUUID());
      if (c == null || c[1] < now) {
         c = new long[]{Service.isAdmin(p) ? 1L : 0L, now + 5000L};
         ADMIN.put(p.getUUID(), c);
      }

      return c[0] == 1L;
   }

   /** Vrai si l'action est refusée (et prévient le joueur). */
   static boolean deny(Player pl, Level level, BlockPos pos, int flag) {
      if (Service.eco == null || level.isClientSide() || !(pl instanceof ServerPlayer p) || Service.eco.claims.isEmpty()) {
         return false;
      }

      if (bypass(p)) {
         return false;
      }

      int cx = pos.getX() >> 4;
      int cz = pos.getZ() >> 4;
      String dim = Keys.dim(level);
      if (emero.Land.allowed(Service.eco, p.getUUID(), dim, cx, cz, flag)) {
         return false;
      }

      emero.Claim cl = emero.Land.at(Service.eco, dim, cx, cz);
      long now = System.currentTimeMillis();
      Long last = LAST_MSG.get(p.getUUID());
      if (last == null || now - last > 1500L) {
         LAST_MSG.put(p.getUUID(), now);
         p.sendOverlayMessage(Component.literal("Terrain privé de " + (cl == null ? "?" : Service.eco.nameOf(cl.owner)) + " : action non autorisée."));
      }

      return true;
   }

   static void onBreak(BreakBlockEvent e) {
      if (e.getLevel() instanceof Level lv && deny(e.getPlayer(), lv, e.getPos(), emero.Claim.BREAK)) {
         e.setCanceled(true);
      }
   }

   static void onPlace(BlockEvent.EntityPlaceEvent e) {
      Actions.onPlace(e);
      if (e.getEntity() instanceof Player pl && e.getLevel() instanceof Level lv && deny(pl, lv, e.getPos(), emero.Claim.BUILD)) {
         e.setCanceled(true);
      }
   }

   static void onRightClick(PlayerInteractEvent.RightClickBlock e) {
      Level lv = e.getLevel();
      if (lv.isClientSide() || Service.eco == null) {
         return;
      }

      BlockPos pos = e.getPos();
      if (EmeroBlocks.isTerminal(lv.getBlockState(pos).getBlock())) {
         return;
      }

      boolean bad;
      if (lv.getBlockEntity(pos) instanceof Container) {
         bad = deny(e.getEntity(), lv, pos, emero.Claim.CONTAINERS);
      } else if (e.getItemStack().getItem() instanceof BlockItem || e.getItemStack().getItem() instanceof BucketItem) {
         bad = deny(e.getEntity(), lv, pos.relative(e.getHitVec().getDirection()), emero.Claim.BUILD);
      } else {
         bad = deny(e.getEntity(), lv, pos, emero.Claim.INTERACT);
      }

      if (bad) {
         e.setCanceled(true);
      }
   }

   static boolean entityDenied(Player p, Entity target) {
      return !(target instanceof Player) && deny(p, target.level(), target.blockPosition(), emero.Claim.ENTITIES);
   }

   static void onAttack(AttackEntityEvent e) {
      if (entityDenied(e.getEntity(), e.getTarget())) {
         e.setCanceled(true);
      }
   }

   static void onEntityInteract(PlayerInteractEvent.EntityInteract e) {
      if (entityDenied(e.getEntity(), e.getTarget())) {
         e.setCanceled(true);
      }
   }

   static void onExplosion(ExplosionEvent.Detonate e) {
      if (Service.eco == null || e.getLevel().isClientSide() || Service.eco.claims.isEmpty()) {
         return;
      }

      String dim = Keys.dim(e.getLevel());
      e.getAffectedBlocks().removeIf(pos -> {
         emero.Claim c = emero.Land.at(Service.eco, dim, pos.getX() >> 4, pos.getZ() >> 4);
         return c != null && !c.explosions;
      });
   }

   static void forget(UUID id) {
      LAST_MSG.remove(id);
      ADMIN.remove(id);
   }
}
