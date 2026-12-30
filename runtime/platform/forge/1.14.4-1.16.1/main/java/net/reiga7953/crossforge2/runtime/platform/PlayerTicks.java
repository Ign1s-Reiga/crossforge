package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.event.server.FMLServerStoppedEvent;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** プレイヤーの定期の処理。 */
final class PlayerTicks {
    private PlayerTicks() {
    }

    static void listen() {
        MinecraftForge.EVENT_BUS.addListener(PlayerTicks::tick);
        MinecraftForge.EVENT_BUS.addListener((FMLServerStoppedEvent event) -> CrossForgeRuntime.get().forgetPlayers());
    }

    private static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayerEntity && CrossForgeRuntime.get().hasPlayerIntervals()) {
            CrossForgeRuntime.get().playerTick(new PlatformWorld(event.player.world), new PlatformPlayer(event.player), event.player.ticksExisted);
        }
    }
}
