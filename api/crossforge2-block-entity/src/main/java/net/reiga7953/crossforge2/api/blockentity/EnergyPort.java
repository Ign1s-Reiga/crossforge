package net.reiga7953.crossforge2.api.blockentity;

/** エネルギーの出し入れの口。単位は FE。処理 1 回の範囲でだけ有効で、保持してはいけない。 */
public interface EnergyPort {
    /** 蓄えている量。ほかの MOD のものは、約 21 億で頭打ちになることがある。 */
    long stored();

    long capacity();

    /**
     * ここから target に移す。増えることはない。ほかの MOD の口どうしで移すときだけ、相手が入れるのも戻すのも断ると、その分が消える。
     *
     * @param max 移す量の上限。0 以下なら何もしない
     * @return 移した量
     */
    long moveTo(EnergyPort target, long max);
}
