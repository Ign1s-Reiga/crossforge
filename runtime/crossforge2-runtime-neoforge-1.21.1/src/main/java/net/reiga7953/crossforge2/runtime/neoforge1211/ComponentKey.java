package net.reiga7953.crossforge2.runtime.neoforge1211;

import net.minecraft.core.component.DataComponentType;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.runtime.SimpleDataKey;

/** Data Component 型と結び付いたデータキー。 */
final class ComponentKey<T> extends SimpleDataKey<T> {
    private final DataComponentType<T> component;

    ComponentKey(Id id, DataType<T> type, T defaultValue, DataComponentType<T> component) {
        super(id, type, defaultValue);
        this.component = component;
    }

    DataComponentType<T> component() {
        return component;
    }
}
