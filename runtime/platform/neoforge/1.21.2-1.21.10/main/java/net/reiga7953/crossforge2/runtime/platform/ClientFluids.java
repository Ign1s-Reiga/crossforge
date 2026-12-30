package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.reiga7953.crossforge2.api.Id;

import java.util.Map;

/** クライアント専用。ほかの MOD の画面での見た目で、灰色の水に色を掛ける。 */
final class ClientFluids {
    private ClientFluids() {
    }

    static void listen(IEventBus modBus, Map<Id, Integer> colors) {
        modBus.addListener(RegisterClientExtensionsEvent.class, event -> colors.forEach((id, rgb) ->
                event.registerFluidType(looks(0xFF000000 | rgb), NeoForgeRegistries.FLUID_TYPES.getValue(Locations.of(id)))));
    }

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
