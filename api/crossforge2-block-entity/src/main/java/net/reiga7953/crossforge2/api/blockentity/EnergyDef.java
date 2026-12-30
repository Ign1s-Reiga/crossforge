package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.Requires;

import java.util.Objects;
import java.util.Optional;

/**
 * エネルギーを蓄える所の定義。単位は Forge Energy（FE）と同じ。変わらないので、定数に置いてよい。
 * 設定のメソッドは、設定を足した新しい定義を返す。読み書きするときは、{@link BlockEntityDef#energy} に渡したものと同じ実体を使う。
 *
 * <p>名前は保存に使われるので、MOD を公開したあとは変えない。
 */
public final class EnergyDef {
    private final String name;
    private final long capacity;
    private final long maxInsert;
    private final long maxExtract;
    private final PortRule portRule;
    private final boolean kept;

    private EnergyDef(String name, long capacity, long maxInsert, long maxExtract, PortRule portRule, boolean kept) {
        this.name = name;
        this.capacity = capacity;
        this.maxInsert = maxInsert;
        this.maxExtract = maxExtract;
        this.portRule = portRule;
        this.kept = kept;
    }

    /** @param capacity 蓄えられる量。1 以上。1.21.8 までのほかの MOD からは、約 21 億を超える量は 21 億に見える */
    public static EnergyDef create(String name, long capacity) {
        if (name == null || !DataField.NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("エネルギーの名前に使えるのは、小文字、数字、アンダースコアだけです: " + name);
        }
        if (capacity < 1) {
            throw new IllegalArgumentException("蓄えられる量は 1 以上で指定します: " + capacity);
        }
        return new EnergyDef(name, capacity, capacity, capacity, null, false);
    }

    private static long check(long perCall) {
        if (perCall < 1) {
            throw new IllegalArgumentException("1 回の上限は 1 以上で指定します。出し入れを止めるなら connect を使います: " + perCall);
        }
        return perCall;
    }

    /** 外から 1 回に入れられる量。指定しなければ、蓄えられる量と同じ。 */
    public EnergyDef maxInsert(long perCall) {
        return new EnergyDef(name, capacity, check(perCall), maxExtract, portRule, kept);
    }

    /** 外から 1 回に取り出せる量。指定しなければ、蓄えられる量と同じ。 */
    public EnergyDef maxExtract(long perCall) {
        return new EnergyDef(name, capacity, maxInsert, check(perCall), portRule, kept);
    }

    /** ほかの MOD の線や機械が、面ごとに何をできるか。指定しなければ、どの面からも出し入れできる。 */
    public EnergyDef connect(PortRule rule) {
        return new EnergyDef(name, capacity, maxInsert, maxExtract, Objects.requireNonNull(rule, "rule"), kept);
    }

    /** 壊したとき、落ちるアイテムに蓄えた量を写し、置いたときに戻す。クリエイティブモードで壊したときなど、何も落ちないときは消える。印を付けた、新しい定義を返す。 */
    @Requires("blockentity.kept-on-item")
    public EnergyDef keptOnItem() {
        return new EnergyDef(name, capacity, maxInsert, maxExtract, portRule, true);
    }

    public String name() {
        return name;
    }

    public long capacity() {
        return capacity;
    }

    public long maxInsert() {
        return maxInsert;
    }

    public long maxExtract() {
        return maxExtract;
    }

    /** 指定していなければ空。 */
    public Optional<PortRule> portRule() {
        return Optional.ofNullable(portRule);
    }

    /** {@link #keptOnItem()} を付けたか。 */
    public boolean isKeptOnItem() {
        return kept;
    }

    @Override
    public String toString() {
        return name;
    }
}
