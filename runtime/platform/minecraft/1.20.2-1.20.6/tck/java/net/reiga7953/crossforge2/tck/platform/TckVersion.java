package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/** {@link PlatformTck} のうち、Minecraft の版で書き方が変わるところ。 */
final class TckVersion {
    private TckVersion() {
    }

    static ResourceLocation id(String id) {
        return new ResourceLocation(id);
    }

    static Item.Properties itemProperties(String id) {
        return new Item.Properties();
    }

    static String name(SoundEvent sound) {
        return sound.getLocation().toString();
    }

    static CompoundTag save(Player player) {
        return player.saveWithoutId(new CompoundTag());
    }

    static void load(Player player, CompoundTag saved) {
        player.load(saved);
    }

    static CompoundTag child(CompoundTag tag, String name) {
        return tag.getCompound(name);
    }

    static boolean hasItems(TagKey<Item> tag) {
        return BuiltInRegistries.ITEM.getTag(tag).filter(items -> items.size() > 0).isPresent();
    }
}
