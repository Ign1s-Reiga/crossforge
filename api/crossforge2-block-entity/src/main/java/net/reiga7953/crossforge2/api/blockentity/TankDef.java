package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Requires;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * 液体を入れるタンクの定義。入るのは 1 度に 1 種類。単位は mB で、バケツ 1 杯が 1000。変わらないので、定数に置いてよい。
 * 設定のメソッドは、設定を足した新しい定義を返す。読み書きするときは、{@link BlockEntityDef#tank} に渡したものと同じ実体を使う。
 *
 * <p>使える液体は、水（{@code minecraft:water}）と溶岩（{@code minecraft:lava}）と、CrossForge の MOD が {@code Fluids} で登録したもの。ID はどのターゲットでも同じ。
 * 名前は保存に使われるので、MOD を公開したあとは変えない。
 */
public final class TankDef {
    private final String name;
    private final int capacity;
    private final boolean output;
    private final Predicate<Id> accept;
    private final PortRule portRule;
    private final boolean kept;

    private TankDef(String name, int capacity, boolean output, Predicate<Id> accept, PortRule portRule, boolean kept) {
        this.name = name;
        this.capacity = capacity;
        this.output = output;
        this.accept = accept;
        this.portRule = portRule;
        this.kept = kept;
    }

    /** @param capacity 入る量。1 以上 */
    public static TankDef create(String name, int capacity) {
        if (name == null || !DataField.NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("タンクの名前に使えるのは、小文字、数字、アンダースコアだけです: " + name);
        }
        if (capacity < 1) {
            throw new IllegalArgumentException("タンクに入る量は 1 以上で指定します: " + capacity);
        }
        return new TankDef(name, capacity, false, fluid -> true, null, false);
    }

    /** 取り出すだけのタンク。ほかの MOD の管とバケツでは入れられない。1 つでもあれば、管が取り出せるのはこのタンクだけになる。 */
    public TankDef output() {
        return new TankDef(name, capacity, true, accept, portRule, kept);
    }

    /** 入れられる液体。出し入れの途中で何度も呼ばれるので、ID だけで決める。 */
    public TankDef accept(Predicate<Id> fluids) {
        return new TankDef(name, capacity, output, Objects.requireNonNull(fluids, "fluids"), portRule, kept);
    }

    /** ほかの MOD の管や機械が、面ごとに何をできるか。指定しなければ、どの面からも出し入れできる。 */
    public TankDef connect(PortRule rule) {
        return new TankDef(name, capacity, output, accept, Objects.requireNonNull(rule, "rule"), kept);
    }

    /** 壊したとき、落ちるアイテムに中身を写し、置いたときに戻す。クリエイティブモードで壊したときなど、何も落ちないときは消える。印を付けた、新しい定義を返す。 */
    @Requires("blockentity.kept-on-item")
    public TankDef keptOnItem() {
        return new TankDef(name, capacity, output, accept, portRule, true);
    }

    public String name() {
        return name;
    }

    public int capacity() {
        return capacity;
    }

    /** {@link #output()} を付けたか。 */
    public boolean isOutput() {
        return output;
    }

    /** {@link #accept} の条件に合うか。指定していなければ何でも合う。 */
    public boolean isAccepted(Id fluid) {
        return accept.test(fluid);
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
