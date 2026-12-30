package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;

/** {@link PlatformTck} のうち、Minecraft の版で書き方が変わるところ。 */
final class TckVersion {
    private TckVersion() {
    }

    static String name(Holder<SoundEvent> sound) {
        return sound.value().getLocation().toString();
    }

    static ItemStack assemble(CraftingRecipe recipe, CraftingContainer input, ServerLevel level) {
        return recipe.assemble(input, level.registryAccess());
    }

    static CompoundTag save(Player player) {
        return player.saveWithoutId(new CompoundTag());
    }

    static void load(Player player, CompoundTag saved) {
        player.load(saved);
    }
}
