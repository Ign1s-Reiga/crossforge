package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;

/** かまどのレシピの完成品。 */
final class SmeltingResult {
    private SmeltingResult() {
    }

    /** @return 新しいスタック */
    static ItemStack of(SmeltingRecipe recipe, Container input, Level level) {
        return recipe.assemble(input, level.registryAccess());
    }
}
