package net.reiga7953.crossforge2.api.worlddata;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossWorld;

/**
 * チャンクごとの値。ワールドと一緒に保存される。チャンクは読み込まず、読み込まれていないチャンクの値も読み書きできる。
 * 隣のチャンクの値は、x か z に 16 を足した場所を渡して読む。
 *
 * <p>{@link OwnerData} と同じく、サーバーのメインスレッドで、サーバー側のワールドを渡して使う。違えば CF2205 の例外になる。
 */
public interface ChunkData<T> {
    Id id();

    /** pos のあるチャンクの値。未設定なら既定値を返す。 */
    T get(CrossWorld world, BlockPosition pos);

    /** 既定値を入れると、記録を消す。触ったチャンクの分だけ保存が増え続けないように、戻った値には既定値を入れる。 */
    void set(CrossWorld world, BlockPosition pos, T value);
}
