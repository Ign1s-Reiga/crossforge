package net.reiga7953.crossforge2.api.world;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Requires;

/**
 * ワールドへの窓口。イベント 1 回の範囲でだけ有効で、保持してはいけない。
 */
public interface CrossWorld {
    /** 論理クライアント側のワールドかどうか。 */
    boolean isClient();

    /** 周囲の全プレイヤーに再生する。サーバー側で呼ぶ。クライアント側で呼んでも何も鳴らない。 */
    @Requires("sound.play")
    void playSound(Position pos, Handle<CrossSound> sound, SoundCategory category, float volume, float pitch);
}
