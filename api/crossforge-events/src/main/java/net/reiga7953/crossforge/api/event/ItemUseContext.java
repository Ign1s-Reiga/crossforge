package net.reiga7953.crossforge.api.event;

import net.reiga7953.crossforge.api.item.CrossItemStack;
import net.reiga7953.crossforge.api.world.CrossPlayer;
import net.reiga7953.crossforge.api.world.CrossWorld;

/** アイテムを右クリックで使ったときの文脈。 */
public interface ItemUseContext {
    CrossPlayer player();

    CrossItemStack stack();

    Hand hand();

    CrossWorld world();

    /** 論理クライアント側で呼ばれているかどうか。 */
    boolean isClientWorld();
}
