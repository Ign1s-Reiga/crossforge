package dev.crossforge.runtime.neoforge262;

import dev.crossforge.runtime.CrossForgeRuntime;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** 前提MOD の入口。CrossForge 製 MOD の登録内容を、NeoForge のイベントに流す。 */
@Mod("crossforge")
public final class CrossForgeMod {
    public CrossForgeMod(IEventBus modBus) {
        NeoForgeBackend backend = (NeoForgeBackend) CrossForgeRuntime.get().backend();
        modBus.addListener(backend::onRegister);
        modBus.addListener(backend::onBuildCreativeTab);
        modBus.addListener(backend::onAddPacks);
    }
}
