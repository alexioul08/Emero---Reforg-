package fr.emero.mod;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;

/** Cosmétique physique : clic droit pour le porter (ou le retirer). Détenir l'objet suffit à débloquer le cosmétique. */
public final class CosmeticItem extends Item {
   private final String cosId;

   public CosmeticItem(Item.Properties p, String cosId) {
      super(p);
      this.cosId = cosId;
   }

   @Override
   public InteractionResult use(Level level, Player player, InteractionHand hand) {
      if (!level.isClientSide() && player instanceof ServerPlayer sp) {
         ReforgedBridge.useToken(sp, this.cosId);
      }
      return InteractionResult.SUCCESS;
   }
}
