package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.worlddata.ChunkData;
import net.reiga7953.crossforge2.runtime.OwnerValues.Chunk;

import java.util.function.Function;

/**
 * 登録した 1 種類のデータ。値はワールドごとの {@link OwnerValues} にある。
 *
 * @param stores     使えないワールドかスレッドなら null を返す
 * @param dimensions 次元の名前
 */
record SimpleChunkData<T>(Id id, DataType<T> type, T defaultValue, Function<CrossWorld, OwnerValues> stores,
        Function<CrossWorld, String> dimensions) implements ChunkData<T> {
    SimpleChunkData {
        SimpleDataKey.check(id, defaultValue);
    }

    private Chunk chunk(CrossWorld world, BlockPosition pos) {
        return new Chunk(dimensions.apply((CrossWorld) EventScope.unwrap(world)), pos.x() >> 4, pos.z() >> 4);
    }

    @Override
    public T get(CrossWorld world, BlockPosition pos) {
        Object value = SimpleOwnerData.store(id, stores, world).getChunk(id, chunk(world, pos));
        return value == null ? defaultValue : type.javaType().cast(value);
    }

    @Override
    public void set(CrossWorld world, BlockPosition pos, T value) {
        SimpleDataKey.check(id, value);
        SimpleOwnerData.store(id, stores, world).setChunk(id, chunk(world, pos), value.equals(defaultValue) ? null : value);
    }
}
