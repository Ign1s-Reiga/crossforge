package net.reiga7953.crossforge.api.event;

import net.reiga7953.crossforge.api.Requires;

/** 使用の結果。現代版の 4 値に合わせる。 */
public enum UseResult {
    /** 処理した。腕を振る。 */
    SUCCESS,
    /** 処理したが、腕は振らない。forge-1.12.2 では SUCCESS と同じになる。 */
    @Requires("item.use.consume")
    CONSUME,
    /** 処理しなかった。反対の手のアイテムなど、次の候補に進む。 */
    PASS,
    /** 処理しようとして失敗した。 */
    FAIL
}
