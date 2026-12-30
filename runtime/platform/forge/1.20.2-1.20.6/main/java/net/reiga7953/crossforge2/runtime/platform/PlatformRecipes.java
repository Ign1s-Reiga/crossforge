package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.RecipeBackend;

import java.util.Optional;
import java.util.Set;

final class PlatformRecipes implements RecipeBackend {
    PlatformRecipes() {
        if (FMLEnvironment.dist.isClient()) {
            ClientFuels.listen();
        }
    }

    @Override
    public Optional<Smelting> smelting(CrossWorld world, CrossItemStack input) {
        Level level = ((PlatformWorld) world).level();
        Container container = new SimpleContainer(((PlatformStack) input).stack());
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, container, level).map(recipe -> {
            var id = recipe.id();
            return new Smelting(Id.of(id.getNamespace(), id.getPath()),
                    new PlatformStack(SmeltingResult.of(recipe.value(), container, level)), recipe.value().getCookingTime());
        });
    }

    @Override
    public int burnTime(CrossItemStack stack) {
        return ForgeHooks.getBurnTime(((PlatformStack) stack).stack(), RecipeType.SMELTING);
    }

    @Override
    public Set<Id> itemsInTag(Id tag) {
        return ItemTags.itemsIn(tag);
    }
}
