package net.reiga7953.crossforge2.runtime.platform;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.reiga7953.crossforge2.api.item.DataType;

/** {@link DataType} の値の、通信の形。 */
final class DataStreamCodecs {
    private DataStreamCodecs() {
    }

    @SuppressWarnings("unchecked")
    static <T> StreamCodec<ByteBuf, T> sent(DataType<T> type) {
        if (type == DataType.INT) return (StreamCodec<ByteBuf, T>) (StreamCodec<ByteBuf, ?>) ByteBufCodecs.VAR_INT;
        if (type == DataType.LONG) return (StreamCodec<ByteBuf, T>) (StreamCodec<ByteBuf, ?>) ByteBufCodecs.VAR_LONG;
        if (type == DataType.STRING) return (StreamCodec<ByteBuf, T>) (StreamCodec<ByteBuf, ?>) ByteBufCodecs.STRING_UTF8;
        if (type == DataType.BOOL) return (StreamCodec<ByteBuf, T>) (StreamCodec<ByteBuf, ?>) ByteBufCodecs.BOOL;
        throw new IllegalArgumentException("対応していない型です: " + type);
    }
}
