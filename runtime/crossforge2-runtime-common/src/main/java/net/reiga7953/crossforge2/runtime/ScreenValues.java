package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.network.MessageCodec;
import net.reiga7953.crossforge2.api.network.MessageReader;
import net.reiga7953.crossforge2.api.network.MessageWriter;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 開いている画面の値のうち、変わったもの。サーバーからクライアントに送る。
 *
 * @param number  画面の番号
 * @param changed 値の番号と、新しい値
 */
record ScreenValues(int number, Map<Integer, Long> changed) {
    static final MessageCodec<ScreenValues> CODEC = MessageCodec.of(ScreenValues::write, ScreenValues::read);

    private static void write(ScreenValues message, MessageWriter out) {
        out.writeInt(message.number);
        out.writeInt(message.changed.size());
        message.changed.forEach((index, value) -> {
            out.writeInt(index);
            out.writeLong(value);
        });
    }

    /** 数が大きすぎれば、内容が足りずに例外になる。 */
    private static ScreenValues read(MessageReader in) {
        int number = in.readInt();
        int count = in.readInt();
        Map<Integer, Long> changed = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            changed.put(in.readInt(), in.readLong());
        }
        return new ScreenValues(number, changed);
    }

    /** 画面に無い番号は飛ばす。MOD の版が違うと届きうる。 */
    void applyTo(long[] values) {
        changed.forEach((index, value) -> {
            if (index >= 0 && index < values.length) {
                values[index] = value;
            }
        });
    }
}
