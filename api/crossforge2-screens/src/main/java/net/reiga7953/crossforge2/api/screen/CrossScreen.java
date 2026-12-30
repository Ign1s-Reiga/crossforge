package net.reiga7953.crossforge2.api.screen;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

/** 登録済みの画面。 */
public interface CrossScreen {
    Id id();

    /**
     * プレイヤーに画面を開く。サーバー側で呼ぶ。
     *
     * @param pos ブロックエンティティの場所。プレイヤーと同じワールドで、8 ブロック以内
     * @return 開けなければ false
     */
    boolean open(CrossPlayer player, BlockPosition pos);
}
