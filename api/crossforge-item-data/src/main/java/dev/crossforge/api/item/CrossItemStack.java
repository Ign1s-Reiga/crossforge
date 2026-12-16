package dev.crossforge.api.item;

import dev.crossforge.api.Id;
import dev.crossforge.api.world.CrossPlayer;

/**
 * ItemStack への窓口。イベント 1 回の範囲でだけ有効で、保持してはいけない。
 */
public interface CrossItemStack {
    Id itemId();

    int count();

    boolean isEmpty();

    /** 未設定ならキーの既定値を返す。 */
    <T> T get(DataKey<T> key);

    <T> void set(DataKey<T> key, T value);

    void remove(DataKey<?> key);

    int damage();

    int maxDamage();

    /** 耐久を減らす。0 になれば破壊し true を返す。サーバー側でのみ効果を持つ。 */
    boolean damage(int amount, CrossPlayer cause);
}
