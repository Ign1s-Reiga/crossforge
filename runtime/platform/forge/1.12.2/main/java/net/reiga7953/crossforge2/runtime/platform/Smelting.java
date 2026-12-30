package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.OreDictionary;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.runtime.SmeltingRecipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** この版のかまどのレシピにはデータファイルが無いので、MOD の JAR に入っている一覧から登録する。 */
final class Smelting {
    private Smelting() {
    }

    static void register(SmeltingRecipe recipe, PlatformBackend backend) {
        Optional<ItemStack> result = PlatformStack.find(recipe.result(), 1);
        List<ItemStack> inputs = new ArrayList<>();
        recipe.ingredients().forEach(ingredient -> inputs.addAll(inputs(ingredient)));
        if (!result.isPresent() || inputs.isEmpty()) {
            backend.warn("かまどのレシピ " + recipe.recipe() + " の " + (result.isPresent() ? recipe.ingredients() : recipe.result())
                    + " に当たるアイテムが無いので、このレシピは使えません");
            return;
        }
        inputs.forEach(input -> GameRegistry.addSmelting(input, result.get(), recipe.experience()));
    }

    private static List<ItemStack> inputs(Id ingredient) {
        List<ItemStack> inputs = new ArrayList<>();
        if (ingredient.namespace().equals("ore")) {
            for (String name : OreDictionary.getOreNames()) {
                if (name.equalsIgnoreCase(ingredient.path())) {
                    inputs.addAll(OreDictionary.getOres(name));
                }
            }
            return inputs;
        }
        // 種類を分けていないアイテムのメタデータ値は耐久の減りなので、減っていても受け付ける
        PlatformStack.find(ingredient, 1).ifPresent(stack -> inputs.add(stack.getHasSubtypes() ? stack
                : new ItemStack(stack.getItem(), 1, OreDictionary.WILDCARD_VALUE)));
        return inputs;
    }
}
