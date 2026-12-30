package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.inventory.MenuType;
import net.reiga7953.crossforge2.spi.ScreenLayout;

/** MOD が定義した 1 種類の画面。 */
final class ScreenKind {
    final ScreenLayout layout;
    /** ゲームに登録するまでは null。 */
    MenuType<CrossForgeMenu> type;

    ScreenKind(ScreenLayout layout) {
        this.layout = layout;
    }
}
