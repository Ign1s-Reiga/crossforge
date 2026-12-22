package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;

/**
 * プラットフォームの ItemStack と API の窓口を相互に変換する。
 * SPI を Minecraft 非依存に保つため、プラットフォーム側の型は Object で受け渡す。
 */
public interface StackBackend {
    CrossItemStack wrap(Object nativeStack);

    Object unwrap(CrossItemStack stack);

    /**
     * ゲームに登録済みのアイテムを、1 つの枠に重ねられる数。レシピの結果を起動時に調べるのに使う（CF2104）。
     *
     * @param item このターゲットでのアイテムの ID
     * @return 登録されていなければ 0
     */
    int maxStackSize(Id item);
}
