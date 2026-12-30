package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootContext;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.LootBackend;
import net.reiga7953.crossforge2.spi.LootCore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** チェストの戦利品。Global Loot Modifier は ChestLoot にある。 */
final class PlatformLoot implements LootBackend {
    static final Id CHESTS = Id.of("crossforge2", "chest_loot");

    /** 使う MOD が無ければ null。 */
    LootCore core;

    @Override
    public void listen(LootCore core) {
        this.core = core;
    }

    /** 1 つのパックに置ける一覧は 1 つだけなので、道具の分も一緒に書く。 */
    @Override
    public Map<Id, String> lootFiles() {
        List<Id> used = new ArrayList<>();
        GearSupport.backend().filter(gears -> ((PlatformGears) gears).changesDrops()).ifPresent(gears -> used.add(PlatformGears.DROPS));
        used.add(CHESTS);
        Map<Id, String> files = new HashMap<>();
        files.put(Id.of(CHESTS.namespace(), "loot_modifiers/" + CHESTS.path()), "{\"type\": \"" + CHESTS + "\"}");
        files.put(Id.of("forge", "loot_modifiers/global_loot_modifiers"),
                "{\"replace\": false, \"entries\": [\"" + used.stream().map(Id::toString).collect(Collectors.joining("\", \"")) + "\"]}");
        return files;
    }

    /** @param loot 変えてよい一覧 */
    void add(List<ItemStack> loot, LootContext context) {
        core.chest(Id.parse(context.getQueriedLootTableId().toString()), context.getRandom().nextLong())
                .forEach(stack -> loot.add(((PlatformStack) stack).stack()));
    }
}
