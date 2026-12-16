package dev.crossforge.runtime.forge1122;

import dev.crossforge.runtime.CrossForgeRuntime;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;

/** 前提MOD の入口。Tags は RetroFuturaGradle が生成する。 */
@Mod(modid = "crossforge", name = "CrossForge", version = Tags.VERSION, acceptedMinecraftVersions = "[1.12.2]")
public final class CrossForgeMod {
    public CrossForgeMod() {
        MinecraftForge.EVENT_BUS.register(CrossForgeRuntime.get().backend());
    }
}
