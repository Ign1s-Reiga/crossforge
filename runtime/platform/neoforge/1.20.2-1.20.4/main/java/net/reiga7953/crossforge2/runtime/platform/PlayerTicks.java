package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** プレイヤーの定期の処理。 */
final class PlayerTicks {
    private PlayerTicks() {
    }

    static void listen() {
        NeoForge.EVENT_BUS.addListener(PlayerTicks::tick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> CrossForgeRuntime.get().forgetPlayers());
    }

    private static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && CrossForgeRuntime.get().hasPlayerIntervals()) {
            CrossForgeRuntime.get().playerTick(new PlatformWorld(Levels.of(player)), new PlatformPlayer(player), player.tickCount);
        }
    }
}
