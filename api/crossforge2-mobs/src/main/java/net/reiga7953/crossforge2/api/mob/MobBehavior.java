package net.reiga7953.crossforge2.api.mob;

/** 生き物の動き。バニラの動物と同じもので、速さの倍率や寄ってくる距離は、CrossForge が決める。 */
public enum MobBehavior {
    /** 水に浮かぶ。 */
    SWIM,
    /** ダメージを受けたら、走って逃げる。 */
    PANIC,
    /** 餌をもらった相手を探して、繁殖する。 */
    BREED,
    /** 餌を手に持ったプレイヤーに、ついて行く。 */
    TEMPT,
    /** 子の間、親について行く。 */
    FOLLOW_PARENT,
    /** 水を避けて、歩き回る。 */
    WANDER,
    /** 近くのプレイヤーを見る。 */
    WATCH_PLAYERS,
    /** ときどき、あたりを見回す。 */
    LOOK_AROUND
}
