package net.reiga7953.crossforge2.api.registry;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.item.CrossItemStack;

/** 登録済みのアイテム。{@link Registrar#item} か {@link Registrar#vanillaItem} で得る。MOD は実装しない。 */
public interface CrossItem {
    /** {@link CrossItemStack#itemId} と同じ形。1.12.2 で種類の分かれているアイテムは、{@code minecraft:planks/2} のようになる。 */
    Id id();

    /**
     * 新しいスタック。呼ぶたびに別のものを作る。ほかのスタックと同じく、作ったイベント 1 回の範囲でだけ有効で、保持してはいけない。
     * どこにも入っていないので、枠に入れるか落とすかしなければ、そのまま無くなる。
     *
     * @param count 0 なら空のスタック。上限は、このアイテムを 1 つの枠に重ねられる数
     * @throws IllegalArgumentException 個数が負か、上限を超えている場合
     * @throws IllegalStateException    起動時の登録が終わっていない場合。{@code onInitialize} の中では作れない
     */
    @Requires("item.create")
    CrossItemStack stack(int count);
}
