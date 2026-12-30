package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.reiga7953.crossforge2.api.Id;

/** 登録済みのブロックと ID の対応。 */
final class BlockIds {
    private BlockIds() {
    }

    static Id of(Block block) {
        var id = BuiltInRegistries.BLOCK.getKey(block);
        return Id.of(id.getNamespace(), id.getPath());
    }

    static Block find(Id id) {
        return BuiltInRegistries.BLOCK.getOptional(Locations.of(id))
                .orElseThrow(() -> new IllegalArgumentException("このゲームに無いブロックです: " + id));
    }
}
