package fr.emero.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Retour visuel de la progression : à chaque gain d'XP, envoie au client les données du HUD animé
 * (voir {@link EmeroHud}) ; les montées de niveau ajoutent un message de chat et un son.
 */
final class XpHud {
   private XpHud() {
   }

   static void feedback(ServerPlayer p, emero.Xp.Gain g) {
      if (g == null || g.centi <= 0L && g.levelsGained == 0 && g.jobCenti <= 0L) {
         return;
      }

      emero.Economy e = Service.eco;
      long[] in = emero.Xp.info(e, p.getUUID());
      long[] ji = g.job == null ? new long[6] : emero.Jobs.info(e, p.getUUID(), g.job);
      String unlocks = "";
      if (g.job != null && g.jobLevelsGained > 0) {
         List<String> names = new ArrayList<>();
         synchronized (e) {
            for (java.util.Map.Entry<String, String> r : e.itemReq.entrySet()) {
               String[] sp = r.getValue().split(":");
               emero.Item it = e.items.get(r.getKey());
               if (it != null && sp.length == 2 && sp[0].equals(g.job)) {
                  long need = emero.Jobs.Snapl(sp[1]);
                  if (need <= g.jobLevel && need > g.jobLevel - g.jobLevelsGained) {
                     names.add(it.name);
                  }
               }
            }
         }

         unlocks = String.join(", ", names);
      }

      String data = String.join("\t", "G", g.centi + "", g.job == null ? "" : g.job, g.job == null ? "" : emero.Jobs.name(g.job), g.jobCenti + "", in[0] + "", in[1] + "",
         in[2] + "", in[3] + "", in[4] + "", g.levelsGained + "", g.reward + "", g.jobLevel + "", g.jobLevelsGained + "", g.jobReward + "", ji[1] + "", ji[2] + "", ji[3] + "",
         ji[4] + "", unlocks.replace('\t', ' '));
      PacketDistributor.sendToPlayer(p, new Net.Hud(data), new CustomPacketPayload[0]);
      if (g.levelsGained > 0) {
         p.sendSystemMessage(Component.literal("[Émero] Niveau " + g.level + " atteint" + (g.reward > 0L ? " : +" + Service.fmt(g.reward) + " versés sur votre compte." : ".")));
         p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.0F);
      } else if (g.jobLevelsGained > 0) {
         p.sendSystemMessage(Component.literal("[Émero] " + emero.Jobs.name(g.job) + " niveau " + g.jobLevel + (g.jobReward > 0L ? " : +" + Service.fmt(g.jobReward) + "." : ".")
            + (unlocks.isEmpty() ? "" : " Débloqué : " + unlocks)));
         p.level().playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9F, 1.4F);
      }
   }

   static void tick(long now) {
   }

   static void forget(ServerPlayer p) {
   }

   static void clear() {
   }
}
