package net.reiga7953.crossforge2.api.projectile;

import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.world.CrossWorld;

/** 弾 1 つへの窓口。処理 1 回の範囲でだけ有効で、保持してはいけない。サーバー側にだけある。 */
public interface CrossProjectile {
    CrossWorld world();

    /** @param field {@link ProjectileDef#data} に渡したものと同じ実体 */
    <T> T get(DataField<T> field);

    <T> void set(DataField<T> field, T value);
}
