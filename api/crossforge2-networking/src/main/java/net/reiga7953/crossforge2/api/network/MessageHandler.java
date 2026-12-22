package net.reiga7953.crossforge2.api.network;

/** メッセージを受け取ったときの処理。ゲームのメインスレッドで、届いた順に呼ばれる。 */
@FunctionalInterface
public interface MessageHandler<T> {
    void handle(T message, MessageContext ctx);
}
