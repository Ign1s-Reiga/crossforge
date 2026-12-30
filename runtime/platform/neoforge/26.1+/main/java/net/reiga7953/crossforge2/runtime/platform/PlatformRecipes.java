package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.RecipeBackend;

import java.util.Optional;
import java.util.Set;

final class PlatformRecipes implements RecipeBackend {
    @Override
    public Optional<Smelting> smelting(CrossWorld world, CrossItemStack input) {
        ServerLevel level = (ServerLevel) ((PlatformWorld) world).level();
        SingleRecipeInput item = new SingleRecipeInput(((PlatformStack) input).stack());
        return level.recipeAccess().getRecipeFor(RecipeType.SMELTING, item, level).map(recipe -> {
            var id = recipe.id().identifier();
            return new Smelting(Id.of(id.getNamespace(), id.getPath()), new PlatformStack(recipe.value().assemble(item)), recipe.value().cookingTime());
        });
    }

    @Override
    public int burnTime(CrossItemStack stack) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        ItemStack fuel = ((PlatformStack) stack).stack();
        // ほかのサーバーに接続しただけのクライアントには、サーバーが無い
        return server != null ? FuelTime.of(server, fuel) : FMLEnvironment.getDist().isClient() ? ClientFuels.burnTime(fuel) : 0;
    }

    @Override
    public Set<Id> itemsInTag(Id tag) {
        return ItemTags.itemsIn(tag);
    }
}
