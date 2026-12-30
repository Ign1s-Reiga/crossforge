package net.reiga7953.crossforge2.runtime.platform;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.spi.GearBackend;
import net.reiga7953.crossforge2.spi.GearCore;

import java.util.HashMap;
import java.util.Map;

/** 登録された道具と武器。 */
final class PlatformGears implements GearBackend {
    static final Id DROPS = Id.of("crossforge2", "gear_drops");

    final Map<Id, GearCore> cores = new HashMap<>();
    private final String modifierList;

    /** @param modifierList Global Loot Modifier の一覧のファイルを置く名前空間。一覧の無い版では null */
    PlatformGears(String modifierList) {
        this.modifierList = modifierList;
    }

    @Override
    public void registerGear(Id id, GearCore core) {
        cores.put(id, core);
    }

    boolean changesDrops() {
        return cores.values().stream().anyMatch(GearCore::changesDrops);
    }

    @Override
    public int rawDamage(CrossItemStack stack) {
        return ((PlatformStack) stack).rawDamage();
    }

    @Override
    public void setRawDamage(CrossItemStack stack, int damage) {
        ((PlatformStack) stack).setRawDamage(damage);
    }

    @Override
    public Map<Id, String> dropFiles() {
        // Global Loot Modifier の無い版（1.14.3 までと 1.15、1.15.1）では、読むものがいないだけで、害は無い
        Map<Id, String> files = new HashMap<>();
        files.put(Id.of(DROPS.namespace(), "loot_modifiers/" + DROPS.path()), "{\"type\": \"" + DROPS + "\"}");
        if (modifierList != null) {
            files.put(Id.of(modifierList, "loot_modifiers/global_loot_modifiers"), "{\"replace\": false, \"entries\": [\"" + DROPS + "\"]}");
        }
        return files;
    }
}
