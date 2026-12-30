package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.crafting.IRecipeType;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.registries.ForgeRegistries;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.RecipeBackend;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

final class PlatformRecipes implements RecipeBackend {
    @Override
    public Optional<Smelting> smelting(CrossWorld world, CrossItemStack input) {
        World level = ((PlatformWorld) world).level();
        IInventory container = new Inventory(((PlatformStack) input).stack());
        return level.getRecipeManager().getRecipeFor(IRecipeType.SMELTING, container, level).map(recipe ->
                new Smelting(id(recipe.getId()), new PlatformStack(recipe.assemble(container)), recipe.getCookingTime()));
    }

    @Override
    public int burnTime(CrossItemStack stack) {
        return LoaderHooks.burnTime(((PlatformStack) stack).stack());
    }

    @Override
    public Set<Id> itemsInTag(Id tag) {
        Set<Id> items = new HashSet<>();
        for (Item item : ItemTags.getAllTags().getTagOrEmpty(Locations.of(tag)).getValues()) {
            items.add(id(ForgeRegistries.ITEMS.getKey(item)));
        }
        return items;
    }

    private static Id id(ResourceLocation location) {
        return Id.of(location.getNamespace(), location.getPath());
    }
}
