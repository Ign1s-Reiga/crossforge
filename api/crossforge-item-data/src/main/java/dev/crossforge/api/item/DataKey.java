package dev.crossforge.api.item;

import dev.crossforge.api.Id;

/**
 * ItemStack 上のデータを指す型付きキー。必ず初期化時に Registrar で登録して得る。
 * forge-1.12.2 では NBT、neoforge-26.2 では Data Component に保存される。
 */
public interface DataKey<T> {
    Id id();

    DataType<T> type();

    T defaultValue();
}
