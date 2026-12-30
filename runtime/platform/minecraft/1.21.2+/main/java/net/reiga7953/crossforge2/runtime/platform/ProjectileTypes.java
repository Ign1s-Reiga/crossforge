package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.reiga7953.crossforge2.api.Id;

/** 弾の種類を作る。1.21.2 から、登録名のキーを渡す。 */
final class ProjectileTypes {
    private ProjectileTypes() {
    }

    static EntityType<CrossForgeProjectile> build(Id id, EntityType.Builder<CrossForgeProjectile> builder) {
        return builder.build(ResourceKey.create(Registries.ENTITY_TYPE, Locations.of(id)));
    }
}
