package net.reiga7953.crossforge2.api.gear;

import net.reiga7953.crossforge2.api.registry.ToolTier;

import java.util.Objects;
import java.util.Optional;

/** 道具か武器の性能。範囲の外の値は {@link IllegalArgumentException} になり、{@link GearDef#stats} の中なら、使えない道具になる。 */
public final class GearStats {
    /** 1.12.2 は、減った耐久を 16 ビットで保存する。 */
    private static final int MAX_USES = 32_000;

    private final int uses;
    private float miningSpeed = 1;
    private ToolTier tier;
    private float attackDamage = 1;
    private float attackSpeed = 4;

    private GearStats(int uses) {
        this.uses = uses;
    }

    /** @param uses 新品で使える回数。1 から 32,000 */
    public static GearStats create(int uses) {
        if (uses < 1 || uses > MAX_USES) {
            throw new IllegalArgumentException("使える回数は 1 から " + MAX_USES + " です: " + uses);
        }
        return new GearStats(uses);
    }

    /** 合うブロックを掘る速さ。1 から 100。指定しなければ素手と同じ 1。バニラの鉄の道具は 6。 */
    public GearStats miningSpeed(float speed) {
        this.miningSpeed = check("掘る速さ", speed, 1, 100);
        return this;
    }

    /** 採れるブロックの等級。指定しなければ、木の道具と同じ。 */
    public GearStats tier(ToolTier tier) {
        this.tier = Objects.requireNonNull(tier, "tier");
        return this;
    }

    /** 素手の 1 を含めた攻撃力。1 から 1,000。指定しなければ 1。 */
    public GearStats attackDamage(float damage) {
        this.attackDamage = check("攻撃力", damage, 1, 1_000);
        return this;
    }

    /** 1 秒に振れる回数。0.1 から 20。指定しなければ素手と同じ 4。 */
    public GearStats attackSpeed(float perSecond) {
        this.attackSpeed = check("振る速さ", perSecond, 0.1f, 20);
        return this;
    }

    private static float check(String name, float value, float min, float max) {
        if (!(value >= min && value <= max)) {
            throw new IllegalArgumentException(name + "は " + min + " から " + max + " です: " + value);
        }
        return value;
    }

    public int uses() {
        return uses;
    }

    public float miningSpeed() {
        return miningSpeed;
    }

    /** 空なら、木の道具と同じ。 */
    public Optional<ToolTier> tier() {
        return Optional.ofNullable(tier);
    }

    public float attackDamage() {
        return attackDamage;
    }

    public float attackSpeed() {
        return attackSpeed;
    }
}
