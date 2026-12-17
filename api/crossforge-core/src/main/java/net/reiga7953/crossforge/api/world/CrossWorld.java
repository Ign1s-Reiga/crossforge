package net.reiga7953.crossforge.api.world;

import net.reiga7953.crossforge.api.Handle;
import net.reiga7953.crossforge.api.Requires;

/**
 * ワールドへの窓口。イベント 1 回の範囲でだけ有効で、保持してはいけない。
 */
public interface CrossWorld {
    /** 論理クライアント側のワールドかどうか。 */
    boolean isClient();

    /** サーバー側で呼ぶと、周囲の全プレイヤーに再生される。 */
    @Requires("sound.play")
    void playSound(Position pos, Handle<CrossSound> sound, SoundCategory category, float volume, float pitch);
}
