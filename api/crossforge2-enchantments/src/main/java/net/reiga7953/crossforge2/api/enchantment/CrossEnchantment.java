package net.reiga7953.crossforge2.api.enchantment;


import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;

/** 登録したエンチャント。保持してよい。 */
public interface CrossEnchantment {
    Id id();

    /** スタックに付いている段。無ければ 0。コマンドで付けたものは、定義の最大より大きいことがある。本に入っている分は数えない。 */
    int level(CrossItemStack stack);
}
