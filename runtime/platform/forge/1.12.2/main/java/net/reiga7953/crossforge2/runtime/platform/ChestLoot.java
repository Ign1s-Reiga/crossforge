package net.reiga7953.crossforge2.runtime.platform;

import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.item.ItemStack;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.LootBackend;
import net.reiga7953.crossforge2.spi.LootCore;

import java.util.Collection;
import java.util.Random;

/** チェストの戦利品。Global Loot Modifier の無い版なので、読み込んだ表に、中身をその場で決める組を足す。 */
public final class ChestLoot implements LootBackend {
    private static final String NAME = "crossforge2:chest_loot";

    private LootCore core;

    @Override
    public void listen(LootCore core) {
        this.core = core;
        MinecraftForge.EVENT_BUS.register(this);
    }

    /** ワールドのフォルダにある表では、Forge がこのイベントを出さない。 */
    @SubscribeEvent
    public void onLoad(LootTableLoadEvent event) {
        if (event.getName().getResourcePath().startsWith("chests/")) {
            event.getTable().addPool(new LootPool(new LootEntry[] {new Entry(NativeValues.id(event.getName()))}, new LootCondition[0],
                    new RandomValueRange(1), new RandomValueRange(0), NAME));
        }
    }

    private final class Entry extends LootEntry {
        private final Id table;

        Entry(Id table) {
            super(1, 0, new LootCondition[0], NAME);
            this.table = table;
        }

        @Override
        public void addLoot(Collection<ItemStack> stacks, Random random, LootContext context) {
            core.chest(table, random.nextLong()).forEach(stack -> stacks.add(((PlatformStack) stack).stack()));
        }

        /** 表を JSON に書き出す道具は、この組を飛ばせない。種類だけを書く。 */
        @Override
        protected void serialize(JsonObject json, JsonSerializationContext context) {
        }
    }
}
