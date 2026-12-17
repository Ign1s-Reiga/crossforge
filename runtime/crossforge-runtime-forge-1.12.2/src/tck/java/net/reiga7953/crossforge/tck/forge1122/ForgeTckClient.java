package net.reiga7953.crossforge.tck.forge1122;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.reiga7953.crossforge.tck.TckMod;
import net.reiga7953.crossforge.tck.TckNetwork;

/** 通信の適合性テストの、クライアント側。ワールドに入ったら手順を始める。 */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = TckMod.MOD_ID)
public final class ForgeTckClient {
    private static boolean started;

    private ForgeTckClient() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        if (!started && event.phase == TickEvent.Phase.END && client.player != null) {
            started = true;
            TckNetwork.quit = client::shutdown;
            TckNetwork.start();
        }
    }
}
