package dev.crossforge.api.event;

import dev.crossforge.api.item.CrossItemStack;
import dev.crossforge.api.world.CrossPlayer;
import dev.crossforge.api.world.CrossWorld;

/** アイテムを右クリックで使ったときの文脈。 */
public interface ItemUseContext {
    CrossPlayer player();

    CrossItemStack stack();

    Hand hand();

    CrossWorld world();

    /** 論理クライアント側で呼ばれているかどうか。 */
    boolean isClientWorld();
}
