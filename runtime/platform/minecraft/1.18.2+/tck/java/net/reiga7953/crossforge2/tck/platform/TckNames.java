package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.stream.Stream;

/** レジストリとタグの調べ方。1.18.2 で変わった。 */
final class TckNames {
    private TckNames() {
    }

    static Stream<Registry<?>> registries(MinecraftServer server) {
        return server.registryAccess().registries().map(registry -> registry.value());
    }

    /** @return ブロックかアイテムに付いているタグの ID。ほかのものには付いていないことにする */
    static Stream<String> tags(Object entry) {
        Stream<? extends TagKey<?>> tags = entry instanceof Block block ? block.builtInRegistryHolder().tags()
                : entry instanceof Item item ? item.builtInRegistryHolder().tags() : Stream.empty();
        return tags.map(tag -> tag.location().toString());
    }
}
