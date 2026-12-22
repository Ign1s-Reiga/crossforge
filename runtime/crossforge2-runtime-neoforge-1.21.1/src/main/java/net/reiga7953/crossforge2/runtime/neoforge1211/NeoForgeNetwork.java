package net.reiga7953.crossforge2.runtime.neoforge1211;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.DirectionalPayloadHandler;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.NetworkBackend;

/** NeoForge の payload 1 種類でバイト列を運ぶ。処理はメインスレッドで呼ばれる（PayloadRegistrar の既定）。 */
final class NeoForgeNetwork implements NetworkBackend {
    /** クライアントから送れる、Minecraft の上限。 */
    private static final int MAX_BYTES = 32767;

    private record Data(byte[] bytes) implements CustomPacketPayload {
        private static final Type<Data> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("crossforge2", "message"));
        private static final StreamCodec<ByteBuf, Data> CODEC = ByteBufCodecs.byteArray(MAX_BYTES).map(Data::new, Data::bytes);

        @Override
        public Type<Data> type() {
            return TYPE;
        }
    }

    void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playBidirectional(Data.TYPE, Data.CODEC, new DirectionalPayloadHandler<>(
                (data, ctx) -> CrossForgeRuntime.get().receiveFromServer(data.bytes(), new NeoForgePlayer(ctx.player()), new NeoForgeWorld(ctx.player().level())),
                (data, ctx) -> CrossForgeRuntime.get().receiveFromClient(data.bytes(), new NeoForgePlayer(ctx.player()), new NeoForgeWorld(ctx.player().level()))));
    }

    @Override
    public boolean sendToServer(byte[] data) {
        return ClientNetwork.send(new Data(data));
    }

    @Override
    public boolean sendToPlayer(CrossPlayer player, byte[] data) {
        if (!(((NeoForgePlayer) player).player() instanceof ServerPlayer target) || !onServerThread()) {
            return false;
        }
        PacketDistributor.sendToPlayer(target, new Data(data));
        return true;
    }

    @Override
    public boolean sendToAll(byte[] data) {
        if (!onServerThread()) {
            return false;
        }
        PacketDistributor.sendToAllPlayers(new Data(data));
        return true;
    }

    /** シングルプレイでは、クライアントのスレッドからもサーバーが見えるので、スレッドで確かめる。 */
    private static boolean onServerThread() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null && server.isSameThread();
    }
}
