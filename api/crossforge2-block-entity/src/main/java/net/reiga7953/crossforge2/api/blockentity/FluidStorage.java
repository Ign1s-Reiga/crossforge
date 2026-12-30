package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.event.BlockUseContext;

import java.util.Optional;

/**
 * 自分のタンク 1 つへの窓口。処理 1 回の範囲でだけ有効で、保持してはいけない。
 * {@link #fill}、{@link #drain}、{@link #moveTo} は MOD 自身の操作なので、{@link TankDef#output}、{@link TankDef#accept}、
 * {@link TankDef#connect} には縛られず、入る量と、種類を混ぜないことだけを守る。
 */
public interface FluidStorage extends FluidPort {
    /** 入っている液体。空のタンクでは空。 */
    Optional<Id> fluid();

    int amount();

    int capacity();

    /** 入るだけ足し、入った量を返す。違う液体が入っているか、使えない液体か、0 以下なら、何もせずに 0 を返す。 */
    int fill(Id fluid, int amount);

    /** 減らした量を返す。0 以下なら何もしない。 */
    int drain(int amount);

    /**
     * 手に持ったバケツとの間で、1 杯分を移す。中身の入ったバケツなら空け、空のバケツなら満たす。バケツは、バニラの大釜と同じように替わる。
     * {@link TankDef#output} のタンクと、{@link TankDef#accept} に合わない液体には空けられない。サーバー側でだけ効果を持つ。
     *
     * @return 移したか。バケツでない、入りきらない、1 杯に足りないときは、何も変えずに false
     */
    boolean useContainer(BlockUseContext use);

    /**
     * 枠の中の、中身の入ったバケツを 1 個、このタンクに空け、空のバケツを別の枠に置く。バケツを空けられる条件は {@link #useContainer} と同じ。
     * 置く先は {@link SlotsDef#output} の枠でもよい。
     *
     * @return 移したか。空けられないか、置く先に入らなければ、何も変えずに false
     */
    boolean emptyContainer(SlotsDef from, int fromSlot, SlotsDef to, int toSlot);

    /**
     * 枠の中の空のバケツを 1 個、このタンクの液体で満たし、別の枠に置く。
     *
     * @return 移したか。1 杯に足りないか、置く先に入らなければ、何も変えずに false
     */
    boolean fillContainer(SlotsDef from, int fromSlot, SlotsDef to, int toSlot);
}
