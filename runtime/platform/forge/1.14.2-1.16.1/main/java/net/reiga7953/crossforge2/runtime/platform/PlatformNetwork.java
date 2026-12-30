package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import net.minecraftforge.fml.server.ServerLifecycleHooks;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.NetworkBackend;

import java.util.function.Supplier;

/** Forge のチャンネル 1 本でバイト列を運ぶ。届いたときは通信用のスレッドなので、メインスレッドに移す。 */
final class PlatformNetwork implements NetworkBackend {
    /** クライアントから送れる、Minecraft の上限。 */
    private static final int MAX_BYTES = 32767;

    static final class Data {
        private final byte[] bytes;

        Data(byte[] bytes) {
            this.bytes = bytes;
        }

        byte[] bytes() {
            return bytes;
        }
    }

    private final SimpleChannel channel = NetworkRegistry.newSimpleChannel(new ResourceLocation("crossforge2", "message"), () -> "1", "1"::equals, "1"::equals);

    PlatformNetwork() {
        channel.registerMessage(0, Data.class, (data, out) -> out.writeByteArray(data.bytes()), in -> new Data(in.readByteArray(MAX_BYTES)), this::receive);
    }

    private void receive(Data data, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.setPacketHandled(true);
        if (ctx.getDirection().getReceptionSide() == LogicalSide.SERVER) {
            ServerPlayerEntity player = ctx.getSender();
            ctx.enqueueWork(() -> {
                if (player != null) {
                    CrossForgeRuntime.get().receiveFromClient(data.bytes(), new PlatformPlayer(player), new PlatformWorld(player.world));
                }
            });
        } else {
            ctx.enqueueWork(() -> ClientNetwork.receive(data.bytes()));
        }
    }

    @Override
    public boolean sendToServer(byte[] data) {
        return ClientNetwork.send(channel, new Data(data));
    }

    @Override
    public boolean sendToPlayer(CrossPlayer player, byte[] data) {
        PlayerEntity target = ((PlatformPlayer) player).player();
        if (!(target instanceof ServerPlayerEntity) || !onServerThread()) {
            return false;
        }
        channel.send(PacketDistributor.PLAYER.with(() -> (ServerPlayerEntity) target), new Data(data));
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
    private static boolean onServerThread() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null && server.isOnExecutionThread();
    }
}
