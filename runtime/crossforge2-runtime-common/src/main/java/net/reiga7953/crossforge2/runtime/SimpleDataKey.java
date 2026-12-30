package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** データキーの共通実装。プラットフォーム側の型が要る backend は継承して持たせる。 */
public class SimpleDataKey<T> implements DataKey<T> {
    private static final int MAX_STRING_BYTES = 32767;

    private final Id id;
    private final DataType<T> type;
    private final T defaultValue;

    public SimpleDataKey(Id id, DataType<T> type, T defaultValue) {
        this.id = id;
        this.type = type;
        this.defaultValue = defaultValue;
        check(this, defaultValue);
    }

    /** 両ターゲットで安全に保存と同期ができる値かを調べる。 */
    public static void check(DataKey<?> key, Object value) {
        check(key.id(), value);
    }

    static void check(Id id, Object value) {
        Objects.requireNonNull(value, "value");
        if (value instanceof String && !fits((String) value)) {
            throw new IllegalArgumentException(id + " に保存できる文字列は、UTF-8 で " + MAX_STRING_BYTES + " バイトまでです");
        }
    }

    static boolean fits(String value) {
        return value.getBytes(StandardCharsets.UTF_8).length <= MAX_STRING_BYTES;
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
