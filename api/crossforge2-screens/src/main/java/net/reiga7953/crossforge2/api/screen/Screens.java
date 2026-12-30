package net.reiga7953.crossforge2.api.screen;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;

/**
 * 画面の入口。{@code ctx.module(Screens.class)} で取得する。
 * 登録は {@code onInitialize} の中で行う。
 */
public interface Screens {
    /** この MOD のブロックエンティティに画面を付ける。登録名はブロックと同じになる。1 つのブロックエンティティに 1 回だけ。 */
    @Requires("screen.container")
    Handle<CrossScreen> screen(Handle<CrossBlockEntityType> owner, ScreenDef def);
}
