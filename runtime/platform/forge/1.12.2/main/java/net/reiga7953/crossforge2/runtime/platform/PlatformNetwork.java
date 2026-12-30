package net.reiga7953.crossforge2.runtime.platform;

import io.netty.buffer.Unpooled;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLEventChannel;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.internal.FMLProxyPacket;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.NetworkBackend;

/** FML のイベントチャンネル 1 本でバイト列を運ぶ。届いたときは通信用のスレッドなので、メインスレッドに移す。 */
public final class PlatformNetwork implements NetworkBackend {
    private static final String CHANNEL = "crossforge2:message";

    private final FMLEventChannel channel = NetworkRegistry.INSTANCE.newEventDrivenChannel(CHANNEL);

    PlatformNetwork() {
        channel.register(this);
    }

    @SubscribeEvent
    public void onServerReceive(FMLNetworkEvent.ServerCustomPacketEvent event) {
        byte[] data = read(event.getPacket());
        EntityPlayerMP player = ((NetHandlerPlayServer) event.getHandler()).player;
        player.getServerWorld().addScheduledTask(() ->
                CrossForgeRuntime.get().receiveFromClient(data, new PlatformPlayer(player), new PlatformWorld(player.world)));
    }

    @SubscribeEvent
    public void onClientReceive(FMLNetworkEvent.ClientCustomPacketEvent event) {
        ClientNetwork.receive(read(event.getPacket()));
    }

    @Override
    public boolean sendToServer(byte[] data) {
        if (!ClientNetwork.isMainThread()) {
            return false;
        }
        channel.sendToServer(packet(data));
        return true;
    }

    @Override
    public boolean sendToPlayer(CrossPlayer player, byte[] data) {
        EntityPlayer target = ((PlatformPlayer) player).player();
        if (!(target instanceof EntityPlayerMP) || !onServerThread()) {
            return false;
        }
        channel.sendTo(packet(data), (EntityPlayerMP) target);
        return true;
    }

    @Override
    public boolean sendToAll(byte[] data) {
        if (!onServerThread()) {
            return false;
        }
        channel.sendToAll(packet(data));
        return true;
    }

    /** シングルプレイでは、クライアントのスレッドからもサーバーが見えるので、スレッドで確かめる。 */
    private static boolean onServerThread() {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        return server != null && server.isCallingFromMinecraftThread();
    }

    private static FMLProxyPacket packet(byte[] data) {
        return new FMLProxyPacket(new PacketBuffer(Unpooled.wrappedBuffer(data)), CHANNEL);
    }

    private static byte[] read(FMLProxyPacket packet) {
        byte[] data = new byte[packet.payload().readableBytes()];
        packet.payload().readBytes(data);
        return data;
    }
}
