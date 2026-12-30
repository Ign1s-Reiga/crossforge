package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.EntityType;

/** 生き物が湧く場所の条件のうち、1.14.3 で変わったもの。 */
final class MobPlacement {
    private MobPlacement() {
    }

    /** 登録が無ければ「どこでもよい」になり、個体の判定だけで決まる。 */
    static void register(EntityType<CrossForgeMob> type) {
    }
}
