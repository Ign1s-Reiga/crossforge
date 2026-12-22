package net.reiga7953.crossforge2.api.network;

import net.reiga7953.crossforge2.api.Id;

/** クライアントからサーバーに送るメッセージ。 */
public interface MessageToServer<T> {
    Id id();

    /**
     * サーバーに送る。クライアントのメインスレッドで呼ぶ。サーバーに接続していなければ何もしない。
     *
     * @throws IllegalStateException    dedicated server で呼んだ場合と、シングルプレイのサーバー側など、クライアントのメインスレッド以外で呼んだ場合
     * @throws IllegalArgumentException 書き出した内容が 30000 バイトを超えた場合
     */
    void send(T message);
}
