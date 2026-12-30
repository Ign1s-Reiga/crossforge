package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.entity.Entity;

final class TckSneak {
    private TckSneak() {
    }

    static void set(Entity entity, boolean sneaking) {
        entity.setShiftKeyDown(sneaking);
    }
}
