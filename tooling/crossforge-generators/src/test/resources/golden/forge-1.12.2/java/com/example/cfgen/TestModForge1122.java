// crossforge が生成したファイル。手で編集しない
package com.example.cfgen;

import net.reiga7953.crossforge.runtime.CrossForgeRuntime;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

@Mod(modid = "testmod", name = "Test Mod", version = "1.2.3",
        acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "required-after:crossforge@[<crossforge>,3.0)")
public final class TestModForge1122 {
    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        CrossForgeRuntime.get().initialize("testmod", "2.0", new com.example.TestMod());
    }
}
