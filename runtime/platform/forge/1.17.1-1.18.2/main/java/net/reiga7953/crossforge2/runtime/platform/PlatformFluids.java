package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fluids.FluidAttributes;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.fluid.FluidDef;
import net.reiga7953.crossforge2.spi.FluidBackend;

import java.util.LinkedHashMap;
import java.util.Map;

/** 独自の液体の登録。ほかの MOD の管とタンクにつなぐためのもので、CrossForge のタンクどうしは ID だけで運ぶ。 */
final class PlatformFluids implements FluidBackend {
    private static final ResourceLocation TEXTURE = Locations.of("minecraft", "block/water_still");

    final Map<Id, FluidDef> defs = new LinkedHashMap<>();

    @Override
    public void registerFluid(Id id, FluidDef def) {
        defs.put(id, def);
    }

    /** ほかの MOD の画面での見た目で、灰色の水に色を掛ける。翻訳キーは、登録名から fluid.(MOD ID).(名前) になる。 */
    static StoredFluid create(FluidDef def) {
        return new StoredFluid() {
            @Override
            protected FluidAttributes createAttributes() {
                return FluidAttributes.builder(TEXTURE, TEXTURE).color(0xFF000000 | def.color()).build(this);
            }
        };
    }
}
