package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.inventory.container.ContainerType;
import net.reiga7953.crossforge2.spi.ScreenLayout;

/** MOD が定義した 1 種類の画面。 */
final class ScreenKind {
    final ScreenLayout layout;
    /** クライアントで開くときの作り方を持つ。サーバー側の {@link CrossForgeMenu} は {@link PlatformScreens#open} が作る。 */
    final ContainerType<CrossForgeMenu> type = new ContainerType<>((id, inventory) -> new CrossForgeMenu(this, id, inventory, null));

    ScreenKind(ScreenLayout layout) {
        this.layout = layout;
    }
}
