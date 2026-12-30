package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;

/** 受けているレッドストーンの強さの計算。ゲームの計算は、周りのブロックが読み込まれているかを調べないので、先に調べる。 */
public final class RedstoneInput {
    /** ゲームの中を調べる窓口。どれも、読み込みを起こさない。 */
    public interface Source {
        boolean isLoaded(int chunkX, int chunkZ);

        /** from のブロックが、side の反対側の隣に出している強さ。固いブロックなら、from の隣も調べてよい。 */
        int signal(BlockPosition from, Direction side);
    }

    private RedstoneInput() {
    }

    public static int power(BlockPosition pos, Source source) {
        int power = 0;
        for (Direction side : Direction.values()) {
            power = Math.max(power, power(pos, side, source));
        }
        return power;
    }

    /** side 側の隣から受けている強さ。 */
    public static int power(BlockPosition pos, Direction side, Source source) {
        BlockPosition from = pos.offset(side);
        return source.isLoaded(pos.x() >> 4, pos.z() >> 4) && isLoadedAround(from, source) ? Math.min(source.signal(from, side), 15) : 0;
    }

    private static boolean isLoadedAround(BlockPosition pos, Source source) {
        return source.isLoaded(pos.x() - 1 >> 4, pos.z() >> 4) && source.isLoaded(pos.x() + 1 >> 4, pos.z() >> 4)
                && source.isLoaded(pos.x() >> 4, pos.z() - 1 >> 4) && source.isLoaded(pos.x() >> 4, pos.z() + 1 >> 4);
    }
}
