package net.reiga7953.crossforge2.runtime.neoforge1211;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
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
        // 1.21.1 ではアイテムの上限が登録の時点で決まるので、ゲームの読み込み中に調べられる。失敗は読み込みのエラーとして出る
        modBus.addListener(FMLCommonSetupEvent.class, event -> CrossForgeRuntime.get().checkRecipeResults());
    }
}
