package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.registry.CrossItem;

/** 登録済みのアイテムの共通実装。 */
record SimpleItem(Id id, CrossForgeRuntime runtime) implements CrossItem {
    @Override
    public CrossItemStack stack(int count) {
        return runtime.createStack(id, count);
    }
}
