package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;

import java.util.Optional;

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

    // ここから下は、CrossForgeBackend.blockEntities() か、item.create を提供する backend だけが呼ばれる。提供するなら必ず実装する

    /**
     * 新しいスタック。
     *
     * @param item  このターゲットでのアイテムの ID。{@code minecraft:air} なら空のスタック
     * @param count 0 なら空のスタック
     * @return 登録されていなければ空
     */
    default Optional<CrossItemStack> create(Id item, int count) {
        throw new UnsupportedOperationException();
    }

    /** データも同じで、個数だけが違う別のスタック。0 なら空のスタック。 */
    default CrossItemStack copy(CrossItemStack stack, int count) {
        throw new UnsupportedOperationException();
    }

    /** 個数を除いて同じか。違えば 1 つの枠に重ねられない。 */
    default boolean sameItemAndData(CrossItemStack a, CrossItemStack b) {
        throw new UnsupportedOperationException();
    }

    /** 1 つの枠に重ねられる数。スタックのデータで変わる版もある。 */
    default int maxStackSize(CrossItemStack stack) {
        throw new UnsupportedOperationException();
    }
}
