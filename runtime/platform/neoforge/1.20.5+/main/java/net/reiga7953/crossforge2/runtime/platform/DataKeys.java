package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;

import java.util.ArrayList;
import java.util.List;

/** アイテムのデータのキー。1.20.5 からは、Data Component の型として登録する。 */
final class DataKeys {
    private final List<ComponentKey<?>> keys = new ArrayList<>();

    <T> DataKey<T> create(Id id, DataType<T> type, T defaultValue) {
        DataComponentType<T> component = DataComponentType.<T>builder()
                .persistent(DataCodecs.saved(type))
                .networkSynchronized(DataStreamCodecs.sent(type))
                .build();
        ComponentKey<T> key = new ComponentKey<>(id, type, defaultValue, component);
        keys.add(key);
        return key;
    }

    void onRegister(RegisterEvent event) {
        event.register(Registries.DATA_COMPONENT_TYPE, helper ->
                keys.forEach(key -> helper.register(Locations.of(key.id()), key.component())));
    }
}
