package net.reiga7953.crossforge2.api.gear;

/**
 * 生き物に当てたときの処理。{@link GearDef#onHit} に渡す。ダメージが入り、耐久が減ったあとに、サーバー側でだけ呼ばれる。
 *
 * <p>クリエイティブモードでも呼ばれる。使えない道具と、プレイヤーでないものが持って当てたときは呼ばれない。
 */
@FunctionalInterface
public interface GearHitHandler {
    void hit(GearHitContext context);
}
