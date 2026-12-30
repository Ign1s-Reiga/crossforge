package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

/** かまどで燃える時間。燃料の一覧はサーバーが持つ。Forge が足した、かまどの種類を渡すメソッドを使うので、MOD の変更も効く。 */
final class FuelTime {
    private FuelTime() {
    }

    static int of(MinecraftServer server, ItemStack stack) {
        return server.fuelValues().burnDuration(stack, RecipeType.SMELTING);
    }
}
