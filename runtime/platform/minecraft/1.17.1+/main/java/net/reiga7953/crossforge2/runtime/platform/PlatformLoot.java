package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.LootBackend;
import net.reiga7953.crossforge2.spi.LootCore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** チェストの戦利品。Global Loot Modifier は、版ごとの ChestLoot にある。 */
final class PlatformLoot implements LootBackend {
    static final Id CHESTS = Id.of("crossforge2", "chest_loot");

    /** 使う MOD が無ければ null。 */
    LootCore core;
    private final String modifierList;

    /** @param modifierList Global Loot Modifier の一覧のファイルを置く名前空間。一覧の無い版では null */
    PlatformLoot(String modifierList) {
        this.modifierList = modifierList;
    }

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
        if (modifierList != null) {
            files.put(Id.of(modifierList, "loot_modifiers/global_loot_modifiers"),
                    "{\"replace\": false, \"entries\": [\"" + String.join("\", \"", used.stream().map(Id::toString).toList()) + "\"]}");
        }
        return files;
    }

    /** @param loot 変えてよい一覧 */
    void add(List<ItemStack> loot, LootContext context) {
        core.chest(Id.parse(context.getQueriedLootTableId().toString()), context.getRandom().nextLong())
                .forEach(stack -> loot.add(((PlatformStack) stack).stack()));
    }
}
