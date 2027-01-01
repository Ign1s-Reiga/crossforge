package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.Id;

/**
 * {@code data/<名前空間>/crossforge2_recipe/<パス>.json} の 1 つ。同じ ID のファイルが 2 つ以上あれば、優先順位のいちばん高いデータパックのもの。
 *
 * @param id      名前空間と、フォルダと拡張子を除いたパス
 * @param fromMod MOD の JAR の中のファイルか。false なら、読めなくても起動を止めない
 * @param content ファイルの内容。{@link #MAX_SIZE} を超えていれば、{@code MAX_SIZE + 1} バイトまで読んで渡せばよい
 */
public record RecipeFile(Id id, boolean fromMod, byte[] content) {
    public static final int MAX_SIZE = 64 * 1024;
}
