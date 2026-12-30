package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.Set;

final class BlockEntityTypes {
    private BlockEntityTypes() {
    }

    static BlockEntityType<CrossForgeBlockEntity> create(BlockEntityKind kind) {
        return new BlockEntityType<>((pos, state) -> new CrossForgeBlockEntity(kind, pos, state), Set.of(kind.block));
    }
}
