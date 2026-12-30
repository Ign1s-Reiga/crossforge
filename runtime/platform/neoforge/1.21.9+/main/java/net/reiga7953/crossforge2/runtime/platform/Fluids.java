package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.reiga7953.crossforge2.api.Id;

import java.util.Optional;

/** API の液体の ID と、NeoForge の液体の対応。 */
final class Fluids {
    private Fluids() {
    }

    /** @return 空か、データが付いていれば空。CrossForge の側はデータを覚えないので、受け取ると失われる */
    static Optional<Id> id(FluidResource resource) {
        if (resource.isEmpty() || !resource.isComponentsPatchEmpty()) {
            return Optional.empty();
        }
        var id = BuiltInRegistries.FLUID.getKey(resource.getFluid());
        return Optional.of(Id.of(id.getNamespace(), id.getPath()));
    }

    /** @return 登録されていなければ空 */
    static FluidResource resource(Id id) {
        return BuiltInRegistries.FLUID.getOptional(Locations.of(id)).map(FluidResource::of).orElse(FluidResource.EMPTY);
    }
}
