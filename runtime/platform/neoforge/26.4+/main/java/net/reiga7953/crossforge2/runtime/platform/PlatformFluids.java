package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.api.fluid.FluidDef;
import net.reiga7953.crossforge2.spi.FluidBackend;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 独自の液体の登録。ほかの MOD の管とタンクにつなぐためのもので、CrossForge のタンクどうしは ID だけで運ぶ。
 * この版の NeoForge には FluidType が無い。名前のキーは、何も書かなければ {@code fluid.<MOD ID>.<名前>} になる。
 */
final class PlatformFluids implements FluidBackend {
    private final Map<Id, Integer> colors = new LinkedHashMap<>();

    void listen(IEventBus modBus) {
        modBus.addListener(this::onRegister);
        if (PlatformEnvironment.side() == Side.CLIENT) {
            ClientFluids.listen(modBus, colors);
        }
    }

    @Override
    public void registerFluid(Id id, FluidDef def) {
        colors.put(id, def.color());
    }

    private void onRegister(RegisterEvent event) {
        event.register(Registries.FLUID, helper -> colors.keySet().forEach(id -> helper.register(Locations.of(id), new StoredFluid() {
        })));
    }
}
