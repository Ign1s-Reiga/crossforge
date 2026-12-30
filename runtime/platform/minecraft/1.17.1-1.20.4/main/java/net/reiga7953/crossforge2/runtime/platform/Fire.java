package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.Entity;

/** 生き物を燃やすメソッド。1.20.5 で名前が変わった。 */
final class Fire {
    private Fire() {
    }

    static void ignite(Entity entity, int seconds) {
        entity.setSecondsOnFire(seconds);
    }
}
