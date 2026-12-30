package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.event.network.CustomPayloadEvent;

/** 届いたメッセージの処理を、バニラのパケットと同じ順にメインスレッドで呼ぶ。 */
final class MainQueue {
    private MainQueue() {
    }

    static void add(CustomPayloadEvent.Context ctx, Runnable task) {
        ctx.enqueueWork(task);
    }
}
