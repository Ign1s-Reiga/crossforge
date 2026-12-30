package net.reiga7953.crossforge2.api.equipment;


/** 装備が足す力の種類。 */
public enum BonusKind {
    /** 近接の攻撃力。1 でハート半分。 */
    ATTACK_DAMAGE,
    /** 1 秒に振れる回数。 */
    ATTACK_SPEED,
    /** 防御。1 で鎧の絵の半分。 */
    ARMOR,
    /** 最大の体力。2 でハート 1 つ。 */
    MAX_HEALTH,
    /** 歩く速さ。元の値への割合で、0.1 なら 10 % 速い。 */
    MOVEMENT_SPEED,
    /** 掘る速さ。割合で、0.5 なら 1.5 倍。道具が効くブロックでだけ、プレイヤーにだけ効く。 */
    MINING_SPEED
}
