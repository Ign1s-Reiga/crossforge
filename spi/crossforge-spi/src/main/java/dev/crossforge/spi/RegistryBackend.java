package dev.crossforge.spi;

import dev.crossforge.api.Handle;
import dev.crossforge.api.Id;
import dev.crossforge.api.item.DataKey;
import dev.crossforge.api.item.DataType;
import dev.crossforge.api.registry.CrossItem;
import dev.crossforge.api.registry.ItemDef;
import dev.crossforge.api.world.CrossSound;

/** 定義を受け取り、適切な時期にプラットフォームへ登録する。 */
public interface RegistryBackend {
    Handle<CrossItem> registerItem(Id id, ItemDef def);

    Handle<CrossSound> registerSound(Id id);

    <T> DataKey<T> registerDataKey(Id id, DataType<T> type, T defaultValue);

    /** これ以降の登録は拒否する（CF2101）。 */
    void freeze();
}
