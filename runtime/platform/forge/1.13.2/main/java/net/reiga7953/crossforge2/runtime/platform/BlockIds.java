package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.registry.IRegistry;
import net.reiga7953.crossforge2.api.Id;

/** 登録済みのブロックと ID の対応。 */
final class BlockIds {
    private BlockIds() {
    }

    static Id of(Block block) {
        ResourceLocation id = IRegistry.field_212618_g.getKey(block);
        return Id.of(id.getNamespace(), id.getPath());
    }

    static Block find(Id id) {
        ResourceLocation name = Locations.of(id);
        // 無い ID で get を呼ぶと、空気が返る
        if (!IRegistry.field_212618_g.func_212607_c(name)) {
            throw new IllegalArgumentException("このゲームに無いブロックです: " + id);
        }
        return IRegistry.field_212618_g.get(name);
    }
}
