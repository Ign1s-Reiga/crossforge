package net.reiga7953.crossforge2.api.blockentity;

/**
 * 自分が蓄えているエネルギーへの窓口。処理 1 回の範囲でだけ有効で、保持してはいけない。
 * MOD 自身の操作なので、{@link EnergyDef#connect} と 1 回の上限には縛られず、蓄えられる量だけを守る。
 */
public interface EnergyStorage extends EnergyPort {
    /** amount だけ減らす。足りなければ何も減らさずに false を返す。0 以下なら何もせずに true を返す。 */
    boolean consume(long amount);

    /** 入るだけ足し、入った量を返す。0 以下なら何もしない。 */
    long add(long amount);
}
