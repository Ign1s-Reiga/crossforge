package net.reiga7953.crossforge2.runtime.neoforge262;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** 前提MOD の入口。CrossForge 製 MOD の登録内容を、NeoForge のイベントに流す。 */
@Mod("crossforge2")
public final class CrossForgeMod {
    public CrossForgeMod(IEventBus modBus) {
        NeoForgeBackend backend = (NeoForgeBackend) CrossForgeRuntime.get().backend();
        modBus.addListener(backend::onRegister);
        modBus.addListener(backend::onBuildCreativeTab);
        modBus.addListener(backend::onAddPacks);
        modBus.addListener(backend.network()::register);
        // バニラのアイテムの上限は、サーバーがデータパックを読み込むまで決まらない
        NeoForge.EVENT_BUS.addListener(ServerAboutToStartEvent.class, event -> CrossForgeRuntime.get().checkRecipeResults());
    }
}
