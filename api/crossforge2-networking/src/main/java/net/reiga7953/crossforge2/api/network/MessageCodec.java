package net.reiga7953.crossforge2.api.network;

import java.util.function.BiConsumer;
import java.util.function.Function;

/** メッセージの内容を書き出し、同じ順に読み戻す規則。 */
public interface MessageCodec<T> {
    void write(T message, MessageWriter out);

    /** {@link #write} が書いたものをすべて読む。読み残しがあると、壊れたメッセージとして捨てられる。 */
    T read(MessageReader in);

    /** 2 つの関数から作る。例: {@code MessageCodec.of((n, out) -> out.writeInt(n), MessageReader::readInt)} */
    static <T> MessageCodec<T> of(BiConsumer<T, MessageWriter> write, Function<MessageReader, T> read) {
        return new MessageCodec<T>() {
            @Override
            public void write(T message, MessageWriter out) {
                write.accept(message, out);
            }

            @Override
            public T read(MessageReader in) {
                return read.apply(in);
            }
        };
    }
}
