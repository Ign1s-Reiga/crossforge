package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.item.CrossItemStack;

import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

/** {@link SaveWriter} で書いた値。コマンドなどで書き換えられるので、無いことも、型が違うこともある。どちらも空を返す。 */
public interface SaveReader {
    Set<String> names();

    /** 数なら、整数のどの大きさでも読む。 */
    OptionalLong getLong(String name);

    Optional<String> getString(String name);

    Optional<CrossItemStack> getStack(String name);

    Optional<SaveReader> child(String name);
}
