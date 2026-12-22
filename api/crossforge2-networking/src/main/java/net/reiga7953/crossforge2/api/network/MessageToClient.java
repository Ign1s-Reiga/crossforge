package net.reiga7953.crossforge2.api.network;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

/** サーバーからクライアントに送るメッセージ。 */
public interface MessageToClient<T> {
    Id id();

    /**
     * 1 人のプレイヤーに送る。サーバーのメインスレッドで呼ぶ。
     *
     * @throws IllegalStateException    クライアント側のプレイヤーを渡した場合と、サーバーのメインスレッド以外で呼んだ場合
     * @throws IllegalArgumentException 書き出した内容が 30000 バイトを超えた場合
     */
    void send(CrossPlayer player, T message);

    /**
     * 接続している全員に送る。サーバーのメインスレッドで呼ぶ。
     *
     * @throws IllegalStateException    サーバーが動いていない場合と、サーバーのメインスレッド以外で呼んだ場合
     * @throws IllegalArgumentException 書き出した内容が 30000 バイトを超えた場合
     */
    void sendToAll(T message);
}
