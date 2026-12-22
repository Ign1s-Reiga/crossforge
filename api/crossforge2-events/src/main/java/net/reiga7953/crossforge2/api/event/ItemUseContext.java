package net.reiga7953.crossforge2.api.event;

import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;

/** アイテムを右クリックで使ったときの文脈。 */
public interface ItemUseContext {
    CrossPlayer player();

    CrossItemStack stack();

    Hand hand();

    CrossWorld world();

    /** 論理クライアント側で呼ばれているかどうか。 */
    boolean isClientWorld();
}
