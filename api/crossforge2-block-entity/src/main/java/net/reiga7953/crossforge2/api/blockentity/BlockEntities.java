package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.registry.CrossBlock;

/**
 * ブロックエンティティの入口。{@code ctx.module(BlockEntities.class)} で取得する。
 * 登録は {@code onInitialize} の中で行う。
 */
public interface BlockEntities {
    /** この MOD が登録したブロックに、データとインベントリと処理を付ける。登録名はブロックと同じになる。1 つのブロックに 1 回だけ。 */
    @Requires("blockentity.data")
    Handle<CrossBlockEntityType> attach(Handle<CrossBlock> block, BlockEntityDef def);
}
