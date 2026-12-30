package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import net.minecraft.world.level.Level;

/**
 * 2 つを合わせるバニラの修理を、クラフトで傷む道具と、性能がデータで決まる道具でだけできないようにしたもの。{@code data/minecraft/recipe/repair_item.json} で差し替える。
 * この版の Forge には、アイテムごとに止める設定が無い。止めないと、クラフトで傷む道具は、合わせた 2 つも残って増える。
 */
final class RepairRecipe extends RepairItemRecipe {
    private static final RepairRecipe INSTANCE = new RepairRecipe();
    static final RecipeSerializer<RepairItemRecipe> SERIALIZER = new RecipeSerializer<>(MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE));

    private RepairRecipe() {
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        for (ItemStack stack : input.items()) {
            if (GearTool.core(stack) != null || stack.getItem() instanceof WornItem item && item.def.isDamagedByCrafting()) {
                return false;
            }
        }
        return super.matches(input, level);
    }

    @Override
    public RecipeSerializer<RepairItemRecipe> getSerializer() {
        return SERIALIZER;
    }
}
