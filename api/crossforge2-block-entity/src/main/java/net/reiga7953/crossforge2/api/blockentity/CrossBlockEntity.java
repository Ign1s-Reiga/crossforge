package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.List;
import java.util.Optional;

/**
 * ブロックエンティティへの窓口。処理 1 回の範囲でだけ有効で、保持してはいけない。
 * ほかのブロックエンティティは座標で覚え、使うたびに {@link CrossBlockEntityType#at} で取り直す。
 * 定義に無い {@link DataField}、{@link SlotsDef}、{@link EnergyDef}、{@link TankDef} を渡すと例外になる（CF2204）。
 */
public interface CrossBlockEntity {
    CrossWorld world();

    BlockPosition position();

    CrossBlockState state();

    /** ブロックの状態を 1 項目だけ変える。中身は残る。ブロックが壊れたあとは何もしない。 */
    <V> void setState(BlockProperty<V> property, V value);

    /**
     * 中身を保ったまま、別のブロックに替える。引き継ぐのは、名前が同じインベントリ、名前と型が同じデータ、名前が同じエネルギーとタンク。
     * 何も落とさない。替わったあとは、この窓口では何も変えられない。
     * <p>
     * 次のときは、何も変えずに false を返す。誰かが画面を開いている。替える先が、同じ MOD のブロックエンティティを持つブロックではない。
     * 替える先に、同じ名前のインベントリが無いか、枠が少ないか、入りきらない。いまと同じ状態。
     *
     * @param state 替える先。向きなどの状態は引き継がないので、{@link #state()} から写す
     */
    @Requires("blockentity.replace")
    boolean replaceBlock(CrossBlockState state);

    <T> T get(DataField<T> field);

    /** 値を保存する。 */
    <T> void set(DataField<T> field, T value);

    /** 保存しない計算結果。無ければ作る。 */
    <T> T cache(CacheKey<T> key);

    ItemStorage items(SlotsDef slots);

    EnergyStorage energy(EnergyDef energy);

    @Requires("transfer.fluid")
    FluidStorage tank(TankDef tank);

    /** その方向の隣にある、ほかのブロックの口。無ければ空。 */
    @Requires("transfer.items")
    Optional<ItemPort> itemPort(Direction side);

    /** その方向の隣にある、ほかのブロックのエネルギーの口。無ければ空。 */
    @Requires("transfer.energy")
    Optional<EnergyPort> energyPort(Direction side);

    /** その方向の隣にある、ほかのブロックの液体の口。無ければ空。 */
    @Requires("transfer.fluid")
    Optional<FluidPort> fluidPort(Direction side);

    /**
     * 出す光線を、すべて置き換える。空なら消える。前と同じなら何も送らないので、毎回呼んでもよい。{@link BlockEntityDef#beams} を付けた種類だけで使える。
     * 保存はしないので、読み込まれたあとにもう一度呼ぶ。奥のブロックに隠れ、暗い所でも同じ明るさで見える。
     *
     * @param beams 16 本まで
     */
    @Requires("render.beam")
    void setBeams(List<Beam> beams);
}
