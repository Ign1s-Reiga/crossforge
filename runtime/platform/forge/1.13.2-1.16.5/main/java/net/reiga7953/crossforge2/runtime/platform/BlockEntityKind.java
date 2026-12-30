package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntityType;
import net.reiga7953.crossforge2.spi.BlockEntityFactory;

/** MOD が定義した 1 種類のブロックエンティティ。 */
final class BlockEntityKind {
    final BlockEntityFactory factory;
    Block block;
    /** ゲームへの登録は、ブロックを登録したあと。それまでは null。 */
    TileEntityType<CrossForgeBlockEntity> type;

    BlockEntityKind(BlockEntityFactory factory) {
        this.factory = factory;
    }
}
