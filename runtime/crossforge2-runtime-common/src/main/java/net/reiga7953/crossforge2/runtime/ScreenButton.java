package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.network.MessageCodec;

/**
 * 押したボタン。クライアントからサーバーに送る。番号だけを送り、値は送らない。
 *
 * @param number 画面の番号
 * @param button ボタンの番号。何でも届きうるので、{@link SimpleScreenSession#press} が調べる
 */
record ScreenButton(int number, int button) {
    static final MessageCodec<ScreenButton> CODEC = MessageCodec.of((message, out) -> {
        out.writeInt(message.number);
        out.writeInt(message.button);
    }, in -> new ScreenButton(in.readInt(), in.readInt()));
}
