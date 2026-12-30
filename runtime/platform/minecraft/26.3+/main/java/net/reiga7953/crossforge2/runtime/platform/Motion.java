package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.player.Player;

final class Motion {
    private Motion() {
    }

    /** 変えた速さを、本人のクライアントにも送る。 */
    static void sync(Player player) {
        player.syncVelocity = true;
    }
}
