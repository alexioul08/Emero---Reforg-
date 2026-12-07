package fr.emero.mod;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract;

final class Villagers {
   private Villagers() {
   }

   static void guard(EntityInteract e, ServerPlayer p) {
      if (Service.eco != null && e.getTarget() instanceof AbstractVillager v) {
         String mode = Service.eco.cfg.villagerMode.trim().toUpperCase();
         if (!mode.equals("ALLOW")) {
            if (mode.equals("BLOCK_ALL")) {
               e.setCanceled(true);
               p.sendOverlayMessage(Component.literal("Le commerce avec les villageois est désactivé sur ce serveur."));
            } else {
               Set<String> blocked = Arrays.stream(Service.eco.cfg.blockedVillagerResults.split(","))
                  .map(String::trim)
                  .filter(s -> !s.isEmpty())
                  .collect(Collectors.toSet());

               for (MerchantOffer o : v.getOffers()) {
                  String id = BuiltInRegistries.ITEM.getKey(o.getResult().getItem()).toString();
                  if (blocked.contains(id)) {
                     o.setToOutOfStock();
                  }
               }
            }
         }
      }
   }
}
