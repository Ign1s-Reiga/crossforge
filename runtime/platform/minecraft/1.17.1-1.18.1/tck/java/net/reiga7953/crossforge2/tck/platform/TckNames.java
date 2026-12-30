package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

/** レジストリとタグの調べ方。1.18.2 で変わった。 */
final class TckNames {
    private TckNames() {
    }

    static Stream<? extends Registry<?>> registries(MinecraftServer server) {
        return Registry.REGISTRY.stream();
    }

    /** @return ブロックかアイテムに付いているタグの ID。ほかのものには付いていないことにする */
    static Stream<String> tags(Object entry) {
        Collection<ResourceLocation> tags = entry instanceof Block block ? BlockTags.getAllTags().getMatchingTags(block)
                : entry instanceof Item item ? ItemTags.getAllTags().getMatchingTags(item) : List.of();
        return tags.stream().map(ResourceLocation::toString);
    }
}
