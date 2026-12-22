package net.reiga7953.crossforge2.tck.neoforge1211;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.reiga7953.crossforge2.tck.TckMod;
import net.reiga7953.crossforge2.tck.TckNetwork;

/** 通信の適合性テストの、クライアント側。ワールドに入ったら手順を始める。 */
@EventBusSubscriber(value = Dist.CLIENT, modid = TckMod.MOD_ID)
public final class NeoForgeTckClient {
    private static boolean started;

    private NeoForgeTckClient() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        if (!started && client.player != null) {
            started = true;
            TckNetwork.quit = client::stop;
            TckNetwork.start();
        }
    }
}
