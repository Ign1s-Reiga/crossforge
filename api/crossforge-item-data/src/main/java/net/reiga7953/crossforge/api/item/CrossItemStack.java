package net.reiga7953.crossforge.api.item;

import net.reiga7953.crossforge.api.Id;
import net.reiga7953.crossforge.api.Requires;
import net.reiga7953.crossforge.api.world.CrossPlayer;

/**
 * ItemStack への窓口。イベント 1 回の範囲でだけ有効で、保持してはいけない。
 */
public interface CrossItemStack {
    Id itemId();

    int count();

    boolean isEmpty();

    /** 未設定ならキーの既定値を返す。 */
    @Requires("itemdata.default-on-item")
    <T> T get(DataKey<T> key);

    <T> void set(DataKey<T> key, T value);

    void remove(DataKey<?> key);

    @Requires("item.durability")
    int damage();

    @Requires("item.durability")
    int maxDamage();

    /** 耐久を減らす。0 になれば破壊し true を返す。サーバー側でのみ効果を持つ。 */
    @Requires("item.durability")
    boolean damage(int amount, CrossPlayer cause);
}
