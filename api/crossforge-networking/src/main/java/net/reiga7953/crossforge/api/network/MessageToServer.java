package net.reiga7953.crossforge.api.network;

import net.reiga7953.crossforge.api.Id;

/** クライアントからサーバーに送るメッセージ。 */
public interface MessageToServer<T> {
    Id id();

    /**
     * サーバーに送る。クライアント側で呼ぶ。サーバーに接続していなければ何もしない。
     *
     * @throws IllegalStateException    dedicated server で呼んだ場合
     * @throws IllegalArgumentException 書き出した内容が 30000 バイトを超えた場合
     */
    void send(T message);
}
