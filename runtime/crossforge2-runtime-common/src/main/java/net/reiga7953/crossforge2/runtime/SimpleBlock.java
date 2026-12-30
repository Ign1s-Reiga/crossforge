package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.world.CrossBlockState;

/** 登録済みのブロックの共通実装。backend は、登録したときにハンドルへ入れる。 */
public record SimpleBlock(Id id, CrossBlockState defaultState) implements CrossBlock {
    public static CrossBlock of(Id id, BlockDef def) {
        return new SimpleBlock(id, SimpleBlockState.initial(id, def.properties()));
    }

    @Override
    public boolean matches(CrossBlockState state) {
        return ((SimpleBlockState) defaultState).isSameBlock(state);
    }
}
