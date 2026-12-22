package net.reiga7953.crossforge2.api.network;

import net.reiga7953.crossforge2.api.Requires;

/**
 * 通信の入口。{@code ctx.module(Networking.class)} で取得する。API 1.1 から使える。
 * メッセージは、アイテムなどと同じく {@code onInitialize} の中で登録する。名前の決まりも同じで、向きが違っても同じ名前は使えない。
 *
 * <p>サーバーとクライアントの両方に、同じ版の MOD が入っていることを前提にしている。
 */
public interface Networking {
    /**
     * クライアントからサーバーに送るメッセージを登録する。
     *
     * @param handler サーバー側で呼ばれる処理。内容はプレイヤーが自由に書き換えられるので、必ず検証する
     */
    @Requires("networking.message")
    <T> MessageToServer<T> toServer(String path, MessageCodec<T> codec, MessageHandler<T> handler);

    /**
     * サーバーからクライアントに送るメッセージを登録する。
     *
     * @param handler クライアント側で呼ばれる処理。dedicated server では呼ばれない
     */
    @Requires("networking.message")
    <T> MessageToClient<T> toClient(String path, MessageCodec<T> codec, MessageHandler<T> handler);
}
