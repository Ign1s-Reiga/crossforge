package net.reiga7953.crossforge2.runtime.platform;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.NetworkBackend;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Forge のチャンネル 1 本でバイト列を運ぶ。処理は {@link MainQueue} がメインスレッドで呼ぶ。 */
final class PlatformNetwork implements NetworkBackend {
    private static final Logger LOG = LoggerFactory.getLogger("CrossForge");
    /** クライアントから送れる、Minecraft の上限。 */
    private static final int MAX_BYTES = 32767;

    private record Data(byte[] bytes) {
        private static final StreamCodec<ByteBuf, Data> CODEC = ByteBufCodecs.byteArray(MAX_BYTES).map(Data::new, Data::bytes);
    }

    private final SimpleChannel channel = ChannelBuilder.named(Locations.of("crossforge2", "message")).networkProtocolVersion(1).simpleChannel()
            .play().bidirectional().add(Data.class, Data.CODEC.cast(), (data, ctx) -> {
                MainQueue.add(ctx, () -> handle(data, ctx));
                ctx.setPacketHandled(true);
            }).build();

    /** MOD の例外は、NeoForge と同じく記録するだけにする。26.4.1 の Minecraft は、ここから例外が出ると接続を切る。 */
    private static void handle(Data data, CustomPayloadEvent.Context ctx) {
        try {
            receive(data, ctx);
        } catch (RuntimeException e) {
            LOG.error("メッセージの処理で例外が出ました", e);
        }
    }

    private static void receive(Data data, CustomPayloadEvent.Context ctx) {
        if (ctx.isClientSide()) {
            ClientNetwork.receive(data.bytes());
            return;
        }
        ServerPlayer player = ctx.getSender();
        if (player != null) {
            CrossForgeRuntime.get().receiveFromClient(data.bytes(), new PlatformPlayer(player), new PlatformWorld(player.level()));
        }
    }

    @Override
    public boolean sendToServer(byte[] data) {
        return ClientNetwork.send(() -> channel.send(new Data(data), PacketDistributor.SERVER.noArg()));
    }

    @Override
    public boolean sendToPlayer(CrossPlayer player, byte[] data) {
        if (!(((PlatformPlayer) player).player() instanceof ServerPlayer target) || !onServerThread()) {
            return false;
        }
        channel.send(new Data(data), PacketDistributor.PLAYER.with(target));
        return true;
    }

    @Override
    public boolean sendToAll(byte[] data) {
        if (!onServerThread()) {
            return false;
        }
        channel.send(new Data(data), PacketDistributor.ALL.noArg());
        return true;
    }

    /** シングルプレイでは、クライアントのスレッドからもサーバーが見えるので、スレッドで確かめる。 */
    private static boolean onServerThread() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null && server.isSameThread();
    }
}
