package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.reiga7953.crossforge2.api.Id;

import java.util.List;
import java.util.Optional;

/** {@link PlatformTckHost} のうち、アイテムのデータと、作業台への渡し方。 */
final class TckStacks {
    private TckStacks() {
    }

    static String data(ItemStack stack, Id component) {
        return BuiltInRegistries.DATA_COMPONENT_TYPE.getOptional(TckVersion.id(component.toString()))
                .map(type -> (Object) stack.get(type))
                .map(Object::toString).orElse("missing");
    }

    /** データが何も付いていないか。 */
    static boolean isPlain(ItemStack stack) {
        return ItemStack.isSameItemSameComponents(stack, new ItemStack(stack.getItem()));
    }

    static Optional<ItemStack> craft(ServerLevel level, List<ItemStack> grid) {
        CraftingInput input = CraftingInput.of(3, 3, grid);
        return level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> TckVersion.assemble(recipe.value(), input, level));
    }
}
