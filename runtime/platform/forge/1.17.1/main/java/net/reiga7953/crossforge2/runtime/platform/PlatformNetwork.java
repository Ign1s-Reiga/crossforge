package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fmllegacy.network.NetworkEvent;
import net.minecraftforge.fmllegacy.network.NetworkRegistry;
import net.minecraftforge.fmllegacy.network.PacketDistributor;
import net.minecraftforge.fmllegacy.network.simple.SimpleChannel;
import net.minecraftforge.fmllegacy.server.ServerLifecycleHooks;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.NetworkBackend;

import java.util.function.Supplier;

/** Forge のチャンネル 1 本でバイト列を運ぶ。届いたときは通信用のスレッドなので、メインスレッドに移す。 */
final class PlatformNetwork implements NetworkBackend {
    /** クライアントから送れる、Minecraft の上限。 */
    private static final int MAX_BYTES = 32767;

    record Data(byte[] bytes) {
    }

    private final SimpleChannel channel = NetworkRegistry.newSimpleChannel(new ResourceLocation("crossforge2", "message"), () -> "1", "1"::equals, "1"::equals);

    PlatformNetwork() {
        channel.registerMessage(0, Data.class, (data, out) -> out.writeByteArray(data.bytes()), in -> new Data(in.readByteArray(MAX_BYTES)), this::receive);
    }

    private void receive(Data data, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.setPacketHandled(true);
        if (ctx.getDirection().getReceptionSide().isServer()) {
            ServerPlayer player = ctx.getSender();
            ctx.enqueueWork(() -> {
                if (player != null) {
                    CrossForgeRuntime.get().receiveFromClient(data.bytes(), new PlatformPlayer(player), new PlatformWorld(Levels.of(player)));
                }
            });
        } else {
            ctx.enqueueWork(() -> ClientNetwork.receive(data.bytes()));
        }
    }

    @Override
    public boolean sendToServer(byte[] data) {
        return ClientNetwork.send(() -> channel.sendToServer(new Data(data)));
    }

    @Override
    public boolean sendToPlayer(CrossPlayer player, byte[] data) {
        if (!(((PlatformPlayer) player).player() instanceof ServerPlayer target) || !onServerThread()) {
            return false;
        }
        channel.send(PacketDistributor.PLAYER.with(() -> target), new Data(data));
        return true;
    }

    @Override
    public boolean sendToAll(byte[] data) {
        if (!onServerThread()) {
            return false;
        }
        channel.send(PacketDistributor.ALL.noArg(), new Data(data));
        return true;
    }

    /** シングルプレイでは、クライアントのスレッドからもサーバーが見えるので、スレッドで確かめる。 */
    static boolean onServerThread() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null && server.isSameThread();
    }
}
