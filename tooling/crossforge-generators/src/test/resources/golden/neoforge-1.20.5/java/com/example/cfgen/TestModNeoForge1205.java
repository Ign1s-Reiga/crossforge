// crossforge が生成したファイル。手で編集しない
package com.example.cfgen;

import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.neoforged.fml.common.Mod;

@Mod("testmod")
public final class TestModNeoForge1205 {
    public TestModNeoForge1205() {
        CrossForgeRuntime.get().initialize("testmod", "2.0", new com.example.TestMod());
    }
}
