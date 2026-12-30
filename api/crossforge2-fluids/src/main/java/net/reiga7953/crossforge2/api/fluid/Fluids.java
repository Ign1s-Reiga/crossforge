package net.reiga7953.crossforge2.api.fluid;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Requires;

/**
 * 液体の登録の入口。{@code ctx.module(Fluids.class)} で取得する。登録は {@code onInitialize} の中で行い、名前の決まりはアイテムなどと同じ。
 *
 * <p>登録した液体は、タンク、管、画面、レシピの中だけにある。ワールドに流れるブロックと、中身の入ったバケツは作らない。
 */
public interface Fluids {
    /** 表示する名前の翻訳キーは {@code fluid.<MOD ID>.<名前>}。名前の {@code /} は {@code .} にする。 */
    @Requires("registry.fluid")
    Handle<CrossFluid> fluid(String path, FluidDef def);
}
