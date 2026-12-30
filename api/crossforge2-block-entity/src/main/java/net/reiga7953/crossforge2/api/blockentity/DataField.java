package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.item.DataType;

import java.util.Objects;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * ブロックエンティティに保存する値。変わらないので、定数に置いてよい。
 * 読み書きするときは、{@link BlockEntityDef#data} に渡したものと同じ実体を使う。
 *
 * <p>名前と型は保存に使われるので、MOD を公開したあとは変えない。
 */
public final class DataField<T> {
    static final Pattern NAME = Pattern.compile("[a-z0-9_]+");

    private final String name;
    private final DataType<T> type;
    private final T defaultValue;
    private final Predicate<T> check;
    private final boolean kept;
    private final boolean synced;

    private DataField(String name, DataType<T> type, T defaultValue, Predicate<T> check, boolean kept, boolean synced) {
        if (name == null || !NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("データの名前に使えるのは、小文字、数字、アンダースコアだけです: " + name);
        }
        this.name = name;
        this.type = Objects.requireNonNull(type, "type");
        this.defaultValue = Objects.requireNonNull(defaultValue, "defaultValue");
        this.check = Objects.requireNonNull(check, "check");
        this.kept = kept;
        this.synced = synced;
        if (!check.test(defaultValue)) {
            throw new IllegalArgumentException("データ '" + name + "' の既定値が、validIf の条件に合いません: " + defaultValue);
        }
    }

    public static <T> DataField<T> of(String name, DataType<T> type, T defaultValue) {
        return new DataField<>(name, type, defaultValue, value -> true, false, false);
    }

    /** 読み込んだ値がこの条件に合わなければ、既定値にする。条件を付けた、新しい項目を返す。 */
    public DataField<T> validIf(Predicate<T> check) {
        return new DataField<>(name, type, defaultValue, check, kept, synced);
    }

    /** 壊したとき、落ちるアイテムに値を写し、置いたときに戻す。クリエイティブモードで壊したときなど、何も落ちないときは消える。印を付けた、新しい項目を返す。 */
    @Requires("blockentity.kept-on-item")
    public DataField<T> keptOnItem() {
        return new DataField<>(name, type, defaultValue, check, true, synced);
    }

    /**
     * 近くのプレイヤーのクライアントにも送る。印を付けた、新しい項目を返す。
     * 変えた tick の終わりに、最後の値を 1 回だけ送る。クライアントでは {@link CrossBlockEntityType#at} で取って読む。
     * 届いた値が {@link #validIf} の条件に合わなければ、既定値になる。クライアントで変えても、サーバーには届かない。
     *
     * <p>画面に出す値は、ここではなく {@code ScreenDef} に渡す。ブロックの見た目は、ブロックの状態で変える。
     */
    @Requires("blockentity.sync")
    public DataField<T> synced() {
        return new DataField<>(name, type, defaultValue, check, kept, true);
    }

    public String name() {
        return name;
    }

    public DataType<T> type() {
        return type;
    }

    public T defaultValue() {
        return defaultValue;
    }

    /** {@link #synced()} の印が付いているか。 */
    public boolean isSynced() {
        return synced;
    }

    /** {@link #validIf} の条件に合うか。 */
    public boolean isValid(T value) {
        return check.test(value);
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
