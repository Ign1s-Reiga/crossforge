package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.reiga7953.crossforge2.api.Id;

import java.util.List;
import java.util.Optional;

/** {@link PlatformTckHost} のうち、アイテムのデータと、作業台への渡し方。 */
final class TckStacks {
    private TckStacks() {
    }

    /** アイテムのデータは NBT にある。 */
    static String data(ItemStack stack, Id component) {
        CompoundTag data = stack.getTagElement("crossforge2");
        Tag value = data == null ? null : data.get(component.toString());
        return value == null ? "missing" : value.getAsString();
    }

    /** データが何も付いていないか。 */
    static boolean isPlain(ItemStack stack) {
        return ItemStack.isSameItemSameTags(stack, new ItemStack(stack.getItem()));
    }

    static Optional<ItemStack> craft(ServerLevel level, List<ItemStack> grid) {
        CraftingContainer input = TckGrid.create(new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player who, int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player who) {
                return false;
            }
        });
        for (int i = 0; i < grid.size(); i++) {
            input.setItem(i, grid.get(i));
        }
        return level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess()));
    }
}
