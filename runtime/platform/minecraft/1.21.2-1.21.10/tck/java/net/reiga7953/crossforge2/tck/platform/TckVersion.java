package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;

/** {@link PlatformTck} のうち、Minecraft の版で書き方が変わるところ。 */
final class TckVersion {
    private TckVersion() {
    }

    static ResourceLocation id(String id) {
        return ResourceLocation.parse(id);
    }

    static Item.Properties itemProperties(String id) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(id)));
    }

    static String name(SoundEvent sound) {
        return sound.location().toString();
    }

    static CompoundTag save(Player player) {
        return TckSaves.save(player);
    }

    static void load(Player player, CompoundTag saved) {
        TckSaves.load(player, saved);
    }

    static CompoundTag child(CompoundTag tag, String name) {
        return tag.get(name) instanceof CompoundTag child ? child : new CompoundTag();
    }

    static ItemStack assemble(CraftingRecipe recipe, CraftingInput input, ServerLevel level) {
        return TckRecipe.assemble(recipe, input, level);
    }

    static boolean hasItems(TagKey<Item> tag) {
        return BuiltInRegistries.ITEM.get(tag).filter(items -> items.size() > 0).isPresent();
    }
}
