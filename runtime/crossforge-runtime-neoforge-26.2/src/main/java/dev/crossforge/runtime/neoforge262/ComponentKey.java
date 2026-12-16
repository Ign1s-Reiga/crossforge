package dev.crossforge.runtime.neoforge262;

import dev.crossforge.api.Id;
import dev.crossforge.api.item.DataType;
import dev.crossforge.runtime.SimpleDataKey;
import net.minecraft.core.component.DataComponentType;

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
