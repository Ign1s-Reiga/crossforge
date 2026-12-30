// crossforge が生成したファイル。手で編集しない
package com.example.cfgen;

import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.minecraftforge.fml.common.Mod;

@Mod("testmod")
public final class TestModForge1132 {
    public TestModForge1132() {
        CrossForgeRuntime.get().initialize("testmod", "2.0", new com.example.TestMod());
    }
}
