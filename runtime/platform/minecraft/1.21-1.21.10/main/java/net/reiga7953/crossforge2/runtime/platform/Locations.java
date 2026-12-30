package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.reiga7953.crossforge2.api.Id;

/** API の ID と Minecraft の ID の対応。Minecraft の側は型の名前が版で変わるので、使う側は var で受ける。 */
final class Locations {
    private Locations() {
    }

    static ResourceLocation of(Id id) {
        return of(id.namespace(), id.path());
    }

    static ResourceLocation of(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    static Id id(ResourceKey<?> key) {
        return Id.of(key.location().getNamespace(), key.location().getPath());
    }
}
