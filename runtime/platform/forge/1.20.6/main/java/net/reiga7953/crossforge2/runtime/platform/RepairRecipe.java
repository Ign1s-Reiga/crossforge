package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * 2 つを合わせるバニラの修理を、クラフトで傷む道具と、性能がデータで決まる道具でだけできないようにしたもの。{@code data/minecraft/recipes/repair_item.json} で差し替える。
 * この版の Forge には、アイテムごとに止める設定が無い。止めないと、クラフトで傷む道具は、合わせた 2 つも残って増える。
 */
final class RepairRecipe extends RepairItemRecipe {
    static final RecipeSerializer<RepairRecipe> SERIALIZER = new SimpleCraftingRecipeSerializer<>(RepairRecipe::new);

    private RepairRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        for (ItemStack stack : input.getItems()) {
            if (GearTool.core(stack) != null || stack.getItem() instanceof WornItem item && item.def.isDamagedByCrafting()) {
                return false;
            }
        }
        return super.matches(input, level);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
