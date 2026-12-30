package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;

/** クライアント専用。ほかの MOD の画面での見た目で、灰色の水に色を掛ける。 */
final class ClientFluids {
    private ClientFluids() {
    }

    static IClientFluidTypeExtensions looks(int argb) {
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
