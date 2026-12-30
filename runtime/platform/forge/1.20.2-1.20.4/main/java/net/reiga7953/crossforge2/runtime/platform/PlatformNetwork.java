package net.reiga7953.crossforge2.runtime.platform;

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

/** Forge のチャンネル 1 本でバイト列を運ぶ。処理はメインスレッドで呼ばれる（consumerMainThread）。 */
final class PlatformNetwork implements NetworkBackend {
    /** クライアントから送れる、Minecraft の上限。 */
    private static final int MAX_BYTES = 32767;

    private record Data(byte[] bytes) {
    }

    private final SimpleChannel channel = ChannelBuilder.named(Locations.of("crossforge2", "message")).networkProtocolVersion(1).simpleChannel()
            .messageBuilder(Data.class).encoder((data, out) -> out.writeByteArray(data.bytes())).decoder(in -> new Data(in.readByteArray(MAX_BYTES)))
            .consumerMainThread(PlatformNetwork::receive).add();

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
