package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

final class Levels {
    private Levels() {
    }

    static Level of(Entity entity) {
        return entity.level();
    }

    static boolean onGround(Entity entity) {
        return entity.onGround();
    }
}
