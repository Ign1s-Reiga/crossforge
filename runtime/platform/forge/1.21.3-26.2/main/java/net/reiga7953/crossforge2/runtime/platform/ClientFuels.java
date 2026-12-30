package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

/** クライアント専用。サーバーではこのクラス自体が読み込まれない。 */
final class ClientFuels {
    private ClientFuels() {
    }

    /** 接続したサーバーから届いた燃料の一覧で調べる。ワールドに入っていなければ 0。 */
    static int burnTime(ItemStack stack) {
        Minecraft game = Minecraft.getInstance();
        return game.level == null ? 0 : game.level.fuelValues().burnDuration(stack, RecipeType.SMELTING);
    }
}
