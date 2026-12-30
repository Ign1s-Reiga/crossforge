package net.reiga7953.crossforge2.api.entity;

import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;

/** アイテムを手に持って、生き物を右クリックしたときの文脈。 */
public interface LivingUseContext {
    CrossPlayer player();

    /** 右クリックされた生き物。 */
    CrossLiving target();

    /** 手に持っている実物。クリエイティブモードでも、書いたデータは残る。 */
    CrossItemStack stack();

    Hand hand();

    CrossWorld world();

    /** 論理クライアント側で呼ばれているかどうか。 */
    boolean isClientWorld();
}
