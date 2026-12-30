package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.item.ItemStack;
import net.minecraft.resources.ResourcePackType;
import net.minecraft.resources.VanillaPack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.StandaloneLootEntry;
import net.minecraft.world.storage.loot.conditions.ILootCondition;
import net.minecraft.world.storage.loot.functions.ILootFunction;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.LootTableLoadEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.LootBackend;
import net.reiga7953.crossforge2.spi.LootCore;
import org.apache.commons.io.IOUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * チェストの戦利品。Global Loot Modifier の無い版なので、読み込んだ表に、中身をその場で決める組を足す。
 * この版の Forge は判定が逆で、バニラのパックの表では、足す機会のイベントを出さない。前提MODのパックから、同じ表をそのまま渡して、来るようにする。
 */
final class ChestLoot implements LootBackend {
    private static final String FOLDER = "loot_tables/";

    private LootCore core;

    @Override
    public void listen(LootCore core) {
        this.core = core;
        MinecraftForge.EVENT_BUS.addListener(this::onLoad);
    }

    @Override
    public Map<Id, String> lootFiles() {
        Map<Id, String> files = new HashMap<>();
        VanillaPack vanilla = new VanillaPack("minecraft");
        for (ResourceLocation table : vanilla.func_195758_a(ResourcePackType.SERVER_DATA, FOLDER + "chests", 9, name -> name.endsWith(".json"))) {
            try (InputStream in = vanilla.getResourceStream(ResourcePackType.SERVER_DATA, table)) {
                files.put(Id.of(table.getNamespace(), table.getPath().replaceFirst("\\.json$", "")), IOUtils.toString(in, StandardCharsets.UTF_8));
            } catch (IOException e) {
                CrossForgeRuntime.get().warnChestLoot(table + ": " + e);
            }
        }
        if (files.isEmpty()) {
            CrossForgeRuntime.get().warnChestLoot("chests の表が 1 つも見つかりません");
        }
        return files;
    }

    /** この版の名前は、ファイルのパスのまま。 */
    private void onLoad(LootTableLoadEvent event) {
        String path = event.getName().getPath();
        if (path.startsWith(FOLDER + "chests/")) {
            Id table = Id.of(event.getName().getNamespace(), path.substring(FOLDER.length()).replaceFirst("\\.json$", ""));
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

        @Override
        protected void func_216154_a(Consumer<ItemStack> loot, LootContext context) {
            core.chest(table, context.getRandom().nextLong()).forEach(stack -> loot.accept(((PlatformStack) stack).stack()));
        }
    }
}
