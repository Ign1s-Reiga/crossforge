package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.reiga7953.crossforge2.tck.TckMod;
import net.reiga7953.crossforge2.tck.TckNetwork;

/** 通信の適合性テストの、クライアント側。ワールドに入ったら手順を進める。 */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = TckMod.MOD_ID)
public final class PlatformTckClient {
    private PlatformTckClient() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        if (event.phase == TickEvent.Phase.END && client.player != null) {
            TckNetwork.clientTick(() -> new PlatformTckGame(client));
        }
    }
}
