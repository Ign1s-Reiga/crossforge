package net.reiga7953.crossforge2.api.gear;

/**
 * ブロックを掘り終えたときの処理。{@link GearDef#onMined} に渡す。保護の判定が通り、壊すことが決まって、耐久が減ったあとに、サーバー側でだけ呼ばれる。
 *
 * <p>クリエイティブモードと、使えない道具では呼ばれない。
 *
 * <p>処理の中で、ほかのブロックを変えるなら、先に {@code CrossPlayer.mayEdit} を調べる。掘ったブロックのほかは、だれも判定していない。
 */
@FunctionalInterface
public interface GearMinedHandler {
    void mined(GearMinedContext context);
}
