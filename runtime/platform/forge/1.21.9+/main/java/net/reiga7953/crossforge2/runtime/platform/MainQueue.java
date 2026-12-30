package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.PacketListener;
import net.minecraft.network.PacketProcessor;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * 届いたメッセージの処理を、バニラのパケットと同じ順にメインスレッドで呼ぶ。
 *
 * <p>バニラのパケットは専用の列（{@code PacketProcessor}）で待つ。Forge の {@code enqueueWork} は別の列に入れるので、
 * 枠のクリックのすぐあとに押したボタンが、クリックより先に処理されることがある。26.4 からのサーバーは、
 * Forge に渡す前にこの列で待たせるので、もう 1 度は並べない。
 */
final class MainQueue {
    private MainQueue() {
    }

    static void add(CustomPayloadEvent.Context ctx, Runnable task) {
        if (ctx.isClientSide()) {
            ClientQueue.add(ctx.getConnection().getPacketListener(), task);
            return;
        }
        ServerPlayer player = ctx.getSender();
        if (player != null) {
            PacketProcessor queue = player.level().getServer().packetProcessor();
            if (queue.isSameThread()) {
                task.run();
            } else {
                queue.scheduleIfPossible(player.connection, new Task<>(task));
            }
        }
    }

    /** 列に入れるためだけのパケット。送らない。 */
    record Task<T extends PacketListener>(Runnable task) implements Packet<T> {
        @Override
        public PacketType<Task<T>> type() {
            return new PacketType<>(PacketFlow.SERVERBOUND, Locations.of("crossforge2", "message"));
        }

        @Override
        public void handle(T listener) {
            task.run();
        }
    }
}
