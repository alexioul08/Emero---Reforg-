package fr.emero.mod;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;

/** Amulette : tant qu'elle est dans la barre d'objets ou la main secondaire, son porteur reçoit l'effet. */
public final class AmuletItem extends Item {
   final Holder<MobEffect> effect;
   final int amplifier;

   public AmuletItem(Item.Properties p, Holder<MobEffect> effect, int amplifier) {
      super(p);
      this.effect = effect;
      this.amplifier = amplifier;
   }
}
