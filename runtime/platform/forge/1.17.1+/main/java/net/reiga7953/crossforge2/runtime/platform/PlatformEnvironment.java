package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.fml.loading.FMLEnvironment;
import net.reiga7953.crossforge2.api.Side;

/** ローダーが教える、動いている場所。 */
final class PlatformEnvironment {
    private PlatformEnvironment() {
    }

    static Side side() {
        return FMLEnvironment.dist.isClient() ? Side.CLIENT : Side.DEDICATED_SERVER;
    }

    static boolean isDevelopment() {
        return !FMLEnvironment.production;
    }
}
