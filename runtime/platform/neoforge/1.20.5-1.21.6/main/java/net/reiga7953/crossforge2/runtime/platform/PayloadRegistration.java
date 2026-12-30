package net.reiga7953.crossforge2.runtime.platform;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.DirectionalPayloadHandler;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** 両方向に送る payload の登録。1.21.7 で、受け取り方の渡し方と順番が変わった。 */
final class PayloadRegistration {
    private PayloadRegistration() {
    }

    static <T extends CustomPacketPayload> void playBidirectional(PayloadRegistrar registrar, CustomPacketPayload.Type<T> type,
                                                                  StreamCodec<ByteBuf, T> codec, IPayloadHandler<T> onServer, IPayloadHandler<T> onClient) {
        registrar.playBidirectional(type, codec, new DirectionalPayloadHandler<>(onClient, onServer));
    }
}
