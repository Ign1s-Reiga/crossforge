package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Requires;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * インベントリの定義。変わらないので、定数に置いてよい。設定のメソッドは、設定を足した新しい定義を返す。
 * 中身を読み書きするときは、{@link BlockEntityDef#items} に渡したものと同じ実体を使う。
 *
 * <p>名前と枠の番号は保存に使われるので、MOD を公開したあとは変えない。枠を減らすと、無くなった枠の中身はその場に落ちる。
 */
public final class SlotsDef {
    private static final int MAX_SIZE = 256;

    private final String name;
    private final int size;
    private final Set<Integer> outputs = new HashSet<>();
    private final Map<Integer, Predicate<Id>> accepts = new HashMap<>();
    private final Map<Integer, Integer> limits = new HashMap<>();
    private PortRule portRule;

    private SlotsDef(String name, int size) {
        this.name = name;
        this.size = size;
    }

    /** @param size 枠の数。1 から 256 */
    public static SlotsDef create(String name, int size) {
        if (name == null || !DataField.NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("インベントリの名前に使えるのは、小文字、数字、アンダースコアだけです: " + name);
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("枠の数は 1 から " + MAX_SIZE + " で指定します: " + size);
        }
        return new SlotsDef(name, size);
    }

    private SlotsDef copy() {
        SlotsDef copy = new SlotsDef(name, size);
        copy.outputs.addAll(outputs);
        copy.accepts.putAll(accepts);
        copy.limits.putAll(limits);
        copy.portRule = portRule;
        return copy;
    }

    private int check(int slot) {
        if (slot < 0 || slot >= size) {
            throw new IllegalArgumentException("インベントリ '" + name + "' の枠は 0 から " + (size - 1) + " です: " + slot);
        }
        return slot;
    }

    /** 取り出すだけの枠。ホッパーとプレイヤーは入れられない。1 つでも指定すると、ホッパーが取り出せるのはこの枠だけになる。 */
    public SlotsDef output(int... slots) {
        SlotsDef copy = copy();
        for (int slot : slots) {
            copy.outputs.add(check(slot));
        }
        return copy;
    }

    /** その枠に入れられるアイテム。出し入れの途中で何度も呼ばれるので、ID だけで決める。 */
    public SlotsDef accept(int slot, Predicate<Id> items) {
        SlotsDef copy = copy();
        copy.accepts.put(check(slot), Objects.requireNonNull(items, "items"));
        return copy;
    }

    /** その枠に入る数。アイテムを重ねられる数より大きくはならない。 */
    public SlotsDef limit(int slot, int count) {
        if (count < 1) {
            throw new IllegalArgumentException("枠に入る数は 1 以上で指定します: " + count);
        }
        SlotsDef copy = copy();
        copy.limits.put(check(slot), count);
        return copy;
    }

    /** ホッパーなどが、面ごとに何をできるか。指定しなければ、どの面からも出し入れできる。 */
    @Requires("transfer.items")
    public SlotsDef connect(PortRule rule) {
        SlotsDef copy = copy();
        copy.portRule = Objects.requireNonNull(rule, "rule");
        return copy;
    }

    public String name() {
        return name;
    }

    public int size() {
        return size;
    }

    public boolean isOutput(int slot) {
        return outputs.contains(slot);
    }

    /** {@link #output} の枠が 1 つでもあるか。 */
    public boolean hasOutput() {
        return !outputs.isEmpty();
    }

    /** {@link #accept} の条件に合うか。指定していなければ何でも合う。 */
    public boolean isAccepted(int slot, Id item) {
        Predicate<Id> accept = accepts.get(slot);
        return accept == null || accept.test(item);
    }

    /** {@link #limit(int, int)} で指定した数。指定していなければ 64。 */
    public int limit(int slot) {
        return limits.getOrDefault(slot, 64);
    }

    /** 指定していなければ空。 */
    public Optional<PortRule> portRule() {
        return Optional.ofNullable(portRule);
    }

    @Override
    public String toString() {
        return name;
    }
}
