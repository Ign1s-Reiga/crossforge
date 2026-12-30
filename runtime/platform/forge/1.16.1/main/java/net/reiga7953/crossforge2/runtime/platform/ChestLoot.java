package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootContext;
import net.minecraft.loot.LootEntryManager;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootPoolEntryType;
import net.minecraft.loot.StandaloneLootEntry;
import net.minecraft.loot.conditions.ILootCondition;
import net.minecraft.loot.functions.ILootFunction;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.LootTableLoadEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.LootBackend;
import net.reiga7953.crossforge2.spi.LootCore;

import java.util.function.Consumer;

/** チェストの戦利品。Global Loot Modifier の無い版なので、読み込んだ表に、中身をその場で決める組を足す。 */
final class ChestLoot implements LootBackend {
    private LootCore core;

    @Override
    public void listen(LootCore core) {
        this.core = core;
        MinecraftForge.EVENT_BUS.addListener(this::onLoad);
    }

    /** Forge は、バニラのパックの表でだけ、このイベントを出す。ほかの MOD の表と、データパックで差し替えた表では来ない。 */
    private void onLoad(LootTableLoadEvent event) {
        if (event.getName().getPath().startsWith("chests/")) {
            Id table = Id.parse(event.getName().toString());
            event.getTable().addPool(LootPool.builder().name("crossforge2:chest_loot")
                    .addEntry(StandaloneLootEntry.builder((weight, quality, conditions, functions) -> new Entry(table, conditions, functions))).build());
        }
    }

    private final class Entry extends StandaloneLootEntry {
        private final Id table;

        Entry(Id table, ILootCondition[] conditions, ILootFunction[] functions) {
            super(1, 0, conditions, functions);
            this.table = table;
        }

        /** 種類は、表を書き出すときにだけ使われる。ゲームが読み込んだ表は書き出されない。 */
        @Override
        public LootPoolEntryType func_230420_a_() {
            return LootEntryManager.field_237410_a_;
        }

        @Override
        protected void func_216154_a(Consumer<ItemStack> loot, LootContext context) {
            core.chest(table, context.getRandom().nextLong()).forEach(stack -> loot.accept(((PlatformStack) stack).stack()));
        }
    }
}
