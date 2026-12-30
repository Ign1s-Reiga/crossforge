package net.reiga7953.crossforge2.api.worlddata;

import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.item.DataType;

/**
 * ワールドに保存するデータの入口。{@code ctx.module(WorldData.class)} で取得する。
 * 登録は {@code onInitialize} の中で行い、名前の決まりはアイテムなどと同じ。
 */
public interface WorldData {
    /** 持ち主の UUID ごとに 1 つずつ値を持つデータを登録する。どの次元からも同じ値が見える。 */
    @Requires("world-data.owner")
    <T> OwnerData<T> perOwner(String path, DataType<T> type, T defaultValue);

    /** チャンクごとに 1 つずつ値を持つデータを登録する。次元が違えば、別の値になる。{@link #perOwner} と同じ名前は使えない。 */
    @Requires("world-data.chunk")
    <T> ChunkData<T> perChunk(String path, DataType<T> type, T defaultValue);
}
