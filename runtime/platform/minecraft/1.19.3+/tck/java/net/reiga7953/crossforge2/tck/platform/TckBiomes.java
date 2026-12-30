package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.server.level.ServerLevel;

import java.util.List;
import java.util.function.Supplier;

/** 名前を指定したバイオームの湧き。1.19.3 からは、コマンドでバイオームを変えられる。 */
final class TckBiomes {
    private TckBiomes() {
    }

    /** @param changed コマンドで変えてから調べた結果 */
    static List<String> creatures(ServerLevel level, String biome, Supplier<List<String>> changed) {
        return changed.get();
    }
}
