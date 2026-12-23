package net.reiga7953.crossforge2.tck.forge1192;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.reiga7953.crossforge2.tck.TckMod;
import net.reiga7953.crossforge2.tck.TckNetwork;

/** 通信の適合性テストの、クライアント側。ワールドに入ったら手順を始める。 */
@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = TckMod.MOD_ID)
public final class ForgeTckClient {
    private static boolean started;

    private ForgeTckClient() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (event.phase == TickEvent.Phase.END && !started && client.player != null) {
            started = true;
            TckNetwork.quit = client::stop;
            TckNetwork.start();
        }
    }
}
