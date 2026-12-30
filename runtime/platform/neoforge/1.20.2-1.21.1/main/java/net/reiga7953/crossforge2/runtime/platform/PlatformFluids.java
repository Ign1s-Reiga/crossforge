package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.fluid.FluidDef;
import net.reiga7953.crossforge2.spi.FluidBackend;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** 独自の液体の登録。ほかの MOD の管とタンクにつなぐためのもので、CrossForge のタンクどうしは ID だけで運ぶ。 */
final class PlatformFluids implements FluidBackend {
    private final Map<Id, FluidType> types = new LinkedHashMap<>();

    void listen(IEventBus modBus) {
        modBus.addListener(this::onRegister);
    }

    @Override
    public void registerFluid(Id id, FluidDef def) {
        types.put(id, new FluidType(FluidType.Properties.create().descriptionId("fluid." + id.namespace() + "." + id.path().replace('/', '.'))) {
            @Override
            public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                consumer.accept(looks(0xFF000000 | def.color()));
            }
        });
    }

    private void onRegister(RegisterEvent event) {
        event.register(NeoForgeRegistries.Keys.FLUID_TYPES, helper -> types.forEach((id, type) -> helper.register(Locations.of(id), type)));
        event.register(Registries.FLUID, helper -> types.forEach((id, type) -> helper.register(Locations.of(id), fluid(type))));
    }

    private static StoredFluid fluid(FluidType type) {
        return new StoredFluid() {
            @Override
            public FluidType getFluidType() {
                return type;
            }
        };
    }

    /** クライアント専用。ほかの MOD の画面での見た目で、灰色の水に色を掛ける。 */
    private static IClientFluidTypeExtensions looks(int argb) {
        return new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return Locations.of("minecraft", "block/water_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return getStillTexture();
            }

            @Override
            public int getTintColor() {
                return argb;
            }
        };
    }
}
