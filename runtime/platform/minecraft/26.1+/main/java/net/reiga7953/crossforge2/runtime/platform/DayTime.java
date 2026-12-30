package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.level.Level;

/** オーバーワールドの時刻。26.1 で、時刻が次元から時計に移った。 */
final class DayTime {
    private DayTime() {
    }

    static long of(Level level) {
        return level.getOverworldClockTime();
    }
}
