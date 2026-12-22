package net.reiga7953.crossforge2.api.modern;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

/**
 * プレイヤーに保存するデータ。ワールドと一緒に保存される。
 * サーバー側で使う。クライアントには自動で送らないので、表示などに使う値は {@code Networking} で送る。
 */
public interface PlayerAttachment<T> {
    Id id();

    /** 未設定なら既定値を返す。 */
    T get(CrossPlayer player);

    void set(CrossPlayer player, T value);

    /** 値を消し、未設定に戻す。 */
    void remove(CrossPlayer player);
}
