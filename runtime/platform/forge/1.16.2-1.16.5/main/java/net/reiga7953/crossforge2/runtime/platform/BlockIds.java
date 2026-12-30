package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.registry.Registry;
import net.reiga7953.crossforge2.api.Id;

/** 登録済みのブロックと ID の対応。 */
final class BlockIds {
    private BlockIds() {
    }

    static Id of(Block block) {
        ResourceLocation id = Registry.BLOCK.getKey(block);
        return Id.of(id.getNamespace(), id.getPath());
    }

    static Block find(Id id) {
        return Registry.BLOCK.getOptional(Locations.of(id))
                .orElseThrow(() -> new IllegalArgumentException("このゲームに無いブロックです: " + id));
    }
}
