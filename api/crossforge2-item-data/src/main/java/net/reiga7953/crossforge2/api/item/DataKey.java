package net.reiga7953.crossforge2.api.item;

import net.reiga7953.crossforge2.api.Id;

/**
 * ItemStack 上のデータを指す型付きキー。必ず初期化時に Registrar で登録して得る。
 * forge-1.12.2 では NBT、NeoForge のターゲット（1.21.1、26.2）では Data Component に保存される。
 */
public interface DataKey<T> {
    Id id();

    DataType<T> type();

    T defaultValue();
}
