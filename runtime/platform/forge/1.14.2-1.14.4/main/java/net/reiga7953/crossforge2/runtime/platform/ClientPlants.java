package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.eventbus.api.IEventBus;

/** クライアント専用。草花を透かす描き方は、1.14.4 までは {@link UsableBlock} が答えるので、何もしない。 */
final class ClientPlants {
    private ClientPlants() {
    }

    static void listen(IEventBus modBus) {
    }
}
