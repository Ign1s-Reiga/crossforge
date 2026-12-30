package net.reiga7953.crossforge2.api.registry;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.world.CrossBlockState;

/** 登録済みのブロック。 */
public interface CrossBlock {
    Id id();

    /** どの項目も初めの値の状態。{@link Registrar#vanillaBlock} なら、種類を決める項目のほかは値を持たず、置くとゲームの既定になる。 */
    @Requires("block.state")
    CrossBlockState defaultState();

    /**
     * state がこのブロックのものか。向きなどの値は比べない。
     * 1.12.2 では登録名が同じブロックがあるので、{@code block()} を比べる代わりに使う。例: 石レンガと、苔むした石レンガ
     */
    @Requires("block.state")
    boolean matches(CrossBlockState state);
}
