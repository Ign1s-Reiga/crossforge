package net.reiga7953.crossforge2.api.gear;

import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.registry.ToolType;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * 道具か武器の定義。値を積んでから {@link Gear#gear} に渡す。登録したあとで変えても、登録済みのものには影響しない。
 *
 * <p>耐久の減り方はバニラと同じ。道具は、掘ると 1、当てると 2。剣は、掘ると 2、当てると 1。固さ 0 のブロックと、クリエイティブモードでは減らない。
 */
public final class GearDef {
    /** 剣なら null。 */
    private final ToolType tool;
    private Function<CrossItemStack, Optional<GearStats>> stats;
    private GearHitHandler hit;
    private GearMinedHandler mined;
    private GearDropHandler drops;

    private GearDef(ToolType tool) {
        this.tool = tool;
    }

    /** 速く掘れて採れるのは、バニラの同じ種類の道具と同じブロック。 */
    public static GearDef tool(ToolType type) {
        return new GearDef(Objects.requireNonNull(type, "type"));
    }

    /** 剣。掘れるブロックと速さは、バニラの剣と同じで、{@link GearStats} の掘る速さと等級は使わない。 */
    public static GearDef sword() {
        return new GearDef(null);
    }

    /** 同じ内容の、別の定義。 */
    public GearDef copy() {
        GearDef copy = new GearDef(tool);
        copy.stats = stats;
        copy.hit = hit;
        copy.mined = mined;
        copy.drops = drops;
        return copy;
    }

    /**
     * 性能を、スタックから計算する関数。必ず指定する。空を返したスタックと、例外を投げたスタックは、使えない道具になる。
     *
     * <p>クライアント側とサーバー側の両方で、描画のたびにも呼ばれる。読んでよいのは、渡されたスタックの {@code DataKey} の値だけ。
     * 設定や時刻で答えを変えると、手から離したあとに攻撃力が残ることがある。{@code damage()} と {@code maxDamage()} も、ここでは使えない。
     */
    public GearDef stats(Function<CrossItemStack, Optional<GearStats>> stats) {
        this.stats = Objects.requireNonNull(stats, "stats");
        return this;
    }

    /** 生き物に当てたときの処理。 */
    public GearDef onHit(GearHitHandler handler) {
        this.hit = Objects.requireNonNull(handler, "handler");
        return this;
    }

    /** ブロックを掘り終えたときの処理。 */
    public GearDef onMined(GearMinedHandler handler) {
        this.mined = Objects.requireNonNull(handler, "handler");
        return this;
    }

    /** この道具で掘ったブロックが落とす物を変える。 */
    @Requires("gear.drops")
    public GearDef changeDrops(GearDropHandler handler) {
        this.drops = Objects.requireNonNull(handler, "handler");
        return this;
    }

    /** 空なら剣。 */
    public Optional<ToolType> toolType() {
        return Optional.ofNullable(tool);
    }

    /** 未設定なら null。 */
    public Function<CrossItemStack, Optional<GearStats>> statsFunction() {
        return stats;
    }

    /** 未設定なら null。 */
    public GearHitHandler hitHandler() {
        return hit;
    }

    /** 未設定なら null。 */
    public GearMinedHandler minedHandler() {
        return mined;
    }

    /** 未設定なら null。 */
    public GearDropHandler dropHandler() {
        return drops;
    }
}
