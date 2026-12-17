package net.reiga7953.crossforge.api.item;

import net.reiga7953.crossforge.api.Id;
import net.reiga7953.crossforge.api.Requires;
import net.reiga7953.crossforge.api.world.CrossPlayer;

/**
 * ItemStack への窓口。イベント 1 回の範囲でだけ有効で、保持してはいけない。
 */
public interface CrossItemStack {
    /**
     * アイテムの ID。空なら {@code minecraft:air}。
     * 1.12.2 には、現代版で使えない文字を含む ID を持つ MOD がある。その文字は {@code _} に替えて表す。
     */
    Id itemId();

    int count();

    boolean isEmpty();

    /** 未設定ならキーの既定値を返す。 */
    @Requires("itemdata.default-on-item")
    <T> T get(DataKey<T> key);

    /** 値を保存する。空のスタックでは何もしない。 */
    <T> void set(DataKey<T> key, T value);

    /** 値を消し、未設定に戻す。空のスタックでは何もしない。 */
    void remove(DataKey<?> key);

    /** 減った耐久。新品なら 0。 */
    @Requires("item.durability")
    int damage();

    /** 耐久の最大値。耐久を持たないアイテムなら 0。 */
    @Requires("item.durability")
    int maxDamage();

    /**
     * 耐久を減らす。残りが 0 になれば壊し、true を返す。負の値を渡すと、その分だけ直す。
     * サーバー側でだけ効果を持つ。耐久を持たないアイテムと、クリエイティブモードのプレイヤーでは何もしない。
     */
    @Requires("item.durability")
    boolean damage(int amount, CrossPlayer cause);
}
