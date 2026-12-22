package net.reiga7953.crossforge2.api.event;

/**
 * アイテムを右クリックで使ったときの挙動。クライアント側とサーバー側の両方で呼ばれる。
 * 状態を変える処理は、{@code ctx.isClientWorld()} が false のときだけ行う。
 */
@FunctionalInterface
public interface ItemUseHandler {
    UseResult use(ItemUseContext ctx);
}
