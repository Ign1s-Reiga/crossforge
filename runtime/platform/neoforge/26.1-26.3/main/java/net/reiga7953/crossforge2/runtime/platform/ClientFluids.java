package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSources;
import net.reiga7953.crossforge2.api.Id;

import java.util.Map;

/** クライアント専用。ほかの MOD の画面での見た目で、灰色の水に色を掛ける。 */
final class ClientFluids {
    private ClientFluids() {
    }

    static void listen(IEventBus modBus, Map<Id, Integer> colors) {
        Material water = new Material(Locations.of("minecraft", "block/water_still"));
        modBus.addListener(RegisterFluidModelsEvent.class, event -> colors.forEach((id, rgb) -> event.register(
                new FluidModel.Unbaked(water, water, null, FluidTintSources.constant(0xFF000000 | rgb)), BuiltInRegistries.FLUID.getValue(Locations.of(id)))));
    }
}
