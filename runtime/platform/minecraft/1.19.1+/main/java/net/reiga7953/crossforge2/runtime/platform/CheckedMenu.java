package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

/** クリックを受けてよいかを調べるメニュー。1.19.1 からは、バニラのサーバーが調べる。 */
abstract class CheckedMenu extends AbstractContainerMenu {
    CheckedMenu(MenuType<?> type, int id) {
        super(type, id);
    }
}
