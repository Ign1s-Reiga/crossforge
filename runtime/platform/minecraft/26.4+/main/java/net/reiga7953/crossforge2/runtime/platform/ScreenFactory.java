package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * クライアント専用。画面のレジストリは同じ値を 2 度受け付けないので、画面の種類ごとに別のオブジェクトを作る。
 * {@code CrossForgeScreen::new} は、同じ場所では毎回同じオブジェクトになる。
 */
final class ScreenFactory implements MenuScreens.ScreenConstructor<CrossForgeMenu, CrossForgeScreen> {
    @Override
    public CrossForgeScreen create(CrossForgeMenu menu, Inventory inventory, Component title) {
        return new CrossForgeScreen(menu, inventory, title);
    }
}
