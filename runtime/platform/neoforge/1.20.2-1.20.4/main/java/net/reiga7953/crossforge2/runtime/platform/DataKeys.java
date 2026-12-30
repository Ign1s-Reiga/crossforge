package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.neoforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.runtime.SimpleDataKey;

/** アイテムのデータのキー。1.20.4 までは NBT に名前で保存するので、ゲームに登録するものは無い。 */
final class DataKeys {
    <T> DataKey<T> create(Id id, DataType<T> type, T defaultValue) {
        return new SimpleDataKey<>(id, type, defaultValue);
    }

    void onRegister(RegisterEvent event) {
    }
}
