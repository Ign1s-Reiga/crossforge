package net.reiga7953.crossforge2.api.event;

/**
 * ブロックを右クリックしたときの挙動。クライアント側とサーバー側の両方で呼ばれる。
 *
 * <p>SUCCESS と CONSUME は処理したことを表し、手に持ったアイテムの使用や設置は行われない。
 * PASS と FAIL は処理しなかったことを表し、アイテムの使用に進む。スニーク中にアイテムを持っていると呼ばれない。
 */
@FunctionalInterface
public interface BlockUseHandler {
    UseResult use(BlockUseContext ctx);
}
