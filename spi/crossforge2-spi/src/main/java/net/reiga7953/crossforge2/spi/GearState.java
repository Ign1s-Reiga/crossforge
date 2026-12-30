package net.reiga7953.crossforge2.spi;

/**
 * あるスタックの性能。使えるかは、減った耐久を {@link #works} に渡して決める。使えない道具は素手と同じにする。
 *
 * @param valid        性能を読めたか
 * @param uses         新品で使える回数
 * @param harvestLevel 採れる等級。木が 0、ダイヤモンドが 3
 * @param attackDamage 素手の攻撃力との差
 * @param attackSpeed  素手の振る速さとの差
 */
public record GearState(boolean valid, int uses, float miningSpeed, int harvestLevel, double attackDamage, double attackSpeed) {
    /** 性能を読めないもの。 */
    public static final GearState UNUSABLE = new GearState(false, 1, 1, 0, 0, 0);

    /**
     * ゲームに見せる最大耐久。残りが 0 になるとゲームが消すので、使える回数より 1 多くする。
     *
     * @param damage 減った耐久。性能を読めないものは、それより大きくして、減った分を残す
     */
    public int maxDamage(int damage) {
        return valid ? uses + 1 : Math.max(uses, damage) + 1;
    }

    /** まだ使えるか。 */
    public boolean works(int damage) {
        return valid && damage < uses;
    }

    /** 減った耐久を、新品と使い切った状態の間に切る。性能を読めないものは、上を切らない。 */
    public int clamp(long damage) {
        return (int) Math.max(0, Math.min(damage, valid ? uses : Short.MAX_VALUE - 1));
    }
}
