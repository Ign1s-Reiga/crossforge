package net.reiga7953.crossforge2.runtime.platform;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.BlockEntityFactory;

/** MOD が定義した 1 種類のブロックエンティティ。 */
final class BlockEntityKind {
    final Id id;
    final CrossForgeBlock block;
    final BlockEntityFactory factory;

    BlockEntityKind(Id id, CrossForgeBlock block, BlockEntityFactory factory) {
        this.id = id;
        this.block = block;
        this.factory = factory;
    }
}
