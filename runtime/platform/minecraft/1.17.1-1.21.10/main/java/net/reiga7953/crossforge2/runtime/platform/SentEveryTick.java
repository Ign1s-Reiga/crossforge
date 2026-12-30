package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.Entity;

/** この tick の位置を、間隔を待たずに送る印。1.21.11 で名前が変わった。 */
final class SentEveryTick {
    private SentEveryTick() {
    }

    static void mark(Entity entity) {
        entity.hasImpulse = true;
    }
}
