package net.reiga7953.crossforge2.spi;

import java.util.List;

/**
 * クライアントの言語で出す文字。
 *
 * @param key         翻訳キー
 * @param args        翻訳の {@code %s} に順に入れるもの
 * @param isFirstAKey args の 1 つ目も翻訳キーか。true なら、訳した文字を入れる
 */
public record ScreenText(String key, List<String> args, boolean isFirstAKey) {
    public ScreenText(String key, List<String> args) {
        this(key, args, false);
    }
}
