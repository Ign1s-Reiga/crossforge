package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** プレイヤーの定期の処理。 */
final class PlayerTicks {
    private PlayerTicks() {
    }

    static void listen() {
        TickEvent.PlayerTickEvent.Post.BUS.addListener(PlayerTicks::tick);
        ServerStoppedEvent.BUS.addListener(event -> CrossForgeRuntime.get().forgetPlayers());
    }

    private static void tick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer player && CrossForgeRuntime.get().hasPlayerIntervals()) {
            CrossForgeRuntime.get().playerTick(new PlatformWorld(Levels.of(player)), new PlatformPlayer(player), player.tickCount);
        }
    }
}
