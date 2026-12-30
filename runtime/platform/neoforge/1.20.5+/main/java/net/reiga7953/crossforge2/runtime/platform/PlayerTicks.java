package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** プレイヤーの定期の処理。 */
final class PlayerTicks {
    private PlayerTicks() {
    }

    static void listen() {
        NeoForge.EVENT_BUS.addListener(PlayerTicks::tick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> CrossForgeRuntime.get().forgetPlayers());
    }

    private static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && CrossForgeRuntime.get().hasPlayerIntervals()) {
            CrossForgeRuntime.get().playerTick(new PlatformWorld(Levels.of(player)), new PlatformPlayer(player), player.tickCount);
        }
    }
}
