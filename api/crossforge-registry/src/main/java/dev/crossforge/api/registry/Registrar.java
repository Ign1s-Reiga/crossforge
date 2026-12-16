package dev.crossforge.api.registry;

import dev.crossforge.api.Handle;
import dev.crossforge.api.Requires;
import dev.crossforge.api.item.DataKey;
import dev.crossforge.api.item.DataType;
import dev.crossforge.api.world.CrossSound;

/**
 * 登録の入口。{@code ctx.module(Registrar.class)} で取得する。
 * パスだけを渡し、名前空間は MOD ID になる。初期化が終わったあとの登録は拒否される。
 */
public interface Registrar {
    @Requires("registry.item")
    Handle<CrossItem> item(String path, ItemDef def);

    /** ブロックと、それを置くための同じ ID のアイテムを登録する。 */
    @Requires("registry.block.simple")
    Handle<CrossBlock> block(String path, BlockDef def);

    @Requires("registry.sound")
    Handle<CrossSound> sound(String path);

    <T> DataKey<T> dataKey(String path, DataType<T> type, T defaultValue);
}
