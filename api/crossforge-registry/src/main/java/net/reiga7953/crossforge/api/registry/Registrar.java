package net.reiga7953.crossforge.api.registry;

import net.reiga7953.crossforge.api.Handle;
import net.reiga7953.crossforge.api.Requires;
import net.reiga7953.crossforge.api.item.DataKey;
import net.reiga7953.crossforge.api.item.DataType;
import net.reiga7953.crossforge.api.world.CrossSound;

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
