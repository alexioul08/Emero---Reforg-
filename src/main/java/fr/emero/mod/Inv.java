package fr.emero.mod;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

final class Inv {
   private static final int SLOTS = 36;

   private Inv() {
   }

   static net.minecraft.world.item.Item item(String id) {
      try {
         Identifier i = Identifier.parse(id);
         return BuiltInRegistries.ITEM.containsKey(i) ? (net.minecraft.world.item.Item)BuiltInRegistries.ITEM.getValue(i) : null;
      } catch (RuntimeException var2) {
         return null;
      }
   }

   private static boolean match(ItemStack s, net.minecraft.world.item.Item it) {
      return !s.isEmpty() && s.is(it) && s.getComponentsPatch().isEmpty();
   }

   static long count(ServerPlayer p, net.minecraft.world.item.Item it) {
      long n = 0L;
      Inventory inv = p.getInventory();

      for (int i = 0; i < Math.min(36, inv.getContainerSize()); i++) {
         ItemStack s = inv.getItem(i);
         if (match(s, it)) {
            n += s.getCount();
         }
      }

      return n;
   }

   static void remove(ServerPlayer p, net.minecraft.world.item.Item it, long n) {
      Inventory inv = p.getInventory();

      for (int i = 0; i < Math.min(36, inv.getContainerSize()) && n > 0L; i++) {
         ItemStack s = inv.getItem(i);
         if (match(s, it)) {
            int k = (int)Math.min(n, (long)s.getCount());
            s.shrink(k);
            n -= k;
         }
      }
   }

   static void give(ServerPlayer p, net.minecraft.world.item.Item it, long n) {
      int max = new ItemStack(it, 1).getMaxStackSize();

      while (n > 0L) {
         int k = (int)Math.min(n, (long)max);
         ItemStack st = new ItemStack(it, k);
         p.getInventory().add(st);
         if (!st.isEmpty()) {
            p.level().addFreshEntity(new ItemEntity(p.level(), p.getX(), p.getY(), p.getZ(), st));
         }

         n -= k;
      }
   }
}
