package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.worlddata.OwnerData;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

/** 登録した 1 種類のデータ。値はワールドごとの {@link OwnerValues} にある。 */
final class SimpleOwnerData<T> implements OwnerData<T> {
    private final Id id;
    private final DataType<T> type;
    private final T defaultValue;
    private final Function<CrossWorld, OwnerValues> stores;

    /** @param stores 使えないワールドかスレッドなら null を返す */
    SimpleOwnerData(Id id, DataType<T> type, T defaultValue, Function<CrossWorld, OwnerValues> stores) {
        this.id = id;
        this.type = type;
        this.defaultValue = defaultValue;
        this.stores = stores;
        SimpleDataKey.check(id, defaultValue);
    }

    static OwnerValues store(Id id, Function<CrossWorld, OwnerValues> stores, CrossWorld world) {
        OwnerValues store = stores.apply((CrossWorld) EventScope.unwrap(Objects.requireNonNull(world, "world")));
        if (store == null) {
            throw new CrossForgeException("CF2205", "ワールドに保存する値 " + id + " を、サーバーのメインスレッドの外か、クライアント側のワールドで使っています",
                    "右クリックや tick などの処理の中で、CrossWorld.isClient() が false のときだけ使います。クライアントに見せる値は Networking で送ります");
        }
        return store;
    }

    @Override
    public Id id() {
        return id;
    }

    @Override
    public T get(CrossWorld world, UUID owner) {
        Object value = store(id, stores, world).get(id, Objects.requireNonNull(owner, "owner"));
        return value == null ? defaultValue : type.javaType().cast(value);
    }

    @Override
    public void set(CrossWorld world, UUID owner, T value) {
        SimpleDataKey.check(id, value);
        store(id, stores, world).set(id, Objects.requireNonNull(owner, "owner"), value);
    }
}
