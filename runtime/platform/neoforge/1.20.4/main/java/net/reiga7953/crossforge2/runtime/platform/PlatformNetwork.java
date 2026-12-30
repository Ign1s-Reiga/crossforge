package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent;
import net.neoforged.neoforge.network.handling.PlayPayloadContext;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.NetworkBackend;

import java.util.function.Consumer;

/** NeoForge の payload 1 種類でバイト列を運ぶ。届いたときは通信用のスレッドなので、メインスレッドに移す。 */
final class PlatformNetwork implements NetworkBackend {
    /** クライアントから送れる、Minecraft の上限。 */
    private static final int MAX_BYTES = 32767;

    private record Data(byte[] bytes) implements CustomPacketPayload {
        private static final ResourceLocation ID = Locations.of("crossforge2", "message");

        Data(FriendlyByteBuf in) {
            this(in.readByteArray(MAX_BYTES));
        }

        @Override
        public void write(FriendlyByteBuf out) {
            out.writeByteArray(bytes);
        }

        @Override
        public ResourceLocation id() {
            return ID;
        }
    }

    void register(RegisterPayloadHandlerEvent event) {
        event.registrar("crossforge2").versioned("1").play(Data.ID, Data::new, handlers -> handlers
                .server((data, ctx) -> receive(ctx, player ->
                        CrossForgeRuntime.get().receiveFromClient(data.bytes(), new PlatformPlayer(player), new PlatformWorld(player.level()))))
                .client((data, ctx) -> receive(ctx, player ->
                        CrossForgeRuntime.get().receiveFromServer(data.bytes(), new PlatformPlayer(player), new PlatformWorld(player.level())))));
    }

    private static void receive(PlayPayloadContext ctx, Consumer<Player> handler) {
        ctx.workHandler().execute(() -> ctx.player().ifPresent(handler));
    }

    @Override
    public boolean sendToServer(byte[] data) {
        return ClientNetwork.send(new Data(data));
    }

    @Override
    public boolean sendToPlayer(CrossPlayer player, byte[] data) {
        if (!(((PlatformPlayer) player).player() instanceof ServerPlayer target) || !onServerThread()) {
            return false;
        }
        PacketDistributor.PLAYER.with(target).send(new Data(data));
        return true;
    }

    @Override
    public boolean sendToAll(byte[] data) {
        if (!onServerThread()) {
            return false;
        }
        PacketDistributor.ALL.noArg().send(new Data(data));
        return true;
    }

    /** シングルプレイでは、クライアントのスレッドからもサーバーが見えるので、スレッドで確かめる。 */
    private static boolean onServerThread() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null && server.isSameThread();
    }
}
