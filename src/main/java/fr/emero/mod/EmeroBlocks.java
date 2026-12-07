package fr.emero.mod;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class EmeroBlocks {
   public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("emero");
   public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("emero");
   public static final DeferredBlock<BankTerminalBlock> TERMINAL = BLOCKS.registerBlock(
      "bank_terminal", BankTerminalBlock::new, p -> p.strength(5.0F, 1200.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()
   );
   public static final DeferredItem<BlockItem> TERMINAL_ITEM = ITEMS.registerSimpleBlockItem(TERMINAL);

   private EmeroBlocks() {
   }

   static void register(IEventBus bus) {
      BLOCKS.register(bus);
      ITEMS.register(bus);
   }

   static boolean isTerminal(Block b) {
      return b == TERMINAL.get();
   }
}
