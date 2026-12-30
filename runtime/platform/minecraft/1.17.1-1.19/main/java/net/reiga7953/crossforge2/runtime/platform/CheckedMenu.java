package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;

/** クリックを受けてよいかを調べるメニュー。1.19 までのサーバーは、開いたままでよいかを調べない。1.18.1 までは、枠の番号も調べない。 */
abstract class CheckedMenu extends AbstractContainerMenu {
    CheckedMenu(MenuType<?> type, int id) {
        super(type, id);
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        // -999 は画面の外
        if (stillValid(player) && slot < slots.size() && (slot >= 0 || slot == -999)) {
            super.clicked(slot, button, type, player);
        }
    }
}
