package net.reiga7953.crossforge2.tck.platform;

import io.netty.channel.Channel;
import io.netty.channel.nio.AbstractNioChannel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.reiga7953.crossforge2.tck.TckMod;

import java.io.IOException;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.nio.channels.SelectionKey;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * 接続を始めたときに Netty の読み取りが止まったままになることがある（設計書 25 章「1.20.1 の実装」）ので、そのときだけつなぎ直す。
 * 止まったのは、autoRead が true なのに、selector が読み取りを待っていない状態が続くことで見分ける。
 * 切断されたときは ConnectScreen でなくなるので、つなぎ直さない。
 */
@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = TckMod.MOD_ID)
public final class TckReconnect {
    private static final long LIMIT_NANOS = 10_000_000_000L;
    private static final int MAX = 3;

    private static int count = -1;
    /** 読み取りが止まって見えはじめた時刻。止まって見えないときは 0。 */
    private static long since;

    private TckReconnect() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) throws IOException, ReflectiveOperationException {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (count < 0) {
            record(0);
        }
        Minecraft client = Minecraft.getInstance();
        Connection connection = client.screen instanceof ConnectScreen screen ? connection(screen) : null;
        if (connection == null || count == MAX || !stalled(connection.channel())) {
            since = 0;
            return;
        }
        long now = System.nanoTime();
        if (since == 0) {
            since = now;
        } else if (now - since > LIMIT_NANOS) {
            since = 0;
            record(count + 1);
            System.out.println("[crossforge-tck] 受信が止まったままなので、つなぎ直します（" + count + " 回目）");
            String address = "127.0.0.1:" + ((InetSocketAddress) connection.getRemoteAddress()).getPort();
            connection.disconnect(Component.literal("適合性テストがつなぎ直します"));
            client.setScreen(new TitleScreen());
            ConnectScreen.startConnecting(client.screen, client, ServerAddress.parseString(address), new ServerData("tck", address, false), false);
        }
    }

    private static boolean stalled(Channel channel) throws ReflectiveOperationException {
        if (!(channel instanceof AbstractNioChannel) || !channel.isActive() || !channel.config().isAutoRead()) {
            return false;
        }
        Field field = AbstractNioChannel.class.getDeclaredField("selectionKey");
        field.setAccessible(true);
        SelectionKey key = (SelectionKey) field.get(channel);
        return key != null && key.isValid() && (key.interestOps() & SelectionKey.OP_READ) == 0;
    }

    /** ConnectScreen の接続は公開されていない。名前は環境で変わるので、型で探す。 */
    private static Connection connection(ConnectScreen screen) throws ReflectiveOperationException {
        for (Field field : ConnectScreen.class.getDeclaredFields()) {
            if (field.getType() == Connection.class) {
                field.setAccessible(true);
                return (Connection) field.get(screen);
            }
        }
        throw new NoSuchFieldException("ConnectScreen に Connection のフィールドがありません");
    }

    /** 検査の合否には使わない。作業フォルダは build/（ターゲット）/tck/client。 */
    private static void record(int value) throws IOException {
        count = value;
        Files.writeString(Paths.get("reconnects.txt"), value + "\n");
    }
}
