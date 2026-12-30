package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.crafting.FurnaceRecipe;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.common.crafting.VanillaRecipeTypes;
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
        IInventory container = new InventoryBasic(new TextComponentString(""), 1);
        container.setInventorySlotContents(0, ((PlatformStack) input).stack());
        FurnaceRecipe recipe = level.getRecipeManager().getRecipe(container, level, VanillaRecipeTypes.SMELTING);
        return recipe == null ? Optional.empty() : Optional.of(
                new Smelting(id(recipe.getId()), new PlatformStack(recipe.getCraftingResult(container)), recipe.getCookingTime()));
    }

    @Override
    public int burnTime(CrossItemStack stack) {
        return LoaderHooks.burnTime(((PlatformStack) stack).stack());
    }

    @Override
    public Set<Id> itemsInTag(Id tag) {
        Set<Id> items = new HashSet<>();
        for (Item item : ItemTags.getCollection().getOrCreate(Locations.of(tag)).getAllElements()) {
            items.add(id(ForgeRegistries.ITEMS.getKey(item)));
        }
        return items;
    }

    private static Id id(ResourceLocation location) {
        return Id.of(location.getNamespace(), location.getPath());
    }
}
