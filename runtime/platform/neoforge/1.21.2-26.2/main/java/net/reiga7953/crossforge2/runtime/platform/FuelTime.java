package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

/** かまどで燃える時間。燃料の一覧はサーバーが持ち、データパックで変えられる（データマップの furnace_fuels）。 */
final class FuelTime {
    private FuelTime() {
    }

    static int of(MinecraftServer server, ItemStack stack) {
        return stack.getBurnTime(RecipeType.SMELTING, server.fuelValues());
    }
}
