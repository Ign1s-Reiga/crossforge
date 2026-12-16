package dev.crossforge.spi;

import dev.crossforge.api.item.CrossItemStack;

/**
 * プラットフォームの ItemStack と API の窓口を相互に変換する。
 * SPI を Minecraft 非依存に保つため、プラットフォーム側の型は Object で受け渡す。
 */
public interface StackBackend {
    CrossItemStack wrap(Object nativeStack);

    Object unwrap(CrossItemStack stack);
}
