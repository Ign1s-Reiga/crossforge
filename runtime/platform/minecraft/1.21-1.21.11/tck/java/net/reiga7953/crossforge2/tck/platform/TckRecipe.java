package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;

/** レシピの結果の作り方。26.1 で、レジストリを渡さなくなった。 */
final class TckRecipe {
    private TckRecipe() {
    }

    static ItemStack assemble(CraftingRecipe recipe, CraftingInput input, ServerLevel level) {
        return recipe.assemble(input, level.registryAccess());
    }
}
