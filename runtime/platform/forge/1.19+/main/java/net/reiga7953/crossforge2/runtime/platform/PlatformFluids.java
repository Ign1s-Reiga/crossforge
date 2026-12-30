package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.fluid.FluidDef;
import net.reiga7953.crossforge2.spi.FluidBackend;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** 独自の液体の登録。ほかの MOD の管とタンクにつなぐためのもので、CrossForge のタンクどうしは ID だけで運ぶ。 */
final class PlatformFluids implements FluidBackend {
    private final Map<Id, FluidType> types = new LinkedHashMap<>();

    @Override
    public void registerFluid(Id id, FluidDef def) {
        types.put(id, new FluidType(FluidType.Properties.create().descriptionId("fluid." + id.namespace() + "." + id.path().replace('/', '.'))) {
            @Override
            public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                consumer.accept(ClientFluids.looks(0xFF000000 | def.color()));
            }
        });
    }

    void onRegister(RegisterEvent event) {
        event.register(ForgeRegistries.Keys.FLUID_TYPES, helper -> types.forEach((id, type) -> helper.register(Locations.of(id), type)));
        event.register(ForgeRegistries.Keys.FLUIDS, helper -> types.forEach((id, type) -> helper.register(Locations.of(id), fluid(type))));
    }

    private static StoredFluid fluid(FluidType type) {
        return new StoredFluid() {
            @Override
            public FluidType getFluidType() {
                return type;
            }
        };
    }
}
