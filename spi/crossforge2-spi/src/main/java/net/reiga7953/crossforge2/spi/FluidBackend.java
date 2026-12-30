package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.fluid.FluidDef;

/** 独自の液体の登録。使える液体の一覧、保存、レシピ、画面のタンクは crossforge2-runtime-common が持つ。 */
public interface FluidBackend {
    /**
     * ローダーに、ワールドに置けない液体を登録する。ブロックもバケツも作らない。流れる側の液体を求める版では、API に見せずに足す。
     * 登録したあとは、{@link TankPort} が、この液体を同じ ID で運べること。名前の翻訳キーは {@code fluid.<MOD ID>.<名前>}（{@code /} は {@code .}）。
     * 液体の登録が無い版では、何もしなくてよい。CrossForge のタンクの間では、共通部が ID だけで運ぶ。
     */
    void registerFluid(Id id, FluidDef def);
}
