package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.serialization.Codec;
import net.reiga7953.crossforge2.api.item.DataType;

/** {@link DataType} の値の、保存の形。 */
final class DataCodecs {
    private DataCodecs() {
    }

    @SuppressWarnings("unchecked")
    static <T> Codec<T> saved(DataType<T> type) {
        if (type == DataType.INT) return (Codec<T>) Codec.INT;
        if (type == DataType.LONG) return (Codec<T>) Codec.LONG;
        if (type == DataType.STRING) return (Codec<T>) Codec.STRING;
        if (type == DataType.BOOL) return (Codec<T>) Codec.BOOL;
        throw new IllegalArgumentException("対応していない型です: " + type);
    }
}
