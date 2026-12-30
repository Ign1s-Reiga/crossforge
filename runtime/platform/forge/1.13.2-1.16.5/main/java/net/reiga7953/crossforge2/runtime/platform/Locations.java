package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.util.ResourceLocation;
import net.reiga7953.crossforge2.api.Id;

/** API の ID と Minecraft の ID の対応。 */
final class Locations {
    private Locations() {
    }

    static ResourceLocation of(Id id) {
        return new ResourceLocation(id.namespace(), id.path());
    }
}
