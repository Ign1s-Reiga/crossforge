package net.reiga7953.crossforge.api.network;

import net.reiga7953.crossforge.api.Id;
import net.reiga7953.crossforge.api.world.CrossPlayer;

/** サーバーからクライアントに送るメッセージ。 */
public interface MessageToClient<T> {
    Id id();

    /**
     * 1 人のプレイヤーに送る。サーバー側で呼ぶ。
     *
     * @throws IllegalStateException    クライアント側のプレイヤーを渡した場合
     * @throws IllegalArgumentException 書き出した内容が 30000 バイトを超えた場合
     */
    void send(CrossPlayer player, T message);

    /**
     * 接続している全員に送る。サーバー側で呼ぶ。
     *
     * @throws IllegalStateException    サーバーが動いていない場合
     * @throws IllegalArgumentException 書き出した内容が 30000 バイトを超えた場合
     */
    void sendToAll(T message);
}
