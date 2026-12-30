package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

final class MenuTypes {
    private MenuTypes() {
    }

    /** クライアントで開くときの作り方。サーバー側の {@link CrossForgeMenu} は {@link PlatformScreens#open} が作る。 */
    static MenuType<CrossForgeMenu> create(ScreenKind kind) {
        return new MenuType<>((id, inventory) -> new CrossForgeMenu(kind, id, inventory, null), FeatureFlags.DEFAULT_FLAGS);
    }
}
