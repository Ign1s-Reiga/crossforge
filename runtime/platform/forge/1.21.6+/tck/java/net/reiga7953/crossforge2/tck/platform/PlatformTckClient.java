package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.reiga7953.crossforge2.tck.TckMod;
import net.reiga7953.crossforge2.tck.TckNetwork;

/** 通信の適合性テストの、クライアント側。ワールドに入ったら手順を進める。 */
@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = TckMod.MOD_ID)
public final class PlatformTckClient {
    private PlatformTckClient() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            TckNetwork.clientTick(() -> new PlatformTckGame(client));
        }
    }
}
