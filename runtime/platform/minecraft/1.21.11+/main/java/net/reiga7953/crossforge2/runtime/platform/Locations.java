package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.reiga7953.crossforge2.api.Id;

/** API の ID と Minecraft の ID の対応。Minecraft の側は型の名前が版で変わるので、使う側は var で受ける。 */
final class Locations {
    private Locations() {
    }

    static Identifier of(Id id) {
        return of(id.namespace(), id.path());
    }

    static Identifier of(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace, path);
    }

    static Id id(ResourceKey<?> key) {
        return Id.of(key.identifier().getNamespace(), key.identifier().getPath());
    }
}
