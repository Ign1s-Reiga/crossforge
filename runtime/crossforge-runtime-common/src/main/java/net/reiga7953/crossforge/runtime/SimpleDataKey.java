package net.reiga7953.crossforge.runtime;

import net.reiga7953.crossforge.api.Id;
import net.reiga7953.crossforge.api.item.DataKey;
import net.reiga7953.crossforge.api.item.DataType;

/** データキーの共通実装。プラットフォーム側の型が要る backend は継承して持たせる。 */
public class SimpleDataKey<T> implements DataKey<T> {
    private final Id id;
    private final DataType<T> type;
    private final T defaultValue;

    public SimpleDataKey(Id id, DataType<T> type, T defaultValue) {
        this.id = id;
        this.type = type;
        this.defaultValue = defaultValue;
    }

    @Override
    public final Id id() {
        return id;
    }

    @Override
    public final DataType<T> type() {
        return type;
    }

    @Override
    public final T defaultValue() {
        return defaultValue;
    }

    @Override
    public final String toString() {
        return id + "(" + type + ")";
    }
}
