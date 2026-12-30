package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.Id;

import java.util.function.Predicate;

/** 液体の出し入れの口。単位は mB。処理 1 回の範囲でだけ有効で、保持してはいけない。 */
public interface FluidPort {
    /**
     * ここから target に移す。1 回に移すのは 1 種類だけ。増えることはない。
     * ほかの MOD の口どうしで移すときだけ、相手が入れるのも戻すのも断ると、その分が消える。
     *
     * @param max    移す量の上限。0 以下なら何もしない
     * @param fluids 移してよい液体
     * @return 移した量
     */
    int moveTo(FluidPort target, int max, Predicate<Id> fluids);
}
