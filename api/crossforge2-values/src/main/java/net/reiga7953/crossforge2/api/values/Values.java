package net.reiga7953.crossforge2.api.values;

import net.reiga7953.crossforge2.api.Requires;

/** 値の表の入口。{@code ctx.module(Values.class)} で取得する。登録は {@code onInitialize} の中で行う。 */
public interface Values {
    /**
     * 値の表を登録する。中身は {@code crossforge/values/<path>.json} に書く。
     *
     * @param path  小文字、数字、アンダースコア、フォルダの区切りの {@code /} だけを使える
     * @param names 行に書いてよい値の名前。小文字、数字、アンダースコア。書いていない値は 0 になる
     */
    @Requires("values.table")
    ValueTable table(String path, String... names);
}
