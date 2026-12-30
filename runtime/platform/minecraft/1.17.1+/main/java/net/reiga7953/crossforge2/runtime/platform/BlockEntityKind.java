package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.reiga7953.crossforge2.spi.BlockEntityFactory;

/** MOD が定義した 1 種類のブロックエンティティ。 */
final class BlockEntityKind {
    final BlockEntityFactory factory;
    Block block;
    /** ゲームへの登録は、ブロックを登録したあと。それまでは null。 */
    BlockEntityType<CrossForgeBlockEntity> type;

    BlockEntityKind(BlockEntityFactory factory) {
        this.factory = factory;
    }
}
