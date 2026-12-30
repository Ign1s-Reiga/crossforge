package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.level.block.entity.BlockEntityType;

final class BlockEntityTypes {
    private BlockEntityTypes() {
    }

    static BlockEntityType<CrossForgeBlockEntity> create(BlockEntityKind kind) {
        return BlockEntityType.Builder.of((pos, state) -> new CrossForgeBlockEntity(kind, pos, state), kind.block).build(null);
    }
}
