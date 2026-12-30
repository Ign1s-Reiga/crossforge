package net.reiga7953.crossforge2.runtime;

import java.util.List;
import java.util.Objects;

/** 翻訳キーと、{@code %s} に入れる値。値は文字列か整数だけ。ほかの型は、版によって送れなかったり、違う形で表示されたりする。 */
public record TranslatedText(String key, List<Object> args) {
    public TranslatedText {
        if (Objects.requireNonNull(key, "key").isEmpty()) {
            throw new IllegalArgumentException("翻訳キーが空です");
        }
        args = List.copyOf(args);
        for (Object arg : args) {
            if (!(arg instanceof String || arg instanceof Integer || arg instanceof Long)) {
                throw new IllegalArgumentException("翻訳 " + key + " に入れられるのは文字列か整数だけです: " + arg + "（" + arg.getClass().getName() + "）");
            }
        }
    }
}
