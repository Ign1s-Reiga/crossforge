package net.reiga7953.crossforge2.api.modern;

import net.reiga7953.crossforge2.api.item.DataType;

import java.util.Objects;

/** 保存するデータの定義。値を積んでから {@link Attachments} に渡す。 */
public final class AttachmentDef<T> {
    private final DataType<T> type;
    private final T defaultValue;
    private boolean keptOnDeath;

    private AttachmentDef(DataType<T> type, T defaultValue) {
        this.type = Objects.requireNonNull(type, "type");
        this.defaultValue = Objects.requireNonNull(defaultValue, "defaultValue");
    }

    public static <T> AttachmentDef<T> create(DataType<T> type, T defaultValue) {
        return new AttachmentDef<>(type, defaultValue);
    }

    /** 死んで復活しても値を残す。指定しなければ、復活すると未設定に戻る。 */
    public AttachmentDef<T> keepOnDeath() {
        this.keptOnDeath = true;
        return this;
    }

    public DataType<T> type() {
        return type;
    }

    public T defaultValue() {
        return defaultValue;
    }

    public boolean isKeptOnDeath() {
        return keptOnDeath;
    }
}
